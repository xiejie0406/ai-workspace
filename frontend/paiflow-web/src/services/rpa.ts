import { RpaDetailInfo, RpaFormInfo, RpaInfo } from '@/types/rpa';
import http from '@/utils/http';
import useSpaceStore from '@/store/space-store';
import { v4 as uuid } from 'uuid';
import { fetchEventSource } from '@microsoft/fetch-event-source';
import { baseURL } from '@/utils/http';
import { RpaDebugTransport } from '@/utils/rpa-debug';
import type { RpaDebugHandle, RpaDebugReadback } from '@/utils/rpa-debug';
export type {
  RpaDebugHandle,
  RpaDebugReadback,
  RpaDebugRequest,
  RpaDebugControl,
} from '@/utils/rpa-debug';

const rpaDebug = new RpaDebugTransport();
const activeRpaStreams = new Map<string, AbortController>();
function synchronizeRpaDebugScope(): string | null {
  const state = useSpaceStore.getState();
  const token = localStorage.getItem('accessToken');
  const scope = token
    ? JSON.stringify([
        token,
        state.spaceType,
        state.enterpriseId,
        state.spaceId,
      ])
    : null;
  rpaDebug.setScope(scope);
  return scope;
}
function debugHeaders(handle: RpaDebugHandle, withCursor = false): Record<string, string> {
  synchronizeRpaDebugScope();
  rpaDebug.request(handle);
  const space = useSpaceStore.getState().spaceId;
  return {
    Authorization: `Bearer ${localStorage.getItem('accessToken')}`,
    'X-PaiFlow-Request-Key': handle.requestKey,
    ...(withCursor && rpaDebug.cursor(handle) ? { 'Last-Event-ID': rpaDebug.cursor(handle)! } : {}),
    ...(space ? { 'space-id': space } : {}),
  };
}

export async function getRpaSourceList(): Promise<RpaInfo[]> {
  return await http.get(`/api/rpa/source/list`);
}

export async function createRpa(params: RpaFormInfo): Promise<unknown> {
  return await http.post(`/api/rpa`, managedRpaRequest(params));
}

export async function getRpaDetail(
  id: number,
  params?: { name?: string }
): Promise<RpaDetailInfo> {
  synchronizeRpaDebugScope();
  const ticket = rpaDebug.beginDetail(id);
  const detail = await http.get<RpaDetailInfo, RpaDetailInfo>(
    `/api/rpa/${id}`,
    { params }
  );
  synchronizeRpaDebugScope();
  rpaDebug.acceptDetail(ticket, detail);
  return detail;
}

export async function updateRpa(
  id: number,
  params: RpaFormInfo
): Promise<unknown> {
  return await http.put(`/api/rpa/${id}`, managedRpaRequest(params));
}

// 保留原动态表单，托管引用从表单字段移入中心契约；不把引用当作供应商 key。
function managedRpaRequest(params: RpaFormInfo): RpaFormInfo {
  const { credentialRef, ...fields } = params.fields;
  return {
    ...params,
    credentialRef: params.credentialRef ?? credentialRef,
    fields,
  };
}

export async function deleteRpa(
  id: number,
  revision?: number
): Promise<unknown> {
  if (!Number.isSafeInteger(revision) || (revision ?? -1) < 0) {
    throw new Error('RPA 数据版本缺失，请刷新后重试');
  }
  return await http.delete(`/api/rpa/${id}`, { params: { revision } });
}

export async function getRpaList(params: {
  name?: string;
}): Promise<RpaInfo[]> {
  return await http.get(`/api/rpa/list`, { params });
}

/** 原React没有独立RPA调试入口；供既有调用方复用，节点单调试仍走共同workflow/node/debug。 */
export function prepareRpaDebug(
  assistantId: number,
  projectId: string,
  execPosition: string,
  params: Record<string, unknown>
): RpaDebugHandle {
  synchronizeRpaDebugScope();
  return rpaDebug.newDebug(assistantId, projectId, execPosition, params, uuid);
}
export interface RpaDebugListener {
  onData?: (frame: Record<string, unknown>) => void;
  onControl?: (readback: RpaDebugReadback) => void;
  onPending?: (message: string) => void;
}
export function readRpaDebug(
  handle: RpaDebugHandle,
  listener: RpaDebugListener = {}
): { result: Promise<RpaDebugReadback>; detach: () => void } {
  const headers = debugHeaders(handle, true);
  const body = rpaDebug.request(handle);
  if (activeRpaStreams.has(handle.requestKey))
    throw new Error('此RPA调试流正在回读，请先结束原连接');
  const controller = new AbortController();
  activeRpaStreams.set(handle.requestKey, controller);
  const current = (): boolean => {
    synchronizeRpaDebugScope();
    return rpaDebug.current(handle);
  };
  let pendingNotified = false;
  const pending = (state: RpaDebugReadback): void => {
    if (!pendingNotified && !state.confirmed) {
      pendingNotified = true;
      listener.onPending?.(state.message);
    }
  };
  const result = (async (): Promise<RpaDebugReadback> => {
    try {
      await fetchEventSource(`${baseURL.replace(/\/$/, '')}/api/rpa/debug`, {
        method: 'POST',
        headers: {
          ...headers,
          'Content-Type': 'application/json',
          Accept: 'text/event-stream',
        },
        body,
        signal: controller.signal,
        openWhenHidden: true,
        async onopen(response) {
          if (!current()) throw new Error('RPA调试登录或空间已变化');
          if (
            !response.ok ||
            !response.headers.get('content-type')?.includes('text/event-stream')
          )
            throw new Error(`中心RPA调试未接受回读（${response.status}）`);
        },
        onmessage(event) {
          if (controller.signal.aborted || !current()) {
            controller.abort();
            return;
          }
          const packet = rpaDebug.receive(
            handle,
            event.event || 'message',
            event.data,
            event.id
          );
          if (packet.kind === 'data') listener.onData?.(packet.frame);
          else if (packet.kind === 'control')
            listener.onControl?.(packet.readback);
        },
        onerror(error) {
          throw error;
        },
      });
    } catch (error) {
      if (current()) {
        const state = rpaDebug.readback(handle);
        pending(state);
      } else throw new Error('RPA调试句柄已失效，旧流不能更新当前空间');
    } finally {
      controller.abort();
      if (activeRpaStreams.get(handle.requestKey) === controller)
        activeRpaStreams.delete(handle.requestKey);
    }
    if (!current()) throw new Error('RPA调试句柄已失效');
    const state = rpaDebug.readback(handle);
    pending(state);
    return state;
  })();
  return { result, detach: () => controller.abort() };
}
export async function cancelRpaDebug(
  handle: RpaDebugHandle
): Promise<RpaDebugReadback> {
  const headers = debugHeaders(handle);
  // 立即向中心登记同key取消意向；本地断开不冒充远端已停止，也不要求先取得operationId。
  const response = http.post<unknown, unknown>(
    '/api/rpa/debug/cancel',
    {},
    { headers }
  );
  activeRpaStreams.get(handle.requestKey)?.abort();
  const receipt = await response;
  synchronizeRpaDebugScope();
  return rpaDebug.cancellation(handle, receipt);
}
