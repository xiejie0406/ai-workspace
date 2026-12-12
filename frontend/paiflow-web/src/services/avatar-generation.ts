import http, {
  hydrateOwnedFiles,
  normalizeOwnedFileRequest,
} from '@/utils/http';
import { assistRequest } from '@/utils/prompt-assist';
import {
  captureConversationScope,
  requireConversationScope,
} from '@/utils/conversation-application';

/** 原头像String成功回执保留；排队核对同Run，最终String只能是已授权私有对象。 */
export async function generateOwnedAvatar(
  params: { name: string; botDesc?: string },
  signal?: AbortSignal
): Promise<string> {
  if (
    !params ||
    typeof params.name !== 'string' ||
    !params.name.trim() ||
    params.name.length > 128 ||
    (params.botDesc !== undefined && typeof params.botDesc !== 'string') ||
    (params.botDesc?.length || 0) > 2000
  )
    throw new Error('请填写有效智能体名称与功能描述');
  const body = Object.freeze({
      name: params.name,
      botDesc: params.botDesc || '',
    }),
    scope = captureConversationScope(),
    receipt = assistRequest('bot-avatar', JSON.stringify(body));
  let requestId: string | undefined, runId: string | undefined;
  const current = (): void => {
    requireConversationScope(scope);
    if (signal?.aborted || !receipt.valid())
      throw new Error('头像等待已取消或作用域已变化；实际执行仍须核对中心');
  };
  for (let attempt = 0; attempt < 240; attempt++) {
    current();
    const result = await http.post<unknown, unknown>(
      '/bot/ai-avatar-gen',
      body,
      { headers: receipt.headers, signal }
    );
    current();
    if (typeof result === 'string') {
      if (
        !/^paiflow-file:[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/.test(
          result
        )
      )
        throw new Error('头像成功回执不是中心私有对象引用');
      const shown = await hydrateOwnedFiles({ avatar: result });
      current();
      if (
        !shown.avatar.startsWith('blob:') ||
        normalizeOwnedFileRequest(shown).avatar !== result
      )
        throw new Error('头像尚未有当前作用域受控对象回读');
      receipt.complete();
      return shown.avatar;
    }
    if (!result || typeof result !== 'object' || Array.isArray(result))
      throw new Error('头像回执无效');
    const data = result as Record<string, unknown>;
    if (
      data.schemaVersion !== 'paiflow.image-generation.v1' ||
      data.phase !== 'pending' ||
      typeof data.requestId !== 'string' ||
      !/^[A-Za-z0-9_-]{1,128}$/.test(data.requestId) ||
      typeof data.runId !== 'string' ||
      !/^[A-Za-z0-9_-]{1,128}$/.test(data.runId) ||
      (requestId && requestId !== data.requestId) ||
      (runId && runId !== data.runId)
    )
      throw new Error('头像排队回执不属于同一正式运行');
    requestId = data.requestId;
    runId = data.runId;
    await new Promise<void>((resolve, reject) => {
      if (signal?.aborted) {
        reject(new Error('头像等待已取消'));
        return;
      }
      const abort = (): void => {
        clearTimeout(timer);
        signal?.removeEventListener('abort', abort);
        reject(new Error('头像等待已取消，实际任务请核对中心'));
      };
      const timer = setTimeout(() => {
        signal?.removeEventListener('abort', abort);
        resolve();
      }, 750);
      signal?.addEventListener('abort', abort, { once: true });
    });
  }
  throw new Error('头像尚未确认完成，同一描述重试将继续核对原运行');
}
