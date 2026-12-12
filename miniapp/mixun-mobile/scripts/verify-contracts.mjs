import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'

const cache = new Map([['token', 'local-test-token'], ['uid', 7]])
const listeners = {}
const sent = []
const dispatched = []
globalThis.uni = {
  getStorageSync: key => cache.get(key),
  setStorageSync: (key, value) => cache.set(key, value),
  $emit() {},
  connectSocket: () => ({
    onOpen: callback => { listeners.open = callback },
    onMessage: callback => { listeners.message = callback },
    onError: callback => { listeners.error = callback },
    onClose: callback => { listeners.close = callback },
    send: ({ data, success }) => { sent.push(JSON.parse(data)); success({}) },
    close() {}
  })
}
globalThis.__mixunTestStore = { dispatch: async (name, message) => { dispatched.push([name, message]) } }
let source = await readFile(new URL('../utils/socket-channel.js', import.meta.url), 'utf8')
source = source.replace("import store from '../store/index.js'", 'const store = globalThis.__mixunTestStore')
source = source.replace("import { runtime } from './runtime.js'", "const runtime = { socketUrl: 'ws://127.0.0.1/mixun/ws' }")
const channel = await import('data:text/javascript;base64,' + Buffer.from(source).toString('base64'))
try {
  let settled = false
  const outgoing = channel.sendMsg({ type: 'privateChat', msgId: 'client-1', msgType: 1, msgContent: '测试' })
  outgoing.then(() => { settled = true })
  listeners.open()
  await Promise.resolve()
  assert.equal(settled, false, '网络发送成功不能当业务成功')
  assert.ok(sent.some(message => message.msgId === 'client-1'))
  await listeners.message({ data: JSON.stringify({ type: 'ack', msgId: 'client-1', id: 1 }) })
  await outgoing
  assert.equal(settled, true)
  const delivery = { type: 'privateChat', deliveryId: 17, msgId: 'server-1', msgType: 1, msgContent: '收到' }
  await listeners.message({ data: JSON.stringify(delivery) })
  assert.equal(dispatched.length, 2)
  assert.ok(sent.some(message => message.type === 'ack' && message.deliveryId === 17))
  await listeners.message({ data: JSON.stringify(delivery) })
  assert.equal(dispatched.length, 2, '重复投递不能重复入缓存')
  const failed = channel.sendMsg({ type: 'privateChat', msgId: 'client-2', msgType: 1, msgContent: '拒绝' })
  const rejection = assert.rejects(failed, /无权限/)
  await listeners.message({ data: JSON.stringify({ type: 'error', msgId: 'client-2', message: '无权限' }) })
  await rejection
  const retiredClose = listeners.close
  channel.reconnect()
  listeners.open()
  retiredClose()
  const afterReconnect = channel.sendMsg({ type: 'privateChat', msgId: 'client-reconnected', msgType: 1, msgContent: '连接已恢复' })
  assert.ok(sent.some(message => message.msgId === 'client-reconnected'), '旧连接延迟关闭不得清空新连接')
  await listeners.message({ data: JSON.stringify({ type: 'ack', msgId: 'client-reconnected', id: 3 }) })
  await afterReconnect
  cache.delete('token')
  await assert.rejects(channel.sendMsg({ msgId: 'client-3' }), /请先登录/)
} finally { channel.close() }

const modelSource = await readFile(new URL('../utils/legacy-model.js', import.meta.url), 'utf8')
const { default: bridge, getLegacyChildren } = await import('data:text/javascript;base64,' + Buffer.from(modelSource).toString('base64'))
assert.equal(bridge.computed.$legacyModelValue.get.call({ value: '旧值', modelValue: undefined }), '旧值')
assert.equal(bridge.computed.$legacyModelValue.get.call({ value: '旧值', modelValue: '新值' }), '新值')
const emitted = []
bridge.methods.$legacyEmit.call({ $emit: (...args) => emitted.push(args) }, false)
assert.deepEqual(emitted, [['update:modelValue', false], ['input', false]])
const parent = {}
const child = { $parent: parent }
bridge.beforeCreate.call(child)
assert.deepEqual(getLegacyChildren(parent), [child])
bridge.beforeUnmount.call(child)
assert.deepEqual(getLegacyChildren(parent), [])
console.log('PASS: authenticated socket, committed-send ACK, delivery deduplication, server rejection, Vue3 model bridge')

