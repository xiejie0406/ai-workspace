export type RpaDebugVersion = string | number;
export interface RpaDebugRequest {
  assistantId: number;
  revision: number;
  projectId: string;
  version: RpaDebugVersion;
  execPosition: string;
  params: Record<string, unknown>;
}
export interface RpaDebugHandle {
  readonly requestKey: string;
}
export interface RpaDetailRead {
  readonly id: number;
  readonly sequence: number;
  readonly generation: number;
}
export interface RpaDebugControl {
  paiflowControl: 'terminal';
  operationId: string | null;
  state: 'COMPLETED' | 'FAILED' | 'CANCELLED' | 'EFFECT_UNKNOWN';
  stopped: boolean;
  proofId: string | null;
}
export interface RpaDebugReadback {
  confirmed: boolean;
  cancellationRequested: boolean;
  operationId: string | null;
  control: RpaDebugControl | null;
  message: string;
}
export type RpaDebugPacket =
  | { kind: 'data'; frame: Record<string, unknown> }
  | { kind: 'control'; readback: RpaDebugReadback }
  | { kind: 'ignore' };
interface Detail {
  revision: number;
  projects: Map<string, RpaDebugVersion>;
}
interface Attempt {
  body: string;
  control: RpaDebugControl | null;
  cursor: string | null;
  operationId: string | null;
  cancellationRequested: boolean;
}
function object(value: unknown): value is Record<string, unknown> {
  if (!value || typeof value !== 'object' || Array.isArray(value)) return false;
  const prototype = Object.getPrototypeOf(value);
  return prototype === null || Object.getPrototypeOf(prototype) === null;
}
function positive(value: unknown): value is number {
  return typeof value === 'number' && Number.isSafeInteger(value) && value > 0;
}
function version(value: unknown): value is RpaDebugVersion {
  return typeof value === 'string'
    ? value.length > 0 && value.length <= 200
    : typeof value === 'number' && Number.isSafeInteger(value);
}
function json(value: unknown, depth = 0): unknown {
  if (depth > 64) throw new Error('RPA参数嵌套超限');
  if (value === null || typeof value === 'string' || typeof value === 'boolean')
    return value;
  if (typeof value === 'number' && Number.isFinite(value)) return value;
  if (Array.isArray(value)) return value.map(item => json(item, depth + 1));
  if (object(value))
    return Object.fromEntries(
      Object.keys(value)
        .sort()
        .map(key => [key, json(value[key], depth + 1)])
    );
  throw new Error('RPA参数必须是明确的JSON值');
}
/** 只保存原详情读回执和本次请求重放材料；执行状态以中心唯一RPA账本控制帧为准。 */
export class RpaDebugTransport {
  private scope: string | null = null;
  private generation = 0;
  private sequence = 0;
  private reads = new Map<number, number>();
  private details = new Map<number, Detail>();
  private attempts = new Map<string, Attempt>();
  setScope(value: string | null): void {
    if (value !== this.scope) {
      this.scope = value;
      this.generation++;
      this.reads.clear();
      this.details.clear();
      this.attempts.clear();
    }
  }
  beginDetail(id: number): RpaDetailRead {
    this.authenticated();
    if (!positive(id)) throw new Error('RPA助手编号无效');
    const sequence = ++this.sequence;
    this.details.delete(id);
    this.reads.delete(id);
    this.reads.set(id, sequence);
    while (this.reads.size > 128)
      this.reads.delete(this.reads.keys().next().value!);
    return { id, sequence, generation: this.generation };
  }
  acceptDetail(ticket: RpaDetailRead, value: unknown): void {
    this.authenticated();
    if (
      ticket.generation !== this.generation ||
      this.reads.get(ticket.id) !== ticket.sequence
    )
      throw new Error('RPA详情读取已过期，请重新打开');
    if (
      !object(value) ||
      value.id !== ticket.id ||
      typeof value.revision !== 'number' ||
      !Number.isSafeInteger(value.revision) ||
      value.revision < 0 ||
      !Array.isArray(value.robots)
    )
      throw new Error('RPA详情未提供准确助手版本与项目目录');
    const projects = new Map<string, RpaDebugVersion>();
    const blocked = new Set<string>();
    for (const entry of value.robots) {
      if (
        !object(entry) ||
        typeof entry.project_id !== 'string' ||
        !entry.project_id ||
        entry.project_id.length > 200
      )
        throw new Error('RPA项目目录标识无效');
      if (
        !version(entry.version) ||
        projects.has(entry.project_id) ||
        blocked.has(entry.project_id)
      ) {
        projects.delete(entry.project_id);
        blocked.add(entry.project_id);
        continue;
      }
      projects.set(entry.project_id, entry.version);
    }
    this.details.delete(ticket.id);
    this.details.set(ticket.id, { revision: value.revision, projects });
    while (this.details.size > 128)
      this.details.delete(this.details.keys().next().value!);
  }
  newDebug(
    assistantId: number,
    projectId: string,
    execPosition: string,
    params: Record<string, unknown>,
    key: () => string
  ): RpaDebugHandle {
    this.authenticated();
    const detail = this.details.get(assistantId);
    const fixed = detail?.projects.get(projectId);
    if (!detail || fixed === undefined)
      throw new Error('请先读取当前空间的准确RPA助手与项目版本');
    if (
      typeof execPosition !== 'string' ||
      !execPosition ||
      execPosition.length > 32 ||
      !object(params)
    )
      throw new Error('RPA执行位置或输入参数无效');
    const body = JSON.stringify({
      assistantId,
      revision: detail.revision,
      projectId,
      version: fixed,
      execPosition,
      params: json(params),
    });
    if (new TextEncoder().encode(body).length > 1024 * 1024)
      throw new Error('RPA调试输入超过1MiB');
    if (this.attempts.size >= 128) {
      for (const [old, attempt] of this.attempts) {
        if (this.confirmed(attempt.control)) this.attempts.delete(old);
        if (this.attempts.size < 128) break;
      }
    }
    if (this.attempts.size >= 128)
      throw new Error('RPA待核对调试已达上限，请先回读既有请求');
    const requestKey = key();
    if (
      !/^[A-Za-z0-9_-]{8,128}$/.test(requestKey) ||
      this.attempts.has(requestKey)
    )
      throw new Error('RPA调试重放编号无效或重复');
    this.attempts.set(requestKey, { body, control: null, cursor: null, operationId: null, cancellationRequested: false });
    return { requestKey };
  }
  request(handle: RpaDebugHandle): string {
    return this.require(handle).body;
  }
  current(handle: RpaDebugHandle): boolean {
    return this.scope !== null && this.attempts.has(handle.requestKey);
  }
  receive(handle: RpaDebugHandle, event: string, raw: string, eventId = ''): RpaDebugPacket {
    const attempt = this.require(handle);
    if (event === 'open' || event === 'ping' || !raw) return { kind: 'ignore' };
    if (raw.length > 2 * 1024 * 1024) throw new Error('RPA调试帧超过读取预算');
    let value: unknown;
    try {
      value = JSON.parse(raw);
    } catch {
      if (event === 'finish') return { kind: 'ignore' };
      throw new Error('RPA调试流不是原JSON帧');
    }
    if (!object(value)) throw new Error('RPA调试帧格式无效');
    if (value.paiflowControl === 'terminal') {
      const control = this.boundControl(attempt.control, this.control(value));
      this.bindOperation(attempt, control.operationId);
      this.rememberCursor({ ...attempt, control }, eventId);
      attempt.control = control;
      if (eventId) attempt.cursor = eventId;
      return { kind: 'control', readback: this.readback(handle) };
    }
    // 默认message与原data/finish等事件都仅作为原帧；不能靠断流或Provider字段补中心终态。
    this.rememberCursor(attempt, eventId);
    return { kind: 'data', frame: value };
  }
  cancellation(handle: RpaDebugHandle, value: unknown): RpaDebugReadback {
    const attempt = this.require(handle); if (!object(value)) throw new Error('中心RPA取消回执无效');
    if (value.stopped === false && (value.state === 'CANCEL_REQUESTED' || value.state === 'RUNNING' && value.physicalState === 'CANCEL_REQUESTED')) {
      if (typeof value.operationId !== 'string' || !value.operationId || value.operationId.length > 200) throw new Error('RPA取消意向缺少同一操作绑定');
      this.bindOperation(attempt, value.operationId); attempt.cancellationRequested = true; return this.readback(handle);
    }
    const control = this.boundControl(attempt.control, this.control({ ...value, paiflowControl: 'terminal' }));
    this.bindOperation(attempt, control.operationId); attempt.control = control; attempt.cancellationRequested = true; return this.readback(handle);
  }
  readback(handle: RpaDebugHandle): RpaDebugReadback {
    const attempt = this.require(handle); const control = attempt.control;
    const confirmed = this.confirmed(control);
    return {
      confirmed,
      cancellationRequested: attempt.cancellationRequested,
      operationId: attempt.operationId,
      control: control ? { ...control } : null,
      message: confirmed
        ? '中心已确认调试终态'
        : 'RPA调试结果待核对，请恢复同一请求回读，勿重新派发',
    };
  }
  cursor(handle: RpaDebugHandle): string | null { return this.require(handle).cursor; }
  private rememberCursor(attempt: Attempt, id: string): void {
    if (!id) return;
    if (id.length > 500 || /[\r\n]/.test(id) || attempt.operationId && !id.startsWith(`${attempt.operationId}:`)) throw new Error('RPA游标不属于当前操作或格式无效');
    // 包括operationId:unknown:<seq>在内都按不透明值保存，不把未知控制占作Provider数值水位。
    attempt.cursor = id;
  }
  private bindOperation(attempt: Attempt, operationId: string | null): void {
    if (attempt.operationId && operationId && attempt.operationId !== operationId) throw new Error('RPA回执不属于原调试操作');
    if (operationId) attempt.operationId = operationId;
  }
  private control(value: Record<string, unknown>): RpaDebugControl {
    const operationId = value.operationId ?? null;
    const proofId = value.proofId ?? null;
    if (
      typeof value.state !== 'string' ||
      !['COMPLETED', 'FAILED', 'CANCELLED', 'EFFECT_UNKNOWN'].includes(
        value.state
      ) ||
      typeof value.stopped !== 'boolean' ||
      (operationId !== null &&
        (typeof operationId !== 'string' || operationId.length > 200)) ||
      (proofId !== null &&
        (typeof proofId !== 'string' || proofId.length > 500))
    )
      throw new Error('中心RPA终态控制帧缺少准确证据字段');
    return {
      paiflowControl: 'terminal',
      state: value.state as RpaDebugControl['state'],
      stopped: value.stopped,
      operationId: operationId as string | null,
      proofId: proofId as string | null,
    };
  }
  private boundControl(
    previous: RpaDebugControl | null,
    next: RpaDebugControl
  ): RpaDebugControl {
    if (
      previous?.operationId &&
      next.operationId &&
      previous.operationId !== next.operationId
    )
      throw new Error('RPA终态回执不属于同一次操作');
    if (
      previous &&
      this.confirmed(previous) &&
      (previous?.state !== next.state ||
        previous.proofId !== next.proofId ||
        (previous.operationId !== null &&
          previous.operationId !== next.operationId) ||
        !this.confirmed(next))
    )
      throw new Error('不能用矛盾回执覆盖已确认RPA终态');
    return next;
  }
  private confirmed(control: RpaDebugControl | null): boolean {
    return (
      !!control &&
      control.state !== 'EFFECT_UNKNOWN' &&
      control.stopped &&
      typeof control.proofId === 'string' &&
      control.proofId.length > 0
    );
  }
  private authenticated(): void {
    if (!this.scope) throw new Error('RPA调试需要当前平台登录和空间');
  }
  private require(handle: RpaDebugHandle): Attempt {
    this.authenticated();
    const value = this.attempts.get(handle.requestKey);
    if (!value) throw new Error('RPA调试句柄已过期或不属于当前登录空间');
    return value;
  }
}
