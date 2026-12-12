import useSpaceStore from '@/store/space-store';
import useChatStore from '@/store/chat-store';
import { v4 as uuid } from 'uuid';

interface Binding {
  applicationId: string;
  applicationRevision: number;
  workflowVersionId: number;
  botId: number;
}
export interface ConversationCheckpoint {
  messageId: number;
  runId: string;
  applicationId: string;
  applicationRevision: number;
  workflowVersionId: number;
  checkpointId: string;
  revision: number;
  needReply: boolean;
  question: {
    type: 'option' | 'direct';
    content: string;
    option?: Array<{ id: string; text: string; content_type: string }>;
  };
  cursor: string;
}
function checkedCheckpoint(raw: unknown): ConversationCheckpoint {
  if (!raw || typeof raw !== 'object') throw new Error('问答检查点回执无效');
  const cp = raw as ConversationCheckpoint;
  if (
    !Number.isSafeInteger(cp.messageId) ||
    cp.messageId < 1 ||
    typeof cp.runId !== 'string' ||
    !/^[A-Za-z0-9_-]{1,128}$/.test(cp.runId) ||
    typeof cp.applicationId !== 'string' ||
    !/^[A-Za-z0-9_-]{1,64}$/.test(cp.applicationId) ||
    !Number.isSafeInteger(cp.applicationRevision) ||
    cp.applicationRevision < 0 ||
    !Number.isSafeInteger(cp.workflowVersionId) ||
    cp.workflowVersionId < 1 ||
    typeof cp.checkpointId !== 'string' ||
    !/^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/.test(cp.checkpointId) ||
    !Number.isSafeInteger(cp.revision) ||
    cp.revision < 0 ||
    typeof cp.needReply !== 'boolean' ||
    !cp.question ||
    !['option', 'direct'].includes(cp.question.type) ||
    typeof cp.question.content !== 'string' ||
    typeof cp.cursor !== 'string' ||
    !cp.cursor.startsWith(cp.runId + ':') ||
    !/^(0|[1-9][0-9]{0,18})$/.test(cp.cursor.slice(cp.runId.length + 1)) ||
    JSON.stringify(cp).length > 256 * 1024
  )
    throw new Error('问答检查点缺少准确消息、固定应用或游标来源');
  if (
    cp.question.option !== undefined &&
    (!Array.isArray(cp.question.option) ||
      cp.question.option.some(
        option =>
          !option ||
          typeof option.id !== 'string' ||
          typeof option.text !== 'string' ||
          typeof option.content_type !== 'string'
      ))
  )
    throw new Error('原问答选项回执无效');
  return JSON.parse(JSON.stringify(cp)) as ConversationCheckpoint;
}
export interface ConversationRead {
  scope: string;
  botId: number;
  sequence: number;
}