const paymentRequests = []
globalThis.__mixunPaymentRequest = async request => { paymentRequests.push(request); return { code: 0, data: { paymentMode: 'MOCK' } } }
uni.showModal = options => options.success({ confirm: true })
uni.showToast = () => {}
let paymentSource = await readFile(new URL('../utils/mock-payment.js', import.meta.url), 'utf8')
paymentSource = paymentSource.replace("import { apiResquest } from './requests.js'", 'const apiResquest = globalThis.__mixunPaymentRequest')
const payments = await import('data:text/javascript;base64,' + Buffer.from(paymentSource).toString('base64'))
assert.equal(await payments.completeMockPayment('order-opaque'), true)
assert.deepEqual(paymentRequests.at(-1), { url: 'wallet/mock-confirm', method: 'POST', data: { orderId: 'order-opaque' } })
uni.showModal = options => options.success({ confirm: false })
assert.equal(await payments.completeMockPayment('order-cancel'), false)
assert.equal(paymentRequests.at(-1).url, 'wallet/mock-cancel')
await assert.rejects(payments.completeMockPayment(''), /缺少订单号/)
console.log('PASS: explicit mock-payment confirmation, cancellation, missing-order rejection; no payment SDK')

let rechargeSource = await readFile(new URL('../api/recharge.js', import.meta.url), 'utf8')
rechargeSource = rechargeSource.replace("import { apiResquest } from '../utils/requests.js'", 'const apiResquest = globalThis.__mixunPaymentRequest')
rechargeSource = rechargeSource.replace("import { runtime, supplierEnabled } from '../utils/runtime.js'", "const runtime = { paymentMode: 'MOCK' }; const supplierEnabled = () => false")
const recharge = await import('data:text/javascript;base64,' + Buffer.from(rechargeSource).toString('base64'))
await recharge.createOrder({ rechargeProductId: 'product-1', rechargeChannel: 1 })
assert.equal(paymentRequests.at(-1).data.rechargeChannel, 99, '客户端只能下模拟渠道订单')
await recharge.mockWithdraw({ withdrawRmb: 13 })
assert.deepEqual(paymentRequests.at(-1), { url: 'wallet/mock-withdraw', method: 'POST', data: { withdrawRmb: 13 } })
const beforeRealWithdraw = paymentRequests.length
await assert.rejects(recharge.withdraw({ withdrawRmb: 13 }), /仅支持模拟提现/)
assert.equal(paymentRequests.length, beforeRealWithdraw, '模拟模式不得发出真实提现请求')
console.log('PASS: numeric mock-channel 99 and dedicated simulated-withdrawal contract in whole yuan')

cache.set('token', 'local-transport-token')
cache.set('uid', 77)
const httpRequests = []
uni.request = options => {
  httpRequests.push(options)
  options.success({ statusCode: 200, data: { code: 0, data: {} } })
}
let netSource = await readFile(new URL('../common/net.js', import.meta.url), 'utf8')
netSource = netSource.replace("import { runtime } from '@/utils/runtime.js'", "const runtime = { apiBase: 'http://127.0.0.1/mixun/api/' }")
netSource = netSource.replace("import { runtime, localResource } from '@/utils/runtime.js'", "const runtime = { apiBase: 'http://127.0.0.1/mixun/api/' }")
const net = await import('data:text/javascript;base64,' + Buffer.from(netSource).toString('base64'))
await net.post('legacy-route', {})
assert.equal(httpRequests.at(-1).header['X-App-Token'], 'local-transport-token')
assert.equal(httpRequests.at(-1).header.Authorization, 'Bearer local-transport-token')
await net.get('legacy-route', {})
assert.equal(httpRequests.at(-1).header['X-App-Token'], 'local-transport-token')
let oldRequestSource = await readFile(new URL('../utils/request.js', import.meta.url), 'utf8')
oldRequestSource = oldRequestSource.replace("import { runtime } from '@/utils/runtime.js'", "const runtime = { apiBase: 'http://127.0.0.1/mixun/api/' }")
const oldRequest = await import('data:text/javascript;base64,' + Buffer.from(oldRequestSource).toString('base64'))
await oldRequest.default({ url: 'legacy-route', method: 'POST', data: {} })
assert.equal(httpRequests.at(-1).header['X-App-Token'], 'local-transport-token')
console.log('PASS: both legacy HTTP adapters carry authenticated token rather than uid')

