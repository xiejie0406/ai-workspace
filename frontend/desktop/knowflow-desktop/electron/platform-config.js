const DEFAULT_WEB_URL = 'http://127.0.0.1:5173/knowflow/index'

function readConfig(env = {}, stored = {}) {
  const webUrl = new URL(env.KNOWFLOW_WEB_URL || stored.webUrl || DEFAULT_WEB_URL)
  const loopback = ['localhost', '127.0.0.1', '[::1]'].includes(webUrl.hostname)
  if (webUrl.protocol !== 'https:' && !(webUrl.protocol === 'http:' && loopback)) {
    throw new Error('若依网页地址须为 HTTPS 或本机 HTTP 地址')
  }
  if (webUrl.username || webUrl.password) throw new Error('网页地址不能包含账号或密码')
  const apiBaseUrl = env.KNOWFLOW_API_BASE_URL || stored.apiBaseUrl || new URL('/dev-api', webUrl).href
  return { webUrl: webUrl.href, apiBaseUrl }
}

function isExternalUrl(value) {
  try { return ['https:', 'http:'].includes(new URL(value).protocol) } catch { return false }
}

module.exports = { readConfig, isExternalUrl }