/** 页面读回执的临时传输缓存；实际应用、成员、固定版本和运行许可仍由中心裁决。 */
export class ConversationApplicationTransport {
  private scope: string | null = null;
  private sequence = 0;
  private reads = new Map<number, number>();
  private bindings = new Map<number, Binding>();
  private requests = new Map<string, { body: string; key: string }>();
  private checkpoints = new Map<number, ConversationCheckpoint>();
  setScope(scope: string | null): void {
    if (scope !== this.scope) {
      this.scope = scope;
      this.reads.clear();
      this.bindings.clear();
      this.requests.clear();
      this.checkpoints.clear();
    }
  }
  begin(botId: number): ConversationRead {
    if (!this.scope || !Number.isSafeInteger(botId) || botId < 1)
      throw new Error('请先登录并选择有效智能体');
    for (const [chat, binding] of this.bindings)
      if (binding.botId === botId) this.bindings.delete(chat);
    this.reads.set(botId, ++this.sequence);
    while (this.reads.size > 128) {
      const oldest = this.reads.keys().next().value;
      if (oldest === undefined) break;
      this.reads.delete(oldest);
    }
    return { scope: this.scope, botId, sequence: this.sequence };
  }
  commit(ticket: ConversationRead, packet: unknown): void {
    if (
      ticket.scope !== this.scope ||
      this.reads.get(ticket.botId) !== ticket.sequence ||
      ticket.sequence !== this.sequence
    )
      throw new Error('登录、空间或智能体信息已变化，请重新读取');
    if (!packet || typeof packet !== 'object') return;
    const data = packet as Record<string, unknown>;
    if (
      data.botId !== ticket.botId ||
      !Number.isSafeInteger(data.chatId) ||
      (data.chatId as number) < 1
    )
      throw new Error('正式会话归属回执不完整');
    if (data.applicationBindingStatus !== 'bound') return;
    if (
      !Array.isArray(data.applicationCandidates) ||
      data.applicationCandidates.length !== 1 ||
      !data.applicationCandidates[0] ||
      typeof data.applicationCandidates[0] !== 'object'
    )
      throw new Error('请明确选择唯一固定应用版本');
    const candidate = data.applicationCandidates[0] as Record<string, unknown>;
    if (
      typeof data.applicationId !== 'string' ||
      !/^[A-Za-z0-9_-]{1,64}$/.test(data.applicationId) ||
      !Number.isSafeInteger(data.applicationRevision) ||
      (data.applicationRevision as number) < 0 ||
      !Number.isSafeInteger(data.workflowVersionId) ||
      (data.workflowVersionId as number) < 1 ||
      candidate.applicationId !== data.applicationId ||
      candidate.applicationRevision !== data.applicationRevision ||
      candidate.workflowVersionId !== data.workflowVersionId
    )
      throw new Error('固定应用版本回执无效');
    this.bindings.set(data.chatId as number, {
      applicationId: data.applicationId,
      applicationRevision: data.applicationRevision as number,
      workflowVersionId: data.workflowVersionId as number,
      botId: ticket.botId,
    });
    this.trimBindings();
  }
  branchFingerprint(parent: number): string {
    return JSON.stringify(this.bindings.get(parent) ?? null);
  }
  inherit(parent: number, child: number): void {
    const binding = this.bindings.get(parent);
    if (binding && Number.isSafeInteger(child) && child > 0)
      this.bindings.set(child, binding);
    this.trimBindings();
  }
  rememberCheckpoint(
    chatId: number,
    raw: unknown,
    messageId?: number
  ): ConversationCheckpoint {
    if (!this.scope || !Number.isSafeInteger(chatId) || chatId < 1)
      throw new Error('问答检查点没有当前会话作用域');
    const cp = checkedCheckpoint(raw);
    if (messageId !== undefined && messageId !== cp.messageId)
      throw new Error('问答检查点不属于本条正式消息');
    const previous = this.checkpoints.get(chatId);
    if (
      previous?.checkpointId === cp.checkpointId &&
      JSON.stringify(previous) !== JSON.stringify(cp)
    )
      throw new Error('同一问答检查点回执内容已变化，请回读历史');
    if (previous && previous.checkpointId !== cp.checkpointId)
      this.requests.delete(`${chatId}:resume:${previous.checkpointId}`);
    this.checkpoints.set(chatId, cp);
    while (this.checkpoints.size > 128) {
      const first = this.checkpoints.keys().next().value;
      if (first === undefined) break;
      this.checkpoints.delete(first);
    }
    return checkedCheckpoint(cp);
  }
  clearCheckpoint(chatId: number): void {
    const old = this.checkpoints.get(chatId);
    if (old) this.requests.delete(`${chatId}:resume:${old.checkpointId}`);
    this.checkpoints.delete(chatId);
  }
  checkpoint(chatId: number): ConversationCheckpoint | undefined {
    const cp = this.checkpoints.get(chatId);
    return cp ? checkedCheckpoint(cp) : undefined;
  }
  prepare(
    chatId: number,
    form: FormData,
    kind: string,
    uuid: () => string
  ): string {
    const pause = this.checkpoints.get(chatId);
    const binding = this.bindings.get(chatId);
    if (!this.scope) throw new Error('请先登录并选择当前会话');
    if (kind === 'chat' && pause) {
      if (form.has('fileUrl'))
        throw new Error('恢复当前问答须沿用原Run附件，请先处理当前问题');
      const action = form.get('workflowOperation')?.toString() || 'resume';
      if (
        !['resume', 'ignore', 'abort'].includes(action) ||
        (pause.needReply && action === 'ignore')
      )
        throw new Error('当前问答不允许此恢复操作');
      form.set('messageId', String(pause.messageId));
      form.set('applicationId', pause.applicationId);
      form.set('applicationRevision', String(pause.applicationRevision));
      form.set('checkpointId', pause.checkpointId);
      form.set('checkpointRevision', String(pause.revision));
      form.set('workflowOperation', action);
      form.delete('workflowVersion');
      kind = `resume:${pause.checkpointId}`;
    } else {
      if (!binding) throw new Error('请先读取并选择此会话唯一的固定应用版本');
      if (kind === 'chat' && form.get('workflowOperation'))
        throw new Error('请先回读当前正式消息的等待检查点');
      form.set('applicationId', binding.applicationId);
      form.set('applicationRevision', String(binding.applicationRevision));
    }
    form.delete('requestKey');
    const body = JSON.stringify(
      Array.from(form.entries()).sort(([left], [right]) =>
        left.localeCompare(right)
      )
    );
    const slot = `${chatId}:${kind}`;
    let request = this.requests.get(slot);
    if (kind.startsWith('resume:') && request && request.body !== body)
      throw new Error(
        '本检查点先前回复尚未核对，请沿原内容重读，不能另派不同回复'
      );
    if (!request || request.body !== body) {
      request = { body, key: uuid() };
      this.requests.set(slot, request);
    }
    form.set('requestKey', request.key);
    while (this.requests.size > 128) {
      const oldest = this.requests.keys().next().value;
      if (oldest === undefined) break;
      this.requests.delete(oldest);
    }
    return kind;
  }
  completed(
    chatId: number,
    kind: string,
    paused = false,
    messageId?: number
  ): void {
    const cp = this.checkpoints.get(chatId);
    if (paused && cp && kind === `resume:${cp.checkpointId}`) return;
    this.requests.delete(`${chatId}:${kind}`);
    if (!paused && cp && cp.messageId === messageId)
      this.clearCheckpoint(chatId);
  }
  private trimBindings(): void {
    while (this.bindings.size > 2048) {
      const oldest = this.bindings.keys().next().value;
      if (oldest === undefined) break;
      this.bindings.delete(oldest);
    }
  }
}

