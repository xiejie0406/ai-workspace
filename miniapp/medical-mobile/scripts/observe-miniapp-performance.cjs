// 45秒被动监听：不输入、不切页、不重载、不读取请求/响应正文或认证头。
const fs = require('node:fs')
const automator = require('miniprogram-automator')
const endpoint = process.env.MEDICAL_AUTOMATION_ENDPOINT || 'ws://127.0.0.1:18087'
const parsed = new URL(endpoint)
if (parsed.protocol !== 'ws:' || !['127.0.0.1', 'localhost', '[::1]'].includes(parsed.hostname)) throw new Error('仅允许本机自动化端口')
function resource(raw) {
  try {
    const u = new URL(raw)
    if (!['http:', 'https:'].includes(u.protocol)) return { category: 'non-http' }
    const privateImage = u.pathname.includes('/uploads/image')
    return { host: u.host, path: privateImage ? '/medical/app/uploads/image/[private]' : u.pathname, category: privateImage ? 'private-image' : u.pathname.includes('/medical/app/') ? 'medical-api' : /\.(mp4|m3u8|webm)$/i.test(u.pathname) ? 'video' : /\.(png|jpe?g|gif|webp|svg)$/i.test(u.pathname) ? 'image' : 'other' }
  } catch { return { category: 'unparsed' } }
}
;(async () => {
  const mp = await automator.connect({ wsEndpoint: endpoint })
  const started = Date.now(), requests = new Map(), routes = [], errors = []
  let inflight = false, timer
  const cdp = mp.CDP()
  function summarizeError(domain, event, params) {
    const raw = JSON.stringify(params)
    const categories = ['TypeError', 'ReferenceError', 'request:fail', 'not in domain list', '401', '404', 'Loading chunk', 'videoError', 'imageError'].filter(x => raw.includes(x))
    if (!categories.length) return
    const timestamp = params.timestamp || params.entry && params.entry.timestamp
    errors.push({ domain, event, categories, eventTimestamp: timestamp || null, currentWindowConfirmed: typeof timestamp === 'number' && timestamp > started - 1000, sources: [...new Set(raw.match(/[a-zA-Z0-9_/-]+\.js:\d+:\d+/g) || [])].slice(0, 6) })
  }
  cdp.onEvent((domain, event, p) => {
    if (domain !== 'Network') { summarizeError(domain, event, p); return }
    if (!p.requestId || !['requestWillBeSent', 'responseReceived', 'loadingFinished', 'loadingFailed'].includes(event)) return
    const record = requests.get(p.requestId) || {}
    if (event === 'requestWillBeSent') {
      Object.assign(record, resource(p.request.url), { method: p.request.method, type: p.type, start: p.timestamp, observedStart: Date.now() - started })
    } else if (event === 'responseReceived') {
      Object.assign(record, resource(p.response.url), { status: p.response.status, mimeType: p.response.mimeType, responseAt: p.timestamp, fromDiskCache: !!p.response.fromDiskCache })
    } else {
      record.end = p.timestamp
      record.bytes = p.encodedDataLength
      record.failed = event === 'loadingFailed'
      if (record.failed) record.failureClass = /domain/i.test(p.errorText || '') ? 'domain' : /not found|404/i.test(p.errorText || '') ? 'not-found' : /timeout/i.test(p.errorText || '') ? 'timeout' : 'network-error'
      if (typeof record.start === 'number' && typeof record.end === 'number') record.durationMs = Math.round((record.end - record.start) * 1000)
    }
    requests.set(p.requestId, record)
  })
  mp.on('exception', p => summarizeError('App', 'exception', p))
  async function pollRoute() {
    if (inflight) return
    inflight = true
    const start = Date.now()
    try {
      const page = await mp.currentPage()
      const route = page && page.path
      if (!routes.length || routes[routes.length - 1].route !== route) routes.push({ route, observedAtMs: Date.now() - started, queryDurationMs: Date.now() - start })
    } catch { routes.push({ routeProbeFailed: true, observedAtMs: Date.now() - started }) }
    finally { inflight = false }
  }
  try {
    await cdp.enable()
    await cdp.sendCommand('Network', 'enable', { maxTotalBufferSize: 0, maxResourceBufferSize: 0 })
    await cdp.sendCommand('Runtime', 'enable', {})
    await cdp.sendCommand('Log', 'enable', {})
    await pollRoute()
    console.log(JSON.stringify({ passiveObservationStarted: true, durationSeconds: 45, route: routes[0] && routes[0].route }))
    timer = setInterval(pollRoute, 1500)
    await new Promise(resolve => setTimeout(resolve, 45000))
    clearInterval(timer)
    const result = { startedAt: new Date(started).toISOString(), observedForMs: Date.now() - started, routes, requests: [...requests.values()], errors, coldStart: '未触发或测量', switchLatency: '用户点击时间未采集；route观察时间和SDK查询耗时不可当切页耗时', sideEffects: 'No tap/input/navigation/reLaunch/mock/token injection/security changes; no headers or bodies read' }
    fs.writeFileSync('logs/miniapp-passive-performance.json', JSON.stringify(result, null, 2) + '\n')
    console.log(JSON.stringify(result))
  } finally { if (timer) clearInterval(timer); await mp.disconnect() }
})().catch(error => { console.error(error.message); process.exitCode = 1 })
