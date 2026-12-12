import http, { normalizeOwnedFileRequest } from '@/utils/http';
import type { NodeDebugCancelContext, NodeDebugHttpConfig } from '@/utils/http';
import useSpaceStore from '@/store/space-store';
import { v4 as uuid } from 'uuid';
import { NodeDebugRequests } from '@/utils/node-debug-run';
import type { LegacyNodeResult } from '@/utils/node-debug-run';
interface Context extends NodeDebugCancelContext {
  scope: string;
}
export interface NodeDebugData {
  input: string;
  output: string;
  node_exec_cost?: number | string;
  token_cost?: { total_tokens?: number | null } | null;
  raw_output?: unknown;
}
function capture(): Context {
  const token = localStorage.getItem('accessToken');
  if (!token) throw new Error('请先登录平台后调试');
  const state = useSpaceStore.getState();
  const context = {
    token,
    spaceId: state.spaceId,
    spaceType: state.spaceType,
    enterpriseId: state.enterpriseId,
  };
  return {
    ...context,
    scope: JSON.stringify([
      token,
      state.spaceType,
      state.enterpriseId,
      state.spaceId,
    ]),
  };
}
function current(context: Context): boolean {
  try {
    return capture().scope === context.scope;
  } catch {
    return false;
  }
}
const requests = new NodeDebugRequests<Context>({
  capture,
  current,
  scope: value => value.scope,
  key: uuid,
  async call(method, path, body, key, context, signal, cancel) {
    if (!cancel && !current(context)) throw new Error('调试登录或空间已变化');
    const config: NodeDebugHttpConfig = {
      paiflowNodeDebug: true,
      headers: {
        'Content-Type': 'application/json',
        'X-PaiFlow-Request-Key': key,
        'space-id': context.spaceId,
      },
      signal,
      ...(cancel ? { paiflowCancelContext: context } : {}),
    };
    return method === 'post'
      ? await http.post<unknown, unknown>(path, body, config)
      : await http.get<unknown, unknown>(path, config);
  },
  delay(milliseconds, signal) {
    return new Promise((resolve, reject) => {
      if (signal?.aborted) {
        reject(new Error('调试回读已中止'));
        return;
      }
      const timer = setTimeout(() => {
        signal?.removeEventListener('abort', abort);
        resolve();
      }, milliseconds);
      const abort = (): void => {
        clearTimeout(timer);
        signal?.removeEventListener('abort', abort);
        reject(new Error('调试回读已中止'));
      };
      signal?.addEventListener('abort', abort, { once: true });
    });
  },
});
function run<T>(
  path: string,
  body: unknown,
  outer?: AbortSignal
): Promise<LegacyNodeResult<T>> {
  const preparedBody = normalizeOwnedFileRequest(body);
  const context = capture();
  const controller = new AbortController();
  const abort = (): void => controller.abort();
  if (outer?.aborted) controller.abort();
  else outer?.addEventListener('abort', abort, { once: true });
  const unsubscribe = useSpaceStore.subscribe(() => {
    if (!current(context)) controller.abort();
  });
  const storage = (event: StorageEvent): void => {
    if (
      (event.key === 'accessToken' || event.key === null) &&
      !current(context)
    )
      controller.abort();
  };
  window.addEventListener('storage', storage);
  return requests.run<T>(path, preparedBody, controller.signal).finally(() => {
    unsubscribe();
    outer?.removeEventListener('abort', abort);
    window.removeEventListener('storage', storage);
  });
}
export function runCodeDebug(
  body: unknown,
  signal?: AbortSignal
): Promise<LegacyNodeResult> {
  return run('/workflow/code/run', body, signal);
}
/** 移除纯显示状态，不保存草稿，保留节点输入/输出/参数/异常等业务配置。 */
export function nodeDebugSnapshot(node: unknown): {
  id: string;
  data: Record<string, unknown>;
} {
  if (
    !node ||
    typeof node !== 'object' ||
    !('id' in node) ||
    typeof node.id !== 'string' ||
    !('data' in node) ||
    !node.data ||
    typeof node.data !== 'object' ||
    Array.isArray(node.data)
  )
    throw new Error('单节点调试快照无效');
  const data = { ...node.data } as Record<string, unknown>;
  delete data.status;
  delete data.debuggerResult;
  return JSON.parse(JSON.stringify({ id: node.id, data }));
}
export async function runNodeDebug(
  nodeId: string,
  body: unknown,
  signal?: AbortSignal
): Promise<LegacyNodeResult<NodeDebugData>> {
  const result = await run<NodeDebugData>(
    `/workflow/node/debug/${encodeURIComponent(nodeId)}`,
    body,
    signal
  );
  if (
    result.code === 0 &&
    (!result.data ||
      typeof result.data.input !== 'string' ||
      typeof result.data.output !== 'string')
  )
    throw new Error('节点已完成但原输入/输出来源不完整');
  return result;
}
