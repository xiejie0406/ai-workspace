// 只读检查Vue状态和穿透shadow tree的CDP控件；不输出验证码、UUID、输入值或令牌。
const fs = require('node:fs')
const path = require('node:path')
const automator = require('miniprogram-automator')
const endpoint = process.env.MEDICAL_AUTOMATION_ENDPOINT || 'ws://127.0.0.1:18087'
const address = new URL(endpoint)
if (address.protocol !== 'ws:' || !['127.0.0.1', 'localhost', '[::1]'].includes(address.hostname)) throw new Error('仅允许本机自动化端口')
;(async () => {
  const mp = await automator.connect({ wsEndpoint: endpoint })
  try {
    const page = await mp.currentPage()
    if (!page || page.path !== 'pages/login/login') throw new Error('当前不是登录页，停止只读探测')
    const native = await mp.evaluate(() => {
      const pages = getCurrentPages()
      const current = pages[pages.length - 1]
      const root = current && current.$vm
      const child = root && root.$children.find(item => Object.prototype.hasOwnProperty.call(item.$data || {}, 'captchaEnabled'))
      const data = child && child.$data || {}
      return { pageMounted: !!(root && root._isMounted), loginMounted: !!(child && child._isMounted), loginDataKeys: Object.keys(data), captchaImageLoaded: typeof data.captchaImage === 'string' && data.captchaImage.indexOf('data:image/') === 0, captchaEnabled: typeof data.captchaEnabled === 'boolean' ? data.captchaEnabled : null, loadingCaptcha: typeof data.loadingCaptcha === 'boolean' ? data.loadingCaptcha : null, submitting: typeof data.submitting === 'boolean' ? data.submitting : null }
    })
    const cdp = mp.CDP()
    await cdp.enable()
    await cdp.sendCommand('DOM', 'enable', {})
    const tree = await cdp.sendCommand('DOM', 'getDocument', { depth: -1, pierce: true })
    const nodes = []
    function walk(node) {
      if (!node || typeof node !== 'object') return
      const attributes = {}
      const pairs = node.attributes || []
      for (let i = 0; i < pairs.length; i += 2) if (['class', 'id', 'name', 'placeholder', 'password', 'form-type', 'type'].includes(pairs[i])) attributes[pairs[i]] = pairs[i + 1]
      if (node.nodeName || node.localName) nodes.push({ nodeId: node.nodeId, nodeName: node.nodeName, localName: node.localName, attributes })
      for (const key of ['children', 'shadowRoots']) if (Array.isArray(node[key])) node[key].forEach(walk)
      if (node.contentDocument) walk(node.contentDocument)
    }
    walk(tree.root)
    const result = { page: page.path, native, nodeCount: nodes.length, controls: nodes.filter(node => ['input', 'button', 'image', 'navigator', 'form'].includes(node.nodeName)), componentPaths: nodes.filter(node => node.nodeName && node.nodeName.includes('/')).map(node => node.nodeName), networkConclusion: native.captchaImageLoaded ? '登录实例已取得验证码，本次验证码请求未被域名检查阻断' : '未观察到验证码，仅此无法判断网络拒绝原因', actionBoundary: 'nodeId仅对此次树有效；脚本没有输入、点击、截图、重载、身份注入或IDE启动/关闭' }
    if (process.argv.includes('--protocol')) {
      const protocol = (await cdp.listProtocol()).filter(domain => ['Input', 'MDPForm', 'MDPElement', 'WxComponent'].includes(domain.domain))
      fs.writeFileSync(path.join(__dirname, '../logs/miniapp-action-protocol.json'), JSON.stringify(protocol, null, 2) + '\n')
      result.actionProtocolSaved = true
    }
    fs.writeFileSync(path.join(__dirname, '../logs/miniapp-login-readonly.json'), JSON.stringify(result, null, 2) + '\n')
    console.log(JSON.stringify(result))
  } finally { await mp.disconnect() }
})().catch(error => { console.error(error.message); process.exitCode = 1 })
