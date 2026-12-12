import http, { getLanguageCode } from '@/utils/http';
import { assistRequest } from '@/utils/prompt-assist';
type Purpose = 'bot-prologue' | 'bot-sentence' | 'bot-input-example';
interface Pending {
  schemaVersion: 'paiflow.bot-assist.v1';
  phase: 'pending';
  requestId: string;
  runId: string;
}
function queued(value: unknown): value is Pending {
  return (
    !!value &&
    typeof value === 'object' &&
    'schemaVersion' in value &&
    value.schemaVersion === 'paiflow.bot-assist.v1' &&
    'phase' in value &&
    value.phase === 'pending'
  );
}
/** 原同步页面只收到实际解析结果；未知重试沿用049原请求key，轮询不派第二个Run。 */
export function botAssist(
  purpose: 'bot-prologue',
  input: Record<string, unknown>,
  signal?: AbortSignal
): Promise<string>;
export function botAssist(
  purpose: 'bot-input-example',
  input: Record<string, unknown>,
  signal?: AbortSignal
): Promise<string[]>;
export function botAssist(
  purpose: 'bot-sentence',
  input: Record<string, unknown>,
  signal?: AbortSignal
): Promise<Record<string, unknown>>;
export async function botAssist(
  purpose: Purpose,
  input: Record<string, unknown>,
  signal?: AbortSignal
): Promise<unknown> {
  const frozen: Record<string, unknown> = JSON.parse(JSON.stringify(input));
  if (
    (purpose === 'bot-sentence' &&
      (typeof frozen.sentence !== 'string' || !frozen.sentence.trim())) ||
    (purpose === 'bot-prologue' &&
      (typeof frozen.name !== 'string' || !frozen.name.trim()))
  )
    throw new Error('助手辅助输入必须为原非空字符串');
  const language = getLanguageCode();
  const identity = JSON.stringify([language, frozen]);
  const request = assistRequest(purpose, identity);
  const headers = { ...request.headers, 'Accept-Language': language };
  let first: Pending | null = null;
  for (let count = 0; count < 180; count++) {
    if (signal?.aborted || !request.valid())
      throw new Error('辅助等待已中止或空间已变化；原运行结果仍由中心保留');
    let result: unknown;
    if (purpose === 'bot-sentence')
      result = await http.post<unknown, unknown>(
        `/bot/ai-sentence-gen?sentence=${encodeURIComponent(String(frozen.sentence))}`,
        undefined,
        { headers, signal }
      );
    else if (purpose === 'bot-prologue')
      result = await http.post<unknown, unknown>(
        '/bot/ai-prologue-gen',
        { name: frozen.name },
        { headers, signal }
      );
    else {
      const form = new FormData();
      for (const key of ['botName', 'botDesc', 'prompt']) {
        if (
          frozen[key] !== undefined &&
          frozen[key] !== null &&
          typeof frozen[key] !== 'string'
        )
          throw new Error('原示例生成字段必须为字符串');
        form.set(key, String(frozen[key] ?? ''));
      }
      result = await http.post<unknown, unknown>(
        '/bot/generate-input-example',
        form,
        {
          headers: { ...headers, 'Content-Type': 'multipart/form-data' },
          signal,
        }
      );
    }
    if (signal?.aborted || !request.valid())
      throw new Error('辅助结果属于已结束的页面或原空间');
    if (!queued(result)) {
      if (
        purpose === 'bot-prologue'
          ? typeof result !== 'string' || !result.trim()
          : purpose === 'bot-input-example'
            ? !Array.isArray(result) ||
              result.some(item => typeof item !== 'string')
            : !result ||
              typeof result !== 'object' ||
              !('promptStructList' in result) ||
              !Array.isArray(result.promptStructList)
      )
        throw new Error('助手辅助未返回原业务结果');
      request.complete();
      return result;
    }
    if (
      !/^[A-Za-z0-9_-]{1,128}$/.test(result.requestId) ||
      !/^[A-Za-z0-9_-]{1,128}$/.test(result.runId) ||
      (first &&
        (first.runId !== result.runId || first.requestId !== result.requestId))
    )
      throw new Error('助手辅助回读替换了同一次固定运行');
    first = result;
    await new Promise<void>((resolve, reject) => {
      if (signal?.aborted) {
        reject(new Error('辅助等待已中止'));
        return;
      }
      const abort = (): void => {
        clearTimeout(timer);
        signal?.removeEventListener('abort', abort);
        reject(new Error('辅助等待已中止，原运行仍由中心核对'));
      };
      const timer = setTimeout(() => {
        signal?.removeEventListener('abort', abort);
        resolve();
      }, 750);
      signal?.addEventListener('abort', abort, { once: true });
    });
  }
  throw new Error('助手辅助仍未得到终态，同样内容重试将核对原运行');
}
