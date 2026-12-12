export interface LegacyNodeResult<T = unknown> {
  code: number;
  message?: string;
  desc?: string;
  data?: T;
}
export interface NodeQueuedReceipt {
  schemaVersion: 'paiflow.node-debug.v1';
  phase: 'pending';
  runId: string;
  state: string;
  workflowVersionId: string | number;
}
export interface NodeDebugPort<Context> {
  capture: () => Context;
  current: (context: Context) => boolean;
  scope: (context: Context) => string;
  key: () => string;
  call: (
    method: 'post' | 'get',
    path: string,
    body: string | undefined,
    key: string,
    context: Context,
    signal?: AbortSignal,
    cancel?: boolean
  ) => Promise<unknown>;
  delay: (milliseconds: number, signal?: AbortSignal) => Promise<void>;
}
interface Attempt<Context> {
  context: Context;
  body: string;
  key: string;
  runId: string | null;
  version: string | null;
  cancelRequested: boolean;
  cancel?: Promise<LegacyNodeResult>;
}
function object(value: unknown): value is Record<string, unknown> {
  return !!value && typeof value === 'object' && !Array.isArray(value);
}
export function nodeDebugProtocolRoute(
  method: string | undefined,
  url: string | undefined
): boolean {
  method = (method || 'get').toLowerCase();
  if (method === 'post')
    return (
      !!url &&
      (/^\/workflow\/(?:code\/run|node\/debug\/[^/?#]+|node-debug\/cancel)$/.test(
        url
      ) ||
        /^\/workflow\/node-debug\/runs\/[A-Za-z0-9_-]{1,128}\/cancel$/.test(
          url
        ))
    );
  return (
    method === 'get' &&
    !!url &&
    /^\/workflow\/node-debug\/runs\/[A-Za-z0-9_-]{1,128}$/.test(url)
  );
}
export function nodeDebugCancelRoute(
  method: string | undefined,
  url: string | undefined
): boolean {
  return (
    (method || '').toLowerCase() === 'post' &&
    !!url &&
    (url === '/workflow/node-debug/cancel' ||
      /^\/workflow\/node-debug\/runs\/[A-Za-z0-9_-]{1,128}\/cancel$/.test(url))
  );
}
function envelope(value: unknown): LegacyNodeResult {
  if (
    !object(value) ||
    typeof value.code !== 'number' ||
    ![0, 202, 25000].includes(value.code)
  )
    throw new Error('中心节点调试回执无效');
  if (value.message != null && typeof value.message !== 'string')
    throw new Error('中心节点调试消息格式无效');
  return value as unknown as LegacyNodeResult;
}
export function queuedNodeReceipt(value: LegacyNodeResult): NodeQueuedReceipt {
  const data = value.data;
  if (
    value.code !== 202 ||
    !object(data) ||
    data.schemaVersion !== 'paiflow.node-debug.v1' ||
    data.phase !== 'pending' ||
    typeof data.runId !== 'string' ||
    !/^[A-Za-z0-9_-]{1,128}$/.test(data.runId) ||
    typeof data.state !== 'string' ||
    !data.state ||
    !(
      (typeof data.workflowVersionId === 'string' &&
        /^[1-9][0-9]{0,18}$/.test(data.workflowVersionId)) ||
      (typeof data.workflowVersionId === 'number' &&
        Number.isSafeInteger(data.workflowVersionId) &&
        data.workflowVersionId > 0)
    )
  )
    throw new Error('202没有准确节点调试排队来源，不能当作执行结果');
  return data as unknown as NodeQueuedReceipt;
}
function canonical(value: unknown): unknown {
  if (Array.isArray(value)) return value.map(canonical);
  if (object(value))
    return Object.fromEntries(
      Object.keys(value)
        .sort()
        .map(key => [key, canonical(value[key])])
    );
  return value;
}
/** 只读取中心ENV1 Run；相同未知输入重试复用旧key/body，202不被合成为本地成功。 */
export class NodeDebugRequests<Context> {
  private attempts = new Map<string, Attempt<Context>>();
  private scopeKey: string | null = null;
  constructor(private port: NodeDebugPort<Context>) {}
  async run<T = unknown>(
    path: string,
    input: unknown,
    signal?: AbortSignal
  ): Promise<LegacyNodeResult<T>> {
    if (
      !nodeDebugProtocolRoute('post', path) ||
      nodeDebugCancelRoute('post', path)
    )
      throw new Error('不是原代码或节点调试入口');
    const context = this.port.capture();
    const scopeKey = this.port.scope(context);
    if (scopeKey !== this.scopeKey) {
      this.attempts.clear();
      this.scopeKey = scopeKey;
    }
    const encoded = JSON.stringify(input);
    if (typeof encoded !== 'string') throw new Error('节点调试正文缺失');
    const body = JSON.stringify(canonical(JSON.parse(encoded)));
    if (typeof body !== 'string') throw new Error('节点调试正文无效');
    if (new TextEncoder().encode(body).length > 2 * 1024 * 1024)
      throw new Error('单节点调试请求超过2MiB');
    const identity = JSON.parse(body);
    if (!object(identity)) throw new Error('节点调试正文必须是对象');
    // 页面容器的重新回填不替换旧未知任务的原revision；真实代码/节点参数变化才是新请求。
    for (const key of ['revision', 'name', 'description', 'app_id', 'uid'])
      delete identity[key];
    const slot = JSON.stringify([
      this.port.scope(context),
      path,
      canonical(identity),
    ]);
    let attempt = this.attempts.get(slot);
    if (!attempt) {
      if (this.attempts.size >= 128)
        throw new Error('待核对节点调试超过128项，请先处理既有任务');
      const key = this.port.key();
      if (
        !/^[A-Za-z0-9_-]{8,100}$/.test(key) ||
        [...this.attempts.values()].some(value => value.key === key)
      )
        throw new Error('节点调试请求键无效');
      attempt = {
        context,
        body,
        key,
        runId: null,
        version: null,
        cancelRequested: false,
      };
      this.attempts.set(slot, attempt);
    }
    const active = attempt;
    const cancel = (): Promise<LegacyNodeResult> => {
      active.cancelRequested = true;
      active.cancel ||= Promise.resolve()
        .then(() =>
          this.port.call(
            'post',
            '/workflow/node-debug/cancel',
            undefined,
            active.key,
            active.context,
            undefined,
            true
          )
        )
        .then(envelope);
      // 即时挂拒绝处理，外层仍会回读真实取消结果，避免并发Abort造成未处理rejection。
      const pendingCancel = active.cancel;
      void pendingCancel.then(
        receipt => {
          const terminal =
            receipt.code === 0 ||
            (receipt.code === 25000 &&
              object(receipt.data) &&
              ['FAILED', 'CANCELLED'].includes(String(receipt.data.state)));
          // 202仅登记取消意向；下次明确核对必须读取中心新回执，不能永久缓存待停状态。
          if (!terminal && active.cancel === pendingCancel)
            active.cancel = undefined;
        },
        () => {
          if (active.cancel === pendingCancel) active.cancel = undefined;
        }
      );
      return pendingCancel;
    };
    const onAbort = (): void => {
      void cancel();
    };
    signal?.addEventListener('abort', onAbort, { once: true });
    try {
      if (signal?.aborted || active.cancelRequested) {
        await cancel();
        throw new Error('取消已请求，中心最终状态待核对');
      }
      if (!this.port.current(active.context)) {
        await cancel();
        throw new Error('调试空间已变化，原任务取消结果待核对');
      }
      let response = active.runId
        ? await this.port.call(
            'get',
            `/workflow/node-debug/runs/${active.runId}`,
            undefined,
            active.key,
            active.context,
            signal
          )
        : await this.port.call(
            'post',
            path,
            active.body,
            active.key,
            active.context,
            signal
          );
      for (let count = 0; count < 480; count++) {
        if (
          signal?.aborted ||
          active.cancelRequested ||
          !this.port.current(active.context)
        ) {
          await cancel();
          throw new Error('取消已请求，中心最终状态待核对');
        }
        const result = envelope(response);
        if (result.code !== 202) {
          if (result.code === 25000) {
            if (
              !object(result.data) ||
              typeof result.data.runId !== 'string' ||
              typeof result.data.state !== 'string' ||
              (active.runId && result.data.runId !== active.runId)
            )
              throw new Error('节点失败回执缺少同一运行来源');
            if (['FAILED', 'CANCELLED'].includes(result.data.state))
              this.attempts.delete(slot);
          } else this.attempts.delete(slot);
          return result as LegacyNodeResult<T>;
        }
        const pending = queuedNodeReceipt(result);
        if (
          (active.runId && active.runId !== pending.runId) ||
          (active.version &&
            active.version !== String(pending.workflowVersionId))
        )
          throw new Error('节点调试回读改换了固定运行或版本');
        active.runId = pending.runId;
        active.version = String(pending.workflowVersionId);
        await this.port.delay(750, signal);
        if (!this.port.current(active.context)) {
          await cancel();
          throw new Error('调试空间已变化，原任务取消结果待核对');
        }
        response = await this.port.call(
          'get',
          `/workflow/node-debug/runs/${active.runId}`,
          undefined,
          active.key,
          active.context,
          signal
        );
      }
      await cancel();
      throw new Error('调试超过回读等待预算，已请求取消，最终结果待核对');
    } catch (error) {
      if (active.cancelRequested) {
        try {
          const receipt = await active.cancel;
          if (
            receipt?.code === 0 ||
            (receipt?.code === 25000 &&
              object(receipt.data) &&
              ['FAILED', 'CANCELLED'].includes(String(receipt.data.state)))
          )
            this.attempts.delete(slot);
        } catch {
          /* 取消连接失败不构造远端已停 */
        }
        const pending = new Error(
          '已请求取消；执行/物理停止以中心为准，无法确认的任务请继续核对'
        );
        pending.name = 'NodeDebugCancellationPending';
        throw pending;
      }
      throw error;
    } finally {
      signal?.removeEventListener('abort', onAbort);
    }
  }
}