// 用户批准暂缓供应商接入：客户端入口/API不得发送请求、取平台票据或初始化SDK。
const runtimeSource = await readFile(new URL('../utils/runtime.js', import.meta.url), 'utf8')
const supplierRuntime = await import('data:text/javascript;base64,' + Buffer.from(runtimeSource).toString('base64'))
globalThis.__mixunSupplierRuntime = supplierRuntime
for (const name of ['sms', 'wechat', 'jiguang', 'tiktok']) assert.equal(supplierRuntime.supplierEnabled(name), false)
let loginSource = await readFile(new URL('../api/login.js', import.meta.url), 'utf8')
loginSource = loginSource.replace("import { apiResquest } from '../utils/requests.js'", 'const apiResquest = globalThis.__mixunPaymentRequest')
loginSource = loginSource.replace("import { supplierEnabled, supplierDisabledError } from '../utils/runtime.js'", 'const { supplierEnabled, supplierDisabledError } = globalThis.__mixunSupplierRuntime')
loginSource = loginSource.replace("import { aesEncrypt,aesDecrypt } from '@/utils/jsencrypt.js';", 'const aesEncrypt = () => { throw new Error("不应调用供应商加密") }; const aesDecrypt = aesEncrypt')
const supplierApi = await import('data:text/javascript;base64,' + Buffer.from(loginSource).toString('base64'))
const requestsBeforeSuppliers = paymentRequests.length
for (const name of ['login', 'wxApplogin', 'jvApplogin', 'tellogin', 'tklogin', 'initUser', 'sendSms']) {
  await assert.rejects(supplierApi[name]({}), error => error.code === 'SUPPLIER_DISABLED')
}
assert.equal(paymentRequests.length, requestsBeforeSuppliers)
let platformCalls = 0
uni.requireNativePlugin = () => { platformCalls++; throw new Error('不应初始化原生SDK') }
uni.login = () => { platformCalls++; throw new Error('不应获取供应商登录票据') }
uni.getProvider = () => { platformCalls++; throw new Error('不应探测供应商登录') }
async function supplierPage(relative) {
  const sfc = await readFile(new URL(relative, import.meta.url), 'utf8')
  const script = sfc.match(/<script>([\s\S]*?)<\/script>/)[1].replace(/^\s*import .*?from .*$/gm, '')
  const prelude = 'const accountLogin = {}; const { runtime, supplierEnabled, showSupplierDisabled } = globalThis.__mixunSupplierRuntime;\n'
  return (await import('data:text/javascript;base64,' + Buffer.from(prelude + script).toString('base64'))).default
}
const mainLogin = await supplierPage('../pagesOnw/login/login.vue')
mainLogin.created.call({})
for (const name of ['jvLogin', 'getJvLogin', 'wxLogin', 'getCode', 'sendCode', 'goLogin', 'setCustomUIWithConfig']) mainLogin.methods[name].call({})
const embeddedLogin = await supplierPage('../components/login.vue')
await embeddedLogin.methods.load.call({})
for (const name of ['getWxInfo', 'tiktokLogin', 'getPhoneNumber']) embeddedLogin.methods[name].call({})
assert.equal(platformCalls, 0)
console.log('PASS: disabled supplier APIs make zero requests; login hooks and actions make zero SDK/platform-login calls')

