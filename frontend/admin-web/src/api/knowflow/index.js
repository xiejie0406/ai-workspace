import platformRequest from '@/utils/request'
import { modulePath, connectSSE } from './stream'
export { connectSSE } from './stream'
const requestId = () => globalThis.crypto?.randomUUID?.() || `kf-${Date.now()}-${Math.random().toString(16).slice(2)}`
// 只适配原业务response.data形状；认证与错误处理复用若依request。
const send = async (method, url, data, config = {}) => {
  const headers = { ...config.headers }
  if (url.includes('/finance')) {
    headers['X-Request-Id'] ||= requestId()
    if (method !== 'get') headers['Idempotency-Key'] ||= requestId()
  }
  if (data instanceof FormData) headers['Content-Type'] = undefined
  const body = await platformRequest({ ...config, method, url: modulePath(url), data, timeout: config.timeout || 60000, headers })
  return { data: body }
}
export const request = {
  get: (url, config) => send('get', url, undefined, config),
  post: (url, data, config) => send('post', url, data, config),
  put: (url, data, config) => send('put', url, data, config),
  patch: (url, data, config) => send('patch', url, data, config),
  delete: (url, config) => send('delete', url, undefined, config)
}
export const chatWithLoveApp = (message, chatId) => connectSSE('/ai/love_app/chat/sse', { message, chatId })
export const chatWithManus = message => connectSSE('/ai/manus/chat', { message })
export default { chatWithLoveApp, chatWithManus }