const transport = new ConversationApplicationTransport();
const forms = new WeakMap<
  FormData,
  {
    scope: string;
    chatId: number;
    kind: string;
    messageId?: number;
    cursor?: string;
  }
>();
let scopeGeneration = 0;
function synchronize(): string | null {
  const token = localStorage.getItem('accessToken');
  const space = useSpaceStore.getState();
  const scope = token
    ? `${token}\u0000${space.spaceType}\u0000${space.enterpriseId || ''}\u0000${space.spaceId || ''}\u0000${scopeGeneration}`
    : null;
  transport.setScope(scope);
  return scope;
}
if (typeof useSpaceStore.subscribe === 'function') {
  useSpaceStore.subscribe((current, previous) => {
    if (
      current.spaceType !== previous.spaceType ||
      current.spaceId !== previous.spaceId ||
      current.enterpriseId !== previous.enterpriseId
    ) {
      scopeGeneration++;
      transport.setScope(null);
    }
  });
}
if (typeof window !== 'undefined') {
  window.addEventListener?.('storage', event => {
    if (event.key === 'accessToken' || event.key === null) {
      scopeGeneration++;
      transport.setScope(null);
    }
  });
}
export function beginConversationRead(botId: number): ConversationRead {
  synchronize();
  return transport.begin(botId);
}
export function captureConversationScope(): string {
  const scope = synchronize();
  if (!scope) throw new Error('请先登录');
  return scope;
}
export function requireConversationScope(scope: string): void {
  if (scope !== synchronize())
    throw new Error('登录或空间已变化，请回读原操作结果。');
}
export function acceptConversationRead(
  ticket: ConversationRead,
  packet: unknown
): void {
  synchronize();
  transport.commit(ticket, packet);
}
export function inheritConversationBinding(
  parent: number,
  child: number
): void {
  synchronize();
  transport.inherit(parent, child);
}
export function beginConversationBranch(
  parent: number
): Readonly<{ scope: string; parent: number; binding: string }> {
  const scope = captureConversationScope();
  if (useChatStore.getState().currentChatId !== parent)
    throw new Error('当前会话已切换');
  return Object.freeze({
    scope,
    parent,
    binding: transport.branchFingerprint(parent),
  });
}
export function acceptConversationBranch(
  ticket: Readonly<{ scope: string; parent: number; binding: string }>,
  child: unknown
): void {
  requireConversationScope(ticket.scope);
  if (
    useChatStore.getState().currentChatId !== ticket.parent ||
    transport.branchFingerprint(ticket.parent) !== ticket.binding ||
    !Number.isSafeInteger(child) ||
    (child as number) < 1
  )
    throw new Error('分支回执与当前会话或原固定应用版本不一致');
  transport.inherit(ticket.parent, child as number);
  useChatStore.getState().setCurrentChatId(child as number);
}
export function prepareConversationForm(
  chatId: number,
  form: FormData,
  kind: string
): string {
  const scope = synchronize();
  if (!scope) throw new Error('请先登录');
  const actual = transport.prepare(chatId, form, kind, uuid);
  const cp = actual.startsWith('resume:')
    ? transport.checkpoint(chatId)
    : undefined;
  forms.set(form, {
    scope,
    chatId,
    kind: actual,
    messageId: cp?.messageId,
    cursor: cp?.cursor,
  });
  return actual.startsWith('resume:') ? 'resume' : kind;
}
/** 只接受当前已准备表单的中心SSE回执；客户端缓存不能授予检查点权限。 */
export function acceptConversationFrame(
  form: FormData,
  packet: unknown
): ConversationCheckpoint | undefined {
  conversationFormHeaders(form);
  const ticket = forms.get(form)!;
  if (!packet || typeof packet !== 'object') return;
  const data = packet as Record<string, unknown>;
  if (data.reqId !== undefined) {
    if (
      !Number.isSafeInteger(data.reqId) ||
      (data.reqId as number) < 1 ||
      (ticket.messageId !== undefined && ticket.messageId !== data.reqId)
    )
      throw new Error('正式消息流编号与当前表单不一致');
    ticket.messageId = data.reqId as number;
  }
  if (data.checkpoint !== undefined)
    return transport.rememberCheckpoint(
      ticket.chatId,
      data.checkpoint,
      ticket.messageId
    );
  return undefined;
}
export function acceptConversationHistory(
  chatId: number,
  branches: unknown
): void {
  if (!synchronize() || !Array.isArray(branches))
    throw new Error('正式消息历史回执无效');
  for (const raw of branches) {
    if (!raw || typeof raw !== 'object') throw new Error('会话分支无效');
    const branch = raw as { chatId?: unknown; historyList?: unknown };
    if (
      !Number.isSafeInteger(branch.chatId) ||
      !Array.isArray(branch.historyList)
    )
      throw new Error('会话历史归属缺失');
    let selected: unknown;
    let messageId: number | undefined;
    for (const value of branch.historyList) {
      if (!value || typeof value !== 'object') continue;
      const message = value as Record<string, unknown>;
      if (message.checkpoint !== undefined) {
        if (
          message.reqType !== 'BOT' ||
          !Number.isSafeInteger(message.reqId) ||
          selected !== undefined
        )
          throw new Error('正式历史等待检查点不唯一或消息归属错误');
        selected = message.checkpoint;
        messageId = message.reqId as number;
      }
    }
    if (selected === undefined)
      transport.clearCheckpoint(branch.chatId as number);
    else
      transport.rememberCheckpoint(
        branch.chatId as number,
        selected,
        messageId
      );
  }
}
export function conversationFormHeaders(
  form: FormData
): Record<string, string> {
  const ticket = forms.get(form);
  if (!ticket || ticket.scope !== synchronize())
    throw new Error('登录或空间已变化，请重新准备消息');
  if (useChatStore.getState().currentChatId !== ticket.chatId)
    throw new Error('当前会话已切换');
  const space = useSpaceStore.getState().spaceId;
  return {
    ...(space ? { 'space-id': String(space) } : {}),
    ...(ticket.cursor ? { 'Last-Event-ID': ticket.cursor } : {}),
  };
}
export function completeConversationForm(form: FormData, paused = false): void {
  const ticket = forms.get(form);
  if (ticket && ticket.scope === synchronize())
    transport.completed(ticket.chatId, ticket.kind, paused, ticket.messageId);
}