// 使用当前 uni 编译器解析真实 easycom 配置，不能只凭组件文件存在判断注册成功。
const { createRequire } = await import('node:module')
const { fileURLToPath } = await import('node:url')
const { readdir } = await import('node:fs/promises')
const { existsSync } = await import('node:fs')
const { join, normalize } = await import('node:path')
const projectRoot = fileURLToPath(new URL('../', import.meta.url))
process.env.UNI_INPUT_DIR = projectRoot
process.env.UNI_PLATFORM = 'h5'
const require = createRequire(import.meta.url)
require('@dcloudio/uni-cli-shared/dist/preprocess/context.js').initPreContext('h5', {}, '', false)
const { initEasycoms, matchEasycom } = require('@dcloudio/uni-cli-shared/dist/easycom.js')
initEasycoms(projectRoot, { dirs: [], platform: 'h5', isX: false })
const usedUViewTags = new Set()
async function collectUViewTags(directory) {
  for (const entry of await readdir(directory, { withFileTypes: true })) {
    const path = join(directory, entry.name)
    if (entry.isDirectory()) await collectUViewTags(path)
    else if (entry.name.endsWith('.vue')) {
      const template = (await readFile(path, 'utf8')).replace(/<!--[\s\S]*?-->/g, '')
      for (const match of template.matchAll(/<(u-[\w-]+)\b/g)) usedUViewTags.add(match[1])
    }
  }
}
for (const directory of ['pages', 'pagesOnw', 'components', 'uview-ui/components']) await collectUViewTags(join(projectRoot, directory))
for (const tag of usedUViewTags) {
  const resolved = matchEasycom(tag)
  assert.equal(normalize(resolved || ''), normalize(join(projectRoot, 'uview-ui/components', tag, tag + '.vue')), '真实编译器必须解析 ' + tag)
  assert.equal(existsSync(resolved), true)
}
const checkboxSfc = await readFile(new URL('../uview-ui/components/u-checkbox/u-checkbox.vue', import.meta.url), 'utf8')
const checkbox = (await import('data:text/javascript;base64,' + Buffer.from(checkboxSfc.match(/<script>([\s\S]*?)<\/script>/)[1]).toString('base64'))).default
let accepted = false
const checkboxEvents = []
const checkboxContext = {
  $legacyModelValue: false, isDisabled: false, parent: null, name: 'agree',
  $emit(name, value) {
    checkboxEvents.push([name, value])
    if (name === 'change') accepted = !accepted // 原登录页 change 处理
    if (name === 'update:modelValue') accepted = value // Vue3 v-model
  },
  $legacyEmit: bridge.methods.$legacyEmit,
  setValue: checkbox.methods.setValue,
  emitEvent: checkbox.methods.emitEvent
}
checkbox.methods.toggle.call(checkboxContext)
assert.equal(accepted, true)
assert.ok(checkboxEvents.some(([name, value]) => name === 'update:modelValue' && value === true))
checkboxContext.$legacyModelValue = true
checkbox.methods.toggle.call(checkboxContext)
assert.equal(accepted, false, '用户取消勾选仍须恢复未同意状态')
console.log(`PASS: compiler resolves all ${usedUViewTags.size} used uView tags; checkbox Vue3 bridge selects and deselects without bypassing agreement`)

