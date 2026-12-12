// 经主对话交接后，正常重开登录页一次，仅记录已知异常特征和源文件位置。
const fs = require('node:fs')
const path = require('node:path')
const automator = require('miniprogram-automator')
const endpoint = process.env.MEDICAL_AUTOMATION_ENDPOINT || 'ws://127.0.0.1:18087'
const address = new URL(endpoint)
if (address.protocol !== 'ws:' || !['127.0.0.1', 'localhost', '[::1]'].includes(address.hostname)) throw new Error('仅允许本机官方自动化端口')
;(async () => {
  const mp = await automator.connect({ wsEndpoint: endpoint })
  const events = []
  function summarize(kind, event) {
    const raw = JSON.stringify(event)
    events.push({ kind, keys: Object.keys(event || {}), knownErrors: [...new Set(raw.match(/(?:ReferenceError:\s*)?(?:document|resolve|window|__webpack_require__) is not defined|Loading chunk [a-zA-Z0-9_/-]+ failed|request:fail[^"\\\n]{0,80}(?:domain|合法域名)/g) || [])], sources: [...new Set(raw.match(/[a-zA-Z0-9_/-]+\.js:\d+:\d+/g) || [])].slice(0, 8) })
  }
  mp.on('exception', event => summarize('exception', event))
  mp.on('console', event => summarize('console', event))
  try {
    let page
    let routeError = null
    try { page = await mp.reLaunch('/pages/login/login') }
    catch (error) { routeError = /timeout/i.test(error.message) ? 'automator response timeout' : 'reLaunch returned error; raw message withheld' }
    await new Promise(resolve => setTimeout(resolve, 1500))
    const result = { reLaunchCount: 1, currentPage: page ? page.path : null, routeError, events, inputCount: page ? (await page.$$('input')).length : null }
    fs.writeFileSync(path.join(__dirname, '../logs/miniapp-login-trace.json'), JSON.stringify(result, null, 2) + '\n')
    console.log(JSON.stringify(result))
  } finally { await mp.disconnect() }
})().catch(error => { console.error(error.message); process.exitCode = 1 })
