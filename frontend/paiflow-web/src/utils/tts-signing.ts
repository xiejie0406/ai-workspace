export const TTS_ENDPOINT =
  'wss://cbm01.cn-huabei-1.xf-yun.com/v1/private/mcd9m97e6';
export interface TtsSigningReceipt {
  appId: string;
  url: string;
  expiresAt: number;
  issued: true;
  payloadBinding: 'handshake-only';
  providerConnectionStatus: 'unverified';
}
/** 仅允许原私有TTS协议出口，返回签发不等于Provider已连接。不得记录签名URL。 */
export function validateTtsSigningReceipt(
  value: unknown,
  now = Date.now()
): TtsSigningReceipt {
  if (!value || typeof value !== 'object')
    throw new Error('语音合成签发回执无效');
  const item = value as Record<string, unknown>;
  if (
    typeof item.appId !== 'string' ||
    !/^[A-Za-z0-9_-]{1,64}$/.test(item.appId) ||
    typeof item.url !== 'string' ||
    item.url.length > 4096 ||
    typeof item.expiresAt !== 'number' ||
    !Number.isSafeInteger(item.expiresAt) ||
    item.expiresAt * 1000 <= now ||
    item.expiresAt * 1000 > now + 65000 ||
    item.issued !== true ||
    item.payloadBinding !== 'handshake-only' ||
    item.providerConnectionStatus !== 'unverified'
  )
    throw new Error('语音签发已过期或来源无效');
  let url: URL;
  try {
    url = new URL(item.url);
  } catch {
    throw new Error('语音合成签名地址无效');
  }
  if (
    `${url.origin}${url.pathname}` !== TTS_ENDPOINT ||
    url.username ||
    url.password ||
    url.hash ||
    [...url.searchParams.keys()].sort().join(',') !==
      'authorization,date,host' ||
    url.searchParams.get('host') !== url.hostname ||
    !url.searchParams.get('date') ||
    !/^[A-Za-z0-9+/]+={0,2}$/.test(url.searchParams.get('authorization') || '')
  )
    throw new Error('语音合成签名出口不匹配');
  return item as unknown as TtsSigningReceipt;
}