const tabbarUpdates = []
uni.setTabBarItem = options => tabbarUpdates.push(options)
const navigationColors = []
uni.setNavigationBarColor = options => navigationColors.push(options)
uni.setTabBarStyle = () => {}
let toolsSource = await readFile(new URL('../common/tools.js', import.meta.url), 'utf8')
toolsSource = toolsSource.replace("import { runtime, localResource } from '@/utils/runtime.js'", "const runtime = {}; const localResource = value => value")
const tools = (await import('data:text/javascript;base64,' + Buffer.from(toolsSource).toString('base64'))).default
tools.httpOne = 'http://127.0.0.1/mixun/api/'
const priorHttpCount = httpRequests.length
const legacyHttpResponse = await tools.axios('POST', 'legacy-contract-probe', {})
assert.equal(legacyHttpResponse.code, 0, '旧包装仍返回response.data，不改业务响应结构')
assert.equal(httpRequests.at(-1).header['X-App-Token'], cache.get('token'))
assert.equal(httpRequests.length, priorHttpCount + 1)
const liveToken = cache.get('token')
cache.delete('token')
await assert.rejects(tools.axios('POST', 'legacy-contract-probe', {}), /请先登录/)
assert.equal(httpRequests.length, priorHttpCount + 1, '未登录不能回退到固定身份或发送请求')
cache.set('token', liveToken)
for (const theme of [0, 1]) tools.setThemeStyle(theme)
assert.deepEqual(navigationColors.map(options => options.frontColor), ['#000000', '#ffffff'], '导航栏前景只接受合法黑白值，浅色主题必须为黑色')
assert.equal(tabbarUpdates.length, 8)
for (const item of tabbarUpdates) for (const key of ['iconPath', 'selectedIconPath']) {
  assert.ok(item[key].startsWith('/static/'), 'H5动态tabbar图标不能按当前页面解析相对路径')
  assert.equal(existsSync(join(projectRoot, item[key].slice(1))), true)
}
const { preHtml, preJs } = require('@dcloudio/uni-cli-shared/dist/preprocess/index.js')
const mySfc = await readFile(new URL('../pages/tabber/My/My.vue', import.meta.url), 'utf8')
const myTemplate = preHtml(mySfc.match(/<template>([\s\S]*?)<\/template>/)[1]).replace(/<!--[\s\S]*?-->/g, '')
for (const entry of ['invitation', 'news', 'recharge(0)', 'setting']) assert.ok(myTemplate.includes(`@click="${entry}"`), 'H5保留已有入口: ' + entry)
const myScript = preJs(mySfc.match(/<script>([\s\S]*?)<\/script>/)[1])
assert.match(myScript, /member\(index\)\s*\{[\s\S]*?this\.recharge\(index\)/)
assert.match(myScript, /invitation\(\)\s*\{[\s\S]*?url:\s*'\/pagesOnw\/Mydeile\/invitation\/invitation'/)
console.log('PASS: H5 keeps original four My tools and member navigation; all sixteen theme tabbar icons resolve to existing root static resources')

// 弹层用真实旧组件方法和 Vue3 事件桥核对；不会请求后端或改变任何业务记录。
const nestedModelEvents = []
bridge.computed.$legacyModelValue.set.call({ $legacyEmit: value => nestedModelEvents.push(value) }, false)
assert.deepEqual(nestedModelEvents, [false], '内部嵌套v-model必须向外转发，不能写只读computed/props')
async function uviewOptions(name) {
  const sfc = await readFile(new URL(`../uview-ui/components/${name}/${name}.vue`, import.meta.url), 'utf8')
  const script = preJs(sfc.match(/<script>([\s\S]*?)<\/script>/)[1])
  return (await import('data:text/javascript;base64,' + Buffer.from(script).toString('base64'))).default
}
const popup = await uviewOptions('u-popup')
const popupEvents = []
const popupContext = { popup: true, duration: 10, visibleSync: false, showDrawer: false, timer: null, $emit: (...args) => popupEvents.push(args), $legacyEmit: bridge.methods.$legacyEmit, ...popup.methods }
popupContext.open()
popupContext.close()
await new Promise(resolve => setTimeout(resolve, 75))
assert.equal(popupContext.visibleSync, false)
assert.equal(popupContext.showDrawer, false)
assert.equal(popupEvents.some(([event]) => event === 'open'), false, '快速关闭不得被旧open动画回调重新打开')
popupEvents.length = 0
popupContext.open()
await new Promise(resolve => setTimeout(resolve, 65))
assert.equal(popupContext.visibleSync, true)
assert.equal(popupContext.showDrawer, true)
assert.equal(popupEvents.filter(([event]) => event === 'open').length, 1)
popupContext.close()
await new Promise(resolve => setTimeout(resolve, 20))
assert.equal(popupEvents.filter(([event]) => event === 'close').length, 1)
popup.beforeUnmount.call(popupContext)
const modal = await uviewOptions('u-modal')
const modalEvents = []
const modalContext = { asyncClose: true, loading: false, $emit: (...args) => modalEvents.push(args), $legacyEmit: bridge.methods.$legacyEmit }
modal.methods.confirm.call(modalContext)
modal.methods.confirm.call(modalContext)
assert.equal(modalContext.loading, true)
assert.equal(modalEvents.filter(([event]) => event === 'confirm').length, 1, '异步提交等待时不重复确认')
assert.equal(modalEvents.some(([event]) => event === 'update:modelValue'), false, '异步确认不得在服务结果前假关闭')
modal.methods.cancel.call(modalContext)
assert.ok(modalEvents.some(([event, value]) => event === 'update:modelValue' && value === false))
modal.watch.$legacyModelValue.call(modalContext, true)
assert.equal(modalContext.loading, false, '再次打开重置旧loading')
const sheet = await uviewOptions('u-action-sheet')
const sheetEvents = []
const sheetContext = { list: [{ disabled: true }, { text: '原操作' }], $emit: (...args) => sheetEvents.push(args), $legacyEmit: bridge.methods.$legacyEmit, ...sheet.methods }
sheet.methods.itemClick.call(sheetContext, 0)
assert.equal(sheetEvents.length, 0, '禁用操作不能执行或关闭')
sheet.methods.itemClick.call(sheetContext, 1)
assert.ok(sheetEvents.some(([event, index]) => event === 'click' && index === 1))
assert.ok(sheetEvents.some(([event, value]) => event === 'update:modelValue' && value === false))
const expandedMyTemplate = preHtml(mySfc.match(/<template>([\s\S]*?)<\/template>/)[1]).replace(/<!--[\s\S]*?-->/g, '')
for (const entry of ['question', 'Republish', 'chexiao(list)']) assert.ok(expandedMyTemplate.includes(`@click="${entry}"`))
assert.ok(expandedMyTemplate.includes('<loginPop'), '未登录H5必须有真实密码登录内容，不是空popup')
console.log('PASS: nested model forwarding; popup open/close/reopen; modal confirm/cancel/async guard; action-sheet disabled/selection; restored My entries and populated H5 login popup')
const supplierRequestCount = paymentRequests.length
await assert.rejects(recharge.sendSms({}), /短信服务暂未启用/)
let questionSource = await readFile(new URL('../api/question.js', import.meta.url), 'utf8')
questionSource = questionSource.replace("import { apiResquest } from '../utils/requests.js'", 'const apiResquest = globalThis.__mixunPaymentRequest')
questionSource = questionSource.replace("import { supplierEnabled } from '../utils/runtime.js'", 'const { supplierEnabled } = globalThis.__mixunSupplierRuntime')
const questionApi = await import('data:text/javascript;base64,' + Buffer.from(questionSource).toString('base64'))
await assert.rejects(questionApi.addQuestion({ status: 1 }), /内容审核暂未启用/)
assert.equal(paymentRequests.length, supplierRequestCount)
await questionApi.addQuestion({ status: 0, qaQuestionSaveParams: [] })
assert.equal(paymentRequests.at(-1).url, 'qa/save')
assert.equal(paymentRequests.at(-1).data.status, 0)
console.log('PASS: publishing SMS and content moderation make zero requests while disabled; local question draft retains original status=0 contract')
let tabsSource = await readFile(new URL('../uview-ui/components/u-tabs-swiper/u-tabs-swiper.vue', import.meta.url), 'utf8')
tabsSource = preJs(tabsSource.match(/<script>([\s\S]*?)<\/script>/)[1]).replace("import colorGradient from '../../libs/function/colorGradient';", 'const colorGradient = {}')
uni.getSystemInfoSync = () => ({ windowWidth: 375 })
const tabsOptions = (await import('data:text/javascript;base64,' + Buffer.from(tabsSource).toString('base64'))).default
const tabEvents = []
tabsOptions.methods.emit.call({ $emit: (...args) => tabEvents.push(args) }, 2)
assert.deepEqual(tabEvents, [['change', 2]])
const tabTransitions = []
tabsOptions.watch.current.call({ change: index => tabTransitions.push(['change', index]), setFinishCurrent: index => tabTransitions.push(['finish', index]) }, 1, 0)
assert.deepEqual(tabTransitions, [['change', 1], ['finish', 1]])
console.log('PASS: original tabs-swiper emits selected index and synchronizes externally changed current index')

const homeSfc = await readFile(new URL('../pages/tabber/index/index.vue', import.meta.url), 'utf8')
const homeTemplate = preHtml(require('@vue/compiler-sfc').parse(homeSfc).descriptor.template.content).replace(/<!--[\s\S]*?-->/g, '')
assert.ok(homeTemplate.includes('v-model="showCostConfirm"'), 'H5推荐点击必须存在原费用确认层')
assert.ok(homeTemplate.includes(':show="showResult"'), 'H5推荐结果层不能被平台条件排除')
assert.ok(homeTemplate.includes('@cancel="cancelConfirm"'))
console.log('PASS: H5 recommendation retains original cost confirmation, cancellation and result layers')
const questionPageSfc = await readFile(new URL('../pagesOnw/question/index.vue', import.meta.url), 'utf8')
const questionPageScript = require('@vue/compiler-sfc').parse(questionPageSfc).descriptor.script.content.replace(/^\s*import .*?from .*$/gm, '')
let questionRead = async () => { throw new Error('预检请求被拒绝') }
globalThis.__mixunQuestionRead = () => questionRead()
const questionPrelude = 'const choice = {}, judge = {}; const mapGetters = () => ({}); const supplierEnabled = () => false; const getMyQuestionList = globalThis.__mixunQuestionRead; const addQuestion = () => { throw new Error("不应写入") };\n'
const questionPage = (await import('data:text/javascript;base64,' + Buffer.from(questionPrelude + questionPageScript).toString('base64'))).default
const existingQuestions = [{ id: 'kept-record' }]
const questionContext = { loading: false, loadError: '', questionList: existingQuestions, $u: { toast() {} } }
await questionPage.methods.getList.call(questionContext)
assert.equal(questionContext.loading, false)
assert.equal(questionContext.loadError, '预检请求被拒绝')
assert.equal(questionContext.questionList, existingQuestions, '失败不能伪装空题库或清除原题目')
questionPage.methods.submitForm.call(questionContext, 0) // 前置拒绝，不触发任何保存方法。
questionPage.methods.clearForm.call(questionContext) // 自动清空也是写入，必须同样拒绝。
questionRead = async () => ({ data: {} })
await questionPage.methods.getList.call(questionContext)
assert.equal(questionContext.loading, false)
assert.equal(questionContext.loadError, '')
assert.deepEqual(questionContext.questionList, [], '只有成功的空DTO才是空题库')
questionRead = async () => ({ data: { id: 'paper-1', passRate: 80, status: 0, qaQuestionListReplies: [{ id: 'q1', title: '本地回归题' }] } })
await questionPage.methods.getList.call(questionContext)
assert.equal(questionContext.paperId, 'paper-1')
assert.equal(questionContext.questionList[0].showIndex, 1)
assert.equal(questionContext.questionList[0].id, 'q1')
questionRead = async () => ({ data: null })
await questionPage.methods.getList.call(questionContext)
assert.equal(questionContext.loadError, '题库响应格式不正确')
assert.equal(questionContext.loading, false)
assert.equal(questionContext.questionList[0].id, 'q1')
console.log('PASS: question load failure leaves loading, exposes error, blocks save and preserves records; retry distinguishes empty DTO, populated DTO and invalid response')
