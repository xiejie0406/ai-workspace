import http, { normalizeOwnedFileRequest } from '@/utils/http';
import { assistRequest } from '@/utils/prompt-assist';
export interface OwnedGeneratedImage {
  downloadLink: string;
  s3Key: string;
  fileRef: string;
  schemaVersion: 'paiflow.image-generation.v1';
  phase: 'completed';
  requestId: string;
  runId: string;
  state: 'UPLOADED';
}
function record(value: unknown): value is Record<string, unknown> {
  return !!value && typeof value === 'object' && !Array.isArray(value);
}
/** 旧image/gen保留原图片对象字段；排队只回读同Run，图片必须已进入055私有文件注册。 */
export async function generateOwnedImage(
  content: string,
  signal?: AbortSignal
): Promise<OwnedGeneratedImage> {
  if (typeof content !== 'string' || !content.trim() || content.length > 2000)
    throw new Error('图片描述须为1至2000个字符');
  const receipt = assistRequest('image-gen', content);
  let requestId: string | null = null,
    runId: string | null = null;
  for (let count = 0; count < 240; count++) {
    if (signal?.aborted || !receipt.valid())
      throw new Error('已停止图片等待或原空间已变化；真实运行仍由中心核对');
    const data = await http.get<unknown, unknown>(
      `/image/gen?content=${encodeURIComponent(content)}`,
      { headers: receipt.headers, signal }
    );
    if (signal?.aborted || !receipt.valid())
      throw new Error('图片结果所属页面或空间已结束');
    if (
      !record(data) ||
      data.schemaVersion !== 'paiflow.image-generation.v1' ||
      typeof data.requestId !== 'string' ||
      !/^[A-Za-z0-9_-]{1,128}$/.test(data.requestId) ||
      typeof data.runId !== 'string' ||
      !/^[A-Za-z0-9_-]{1,128}$/.test(data.runId) ||
      (requestId && requestId !== data.requestId) ||
      (runId && runId !== data.runId)
    )
      throw new Error('图片回执缺少同一正式Run来源');
    requestId = data.requestId;
    runId = data.runId;
    if (data.phase === 'completed') {
      if (
        data.state !== 'UPLOADED' ||
        typeof data.s3Key !== 'string' ||
        !/^([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})$/.test(
          data.s3Key
        ) ||
        data.fileRef !== `paiflow-file:${data.s3Key}` ||
        typeof data.downloadLink !== 'string' ||
        normalizeOwnedFileRequest(data).downloadLink !== data.fileRef
      )
        throw new Error('图片尚未有当前空间受控文件回读，不能接受Provider URL');
      receipt.complete();
      return data as unknown as OwnedGeneratedImage;
    }
    if (data.phase !== 'pending')
      throw new Error('图片回执没有明确的等待或完成状态');
    await new Promise<void>((resolve, reject) => {
      if (signal?.aborted) {
        reject(new Error('图片等待已中止'));
        return;
      }
      const abort = (): void => {
        clearTimeout(timer);
        signal?.removeEventListener('abort', abort);
        reject(new Error('图片等待已中止，实际执行请核对中心'));
      };
      const timer = setTimeout(() => {
        signal?.removeEventListener('abort', abort);
        resolve();
      }, 750);
      signal?.addEventListener('abort', abort, { once: true });
    });
  }
  throw new Error('图片尚未取得已确认终态，同样描述重试将核对原运行');
}
