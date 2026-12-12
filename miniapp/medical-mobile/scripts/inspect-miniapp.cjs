// 只连接主对话已开启的官方自动化实例；不启动/关闭IDE，不更改项目、身份或业务数据。
const endpoint = process.env.MEDICAL_AUTOMATION_ENDPOINT
if (!endpoint) throw new Error('请先由主对话开启官方 cli auto，再设置 MEDICAL_AUTOMATION_ENDPOINT')
const address = new URL(endpoint)
if (address.protocol !== 'ws:' || !['127.0.0.1', 'localhost', '[::1]'].includes(address.hostname)) throw new Error('仅允许连接本机官方自动化端口')
const automator = require('miniprogram-automator')
;(async () => {
  const miniProgram = await automator.connect({ wsEndpoint: endpoint })
  try {
    const page = await miniProgram.currentPage()
    const system = await miniProgram.systemInfo()
    console.log(JSON.stringify({ connected: true, currentPage: page ? page.path : null, platform: system.platform, SDKVersion: system.SDKVersion }))
  } finally { await miniProgram.disconnect() }
})().catch(error => { console.error(error.message); process.exitCode = 1 })
