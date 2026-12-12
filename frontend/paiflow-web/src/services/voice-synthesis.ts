import http from '@/utils/http';
import useSpaceStore from '@/store/space-store';
import { v4 as uuid } from 'uuid';
import { validateTtsSigningReceipt } from '@/utils/tts-signing';
import type { TtsSigningReceipt } from '@/utils/tts-signing';
function scope(): string {
  const token = localStorage.getItem('accessToken');
  if (!token) throw new Error('请先登录平台后合成语音');
  const state = useSpaceStore.getState();
  return JSON.stringify([
    token,
    state.spaceType,
    state.enterpriseId,
    state.spaceId,
  ]);
}
export interface VoiceSynthesisLease {
  valid(): boolean;
  release(): void;
}
/** 继续使用唯一平台会话/空间；切换立即结束原播放器，迟到签发不连接。 */
export function voiceSynthesisLease(onChange: () => void): VoiceSynthesisLease {
  const original = scope();
  let released = false;
  const valid = (): boolean => {
    try {
      return !released && scope() === original;
    } catch {
      return false;
    }
  };
  const changed = (): void => {
    if (!released && !valid()) onChange();
  };
  const unsubscribe = useSpaceStore.subscribe(changed);
  const storage = (event: StorageEvent): void => {
    if (event.key === 'accessToken' || event.key === null) changed();
  };
  window.addEventListener('storage', storage);
  return {
    valid,
    release: () => {
      released = true;
      unsubscribe();
      window.removeEventListener('storage', storage);
    },
  };
}
const requests = new WeakMap<
  FormData,
  { scope: string; key: string; identity: string }
>();
export async function requestTtsSign(
  params: FormData
): Promise<TtsSigningReceipt> {
  const captured = scope();
  const state = useSpaceStore.getState();
  const text = params.get('text');
  const voice = params.get('tts');
  if (
    params.getAll('text').length !== 1 ||
    params.getAll('tts').length !== 1 ||
    typeof text !== 'string' ||
    typeof voice !== 'string' ||
    [...params.keys()].some(key => key !== 'text' && key !== 'tts')
  )
    throw new Error('语音合成仅接受原文本和发音人');
  const identity = JSON.stringify([text, voice]);
  let request = requests.get(params);
  if (!request || request.scope !== captured || request.identity !== identity) {
    request = { scope: captured, key: uuid(), identity };
    requests.set(params, request);
  }
  const response = await http.post<unknown, unknown>(
    '/iflygpt/api/tts_sign',
    params,
    {
      headers: {
        'Content-Type': 'multipart/form-data',
        'X-PaiFlow-Request-Key': request.key,
        'space-id': state.spaceId,
      },
    }
  );
  if (scope() !== captured) throw new Error('语音合成会话或空间已变化');
  return validateTtsSigningReceipt(response);
}
