import { fetchEventSource } from '@microsoft/fetch-event-source';
import type { FetchEventSourceInit } from '@microsoft/fetch-event-source';
import { v4 as uuid } from 'uuid';
import { message } from 'antd';
import { getAuthorization } from '@/components/workflow/utils';
import useSpaceStore from '@/store/space-store';

// 原组件复用同一作用域和准确请求体的重放编号，未知结果不自动重派。
const pending = new Map<string, string>();
let activeScope: string | null = null;
function scope(): string {
  const state = useSpaceStore.getState();
  return JSON.stringify([
    getAuthorization(),
    state.spaceType,
    state.enterpriseId,
    state.spaceId,
  ]);
}
export function assistRequest(
  purpose: string,
  body: string
): {
  headers: Record<string, string>;
  valid: () => boolean;
  complete: () => void;
} {
  const captured = scope();
  if (activeScope !== captured) {
    pending.clear();
    activeScope = captured;
  }
  const slot = JSON.stringify([captured, purpose, body]);
  if (!pending.has(slot)) {
    if (pending.size >= 128)
      throw new Error('辅助请求待核对记录已满，请先处理已有请求');
    pending.set(slot, uuid());
  }
  const space = useSpaceStore.getState().spaceId;
  return {
    headers: {
      Authorization: getAuthorization(),
      'X-PaiFlow-Request-Key': pending.get(slot)!,
      ...(space ? { 'space-id': String(space) } : {}),
    },
    valid: () => scope() === captured,
    complete: () => {
      pending.delete(slot);
    },
  };
}
export async function fetchPromptAssist(
  url: string,
  options: FetchEventSourceInit
): Promise<void> {
  let receipt: ReturnType<typeof assistRequest>;
  try {
    receipt = assistRequest(url, String(options.body || ''));
  } catch (error) {
    message.error(error instanceof Error ? error.message : '辅助请求准备失败');
    options.onerror?.(error);
    options.onclose?.();
    return;
  }
  const controller = new AbortController();
  options.signal?.addEventListener('abort', () => controller.abort(), {
    once: true,
  });
  if (options.signal?.aborted) controller.abort();
  let ended = false;
  try {
    await fetchEventSource(url, {
      ...options,
      signal: controller.signal,
      headers: { ...options.headers, ...receipt.headers },
      async onopen(response) {
        if (!receipt.valid()) throw new Error('辅助请求空间或登录已变化');
        if (
          !response.ok ||
          !response.headers.get('content-type')?.includes('text/event-stream')
        ) {
          throw new Error(`辅助服务未就绪或请求被拒绝（${response.status}）`);
        }
        await options.onopen?.(response);
      },
      onmessage(event) {
        if (controller.signal.aborted) return;
        if (!receipt.valid()) {
          controller.abort();
          return;
        }
        if (event.data) {
          const data = JSON.parse(event.data);
          if (data?.header?.status === 2) {
            ended = true;
            if (data.runState !== 'EFFECT_UNKNOWN') receipt.complete();
            if (data?.header?.code !== 0)
              throw new Error('辅助运行失败或结果需要核对');
          }
        }
        options.onmessage?.(event);
      },
      onclose() {
        if (controller.signal.aborted) return;
        if (!ended)
          throw new Error('辅助运行连接中断，请用相同输入重试回读原运行');
        options.onclose?.();
      },
      onerror(error) {
        throw error;
      },
    });
  } catch (error) {
    controller.abort();
    if (receipt.valid() && !options.signal?.aborted)
      message.error(error instanceof Error ? error.message : '辅助请求失败');
    if (!options.signal?.aborted) {
      options.onerror?.(error);
      options.onclose?.();
    }
  }
}
