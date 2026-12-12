import http from '@/utils/http';
import useSpaceStore from '@/store/space-store';
import { v4 as uuid } from 'uuid';
export interface PluginAuthorizationHandle {
  readonly intentId: string;
  redirect(): void;
}
interface ReadTool {
  id: unknown;
  revision?: number;
  version?: string;
}
interface Attempt {
  key: string;
  revision: number;
  version: string;
  expiresAt: number;
}
let scopeKey: string | null = null;
let generation = 0;
const pending = new Map<string, Attempt>();
function scope(): string | null {
  const token = localStorage.getItem('accessToken');
  const space = useSpaceStore.getState();
  return token
    ? JSON.stringify([
        token,
        space.spaceType,
        space.enterpriseId,
        space.spaceId,
      ])
    : null;
}
function synchronize(): void {
  const current = scope();
  if (current !== scopeKey) {
    scopeKey = current;
    generation++;
    pending.clear();
  }
}
useSpaceStore.subscribe(synchronize);
if (typeof window !== 'undefined')
  window.addEventListener('storage', event => {
    if (event.key === 'accessToken' || event.key === null) synchronize();
  });
export function pluginAuthorizationScopeGuard(): () => boolean {
  synchronize();
  const captured = scopeKey,
    epoch = generation;
  if (!captured) throw new Error('请先登录平台再准备插件授权');
  return () => {
    synchronize();
    return scopeKey === captured && generation === epoch;
  };
}
export interface AuthorizationReceipt {
  intentId: string;
  authorizationUrl: string;
  expiresAt: number;
}
/** 只接受中心待授权挑战；裸旧string不能触发任意URL跳转。 */
export function validatePluginAuthorization(
  value: unknown,
  tool: ReadTool,
  now = Date.now()
): AuthorizationReceipt {
  if (!value || typeof value !== 'object')
    throw new Error('插件授权没有中心意向回执');
  const item = value as Record<string, unknown>;
  if (
    item.schemaVersion !== 'paiflow.plugin-authorization.v1' ||
    item.state !== 'AUTHORIZATION_PENDING' ||
    item.installed !== false ||
    item.providerVerified !== false ||
    String(item.toolId) !== String(tool.id) ||
    item.revision !== tool.revision ||
    item.version !== tool.version ||
    item.returnPath !== '/plugin/create' ||
    typeof item.intentId !== 'string' ||
    !/^[A-Za-z0-9_-]{1,128}$/.test(item.intentId) ||
    typeof item.expiresAt !== 'number' ||
    !Number.isSafeInteger(item.expiresAt) ||
    item.expiresAt * 1000 <= now ||
    item.expiresAt * 1000 > now + 301000 ||
    typeof item.authorizationUrl !== 'string' ||
    item.authorizationUrl.length > 8192 ||
    typeof item.authorizationEndpoint !== 'string'
  )
    throw new Error('插件授权意向已过期或来源不匹配');
  try {
    const endpoint = new URL(item.authorizationEndpoint);
    const url = new URL(item.authorizationUrl);
    if (
      endpoint.protocol !== 'https:' ||
      endpoint.username ||
      endpoint.password ||
      endpoint.search ||
      endpoint.hash ||
      url.username ||
      url.password ||
      url.hash ||
      endpoint.origin !== url.origin ||
      endpoint.pathname !== url.pathname ||
      (endpoint.port && endpoint.port !== '443')
    )
      throw new Error();
  } catch {
    throw new Error('插件授权地址不属于批准的精确HTTPS端点');
  }
  return item as unknown as AuthorizationReceipt;
}
export async function preparePluginAuthorization(
  tool: ReadTool,
  returnPath: string
): Promise<PluginAuthorizationHandle> {
  synchronize();
  if (
    !scopeKey ||
    returnPath !== '/plugin/create' ||
    !/^\d{1,18}$/.test(String(tool.id)) ||
    Number(tool.id) < 1 ||
    !Number.isSafeInteger(tool.revision) ||
    Number(tool.revision) < 0 ||
    typeof tool.version !== 'string' ||
    !tool.version
  )
    throw new Error('请先读取当前工具的准确revision和固定版本后授权');
  const captured = scopeKey,
    epoch = generation;
  const valid = (): boolean => {
    synchronize();
    return scopeKey === captured && generation === epoch;
  };
  const slot = String(tool.id);
  let attempt = pending.get(slot);
  const now = Date.now();
  if (attempt && attempt.expiresAt <= now) {
    pending.delete(slot);
    attempt = undefined;
  }
  if (
    attempt &&
    (attempt.revision !== tool.revision || attempt.version !== tool.version)
  )
    throw new Error('此前授权意向待核对，不能改换工具版本重派');
  if (!attempt) {
    if (pending.size >= 128) throw new Error('待核对插件授权意向超过预算');
    attempt = {
      key: uuid(),
      revision: tool.revision!,
      version: tool.version,
      expiresAt: now + 300000,
    };
    pending.set(slot, attempt);
  }
  const active = attempt;
  const space = useSpaceStore.getState().spaceId;
  const response = await http.post<unknown, unknown>(
    `/iflygpt/plugin/user/install?infoId=${encodeURIComponent(String(tool.id))}&redirectUri=${encodeURIComponent(returnPath)}`,
    { revision: active.revision, version: active.version },
    {
      headers: {
        'X-PaiFlow-Request-Key': active.key,
        'If-Match': `"${active.revision}"`,
        'space-id': space,
      },
    }
  );
  if (!valid()) throw new Error('插件授权意向属于已结束的会话或空间');
  const receipt = validatePluginAuthorization(response, {
    id: tool.id,
    revision: active.revision,
    version: active.version,
  });
  active.expiresAt = receipt.expiresAt * 1000;
  return {
    intentId: receipt.intentId,
    redirect() {
      if (!valid() || Date.now() >= active.expiresAt)
        throw new Error('插件授权意向已失效，请重新核对');
      window.location.assign(receipt.authorizationUrl);
    },
  };
}
