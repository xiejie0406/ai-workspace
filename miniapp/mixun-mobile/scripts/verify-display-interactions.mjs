// 离线回归：真实Vue事件透传、聊天缓存、权威未读数；不请求后端/数据库/浏览器。
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import { createRequire } from 'node:module'
const require = createRequire(import.meta.url)
const { parse } = require('@vue/compiler-sfc')
const { parse: parseTemplate } = require('@vue/compiler-dom')
const { createRenderer, h, nextTick, withModifiers } = require('vue')
const { createStore, mapGetters } = require('vuex')
require('@dcloudio/uni-cli-shared/dist/preprocess/context.js').initPreContext('h5', {}, '', false)
const { preJs } = require('@dcloudio/uni-cli-shared/dist/preprocess/index.js')
const read = path => readFile(new URL('../' + path, import.meta.url), 'utf8')
const fromSource = async source => import('data:text/javascript;base64,' + Buffer.from(source).toString('base64'))
async function options(path, prelude = '') {
  const script = parse(await read(path)).descriptor.script.content.replace(/^\s*import .*?from .*$/gm, '')
  return (await fromSource(prelude + preJs(script))).default
}
const renderer = createRenderer({
  createElement: type => ({ type, props: {}, children: [] }),
  createText: text => ({ text }), createComment: text => ({ text }),
  setText(node, text) { node.text = text }, setElementText(node, text) { node.text = text },
  insert(node, parent) { parent.children.push(node); node.parent = parent },
  remove() {}, parentNode: node => node.parent, nextSibling: () => null,
  patchProp(node, key, previous, value) { node.props[key] = value }
})
function singleClick(component, listener, props = {}) {
  const root = { children: [] }
  const tested = { ...component, render() { return h('button', { onClick: this.click }) } }
  const app = renderer.createApp({ render: () => h(tested, { ...props, onClick: listener }) })
  app.config.globalProperties.$u = { throttle: callback => callback() }
  app.mount(root)
  const event = { stopped: false, stopPropagation() { this.stopped = true } }
  const handlers = root.children[0].props.onClick
  for (const handler of Array.isArray(handlers) ? handlers : [handlers]) handler(event)
  app.unmount()
  return event
}
globalThis.uni = { getStorageSync: key => key === 'uid' ? 77 : '', showToast() {} }
const button = await options('uview-ui/components/u-button/u-button.vue')
const cell = await options('uview-ui/components/u-cell-item/u-cell-item.vue')
const icon = await options('uview-ui/components/u-icon/u-icon.vue')
const choice = await options('components/question/choice.vue', 'const upload = {}; const mapGetters = () => ({});\n')
const question = { ...choice.data(), quesIndex: 0, $emit() {} }
singleClick(button, () => choice.methods.addQuestion.call(question))
assert.equal(question.quesItem.length, 1, '一次真实Vue根事件只增加一个问题')
assert.equal(question.quesItem[0].showIndex, 1)
let orders = 0
singleClick(button, () => orders++)
assert.equal(orders, 1)
singleClick(button, () => orders++, { loading: true })
singleClick(button, () => orders++, { disabled: true })
assert.equal(orders, 1, 'loading/disabled不得通过透传事件绕过')
singleClick(cell, () => choice.methods.addItem.call(question, 0))
assert.equal(question.quesItem[0].qaAnswerSaveParams.length, 2, '添加选项也只执行一次')
let iconClicks = 0
const event = singleClick(icon, withModifiers(() => iconClicks++, ['stop']))
assert.equal(iconClicks, 1)
assert.equal(event.stopped, true)
const explicitIndexes = []
singleClick(icon, index => explicitIndexes.push(index), { index: 7 })
assert.deepEqual(explicitIndexes, [7], '保留显式index合同')
let oldCalls = 0
singleClick({ ...button, emits: undefined }, () => oldCalls++)
assert.equal(oldCalls, 2, '回归必须能复现旧版emit加事件透传双调用')
for (const path of ['components/question/choice.vue', 'components/question/judge.vue', 'components/chats/chatmsg.vue', 'pages/tabber/chat/privateChat.vue']) {
  const template = parse(await read(path)).descriptor.template.content
  const visit = node => {
    const events = (node.props || []).filter(prop => prop.type === 7 && prop.name === 'on')
    const click = events.find(prop => prop.arg?.content === 'click')
    const tap = events.find(prop => prop.arg?.content === 'tap')
    assert.ok(!(click && tap && click.exp?.content === tap.exp?.content), path + '存在同动作双别名')
    for (const child of node.children || []) visit(child)
  }
  visit(parseTemplate(template))
}
console.log('PASS: real Vue fallthrough reproduces old double call; add/order/option/icon actions now fire once; disabled/loading and explicit index preserved')

const platformMedia = await fromSource(preJs(await read('utils/platform-media.js')))
globalThis.__displayMedia = platformMedia
const pictures = await fromSource((await read('utils/pictemp.js')).replace("import { cachedPicture, cachePicture, removePicture } from './platform-media.js'", 'const { cachedPicture, cachePicture, removePicture } = globalThis.__displayMedia'))
const url = 'http://127.0.0.1:9096/static/mixun-uat/post-cover.svg'
const oldBase64 = '/9j/2w=='
assert.equal(pictures.normalizeChatImage(url), url)
assert.equal(pictures.normalizeChatImage('/static/mixun-uat/circle-cover.svg'), '/static/mixun-uat/circle-cover.svg')
assert.equal(pictures.normalizeChatImage(oldBase64), 'data:image/png;base64,' + oldBase64)
assert.equal(pictures.normalizeChatImage('data:image/jpeg;base64,' + oldBase64), 'data:image/jpeg;base64,' + oldBase64)
assert.equal(pictures.normalizeChatImage('data:image/png;base64,' + url), url)
platformMedia.cachePicture('data:image/png;base64,' + url, 88, 'image-url')
assert.equal(pictures.chatImageSource(url, 88, 'image-url'), url, '服务端URL优先于旧污染缓存')
globalThis.__displayPictures = pictures
globalThis.__displayCache = { local: { get() {}, set() {} } }
let readCount = async () => ({ data: 0 })
globalThis.__displayUnread = () => readCount()
let chatSource = await read('store/modules/chatMsg.js')
chatSource = chatSource.replace("import cache from '@/utils/cache'", 'const cache = globalThis.__displayCache')
chatSource = chatSource.replace("import { catchBase64Img,delChatPicTemp,normalizeChatImage } from '@/utils/pictemp.js';", 'const { catchBase64Img, delChatPicTemp, normalizeChatImage } = globalThis.__displayPictures')
chatSource = chatSource.replace("import { unreadMsgNums } from '@/api/chat.js'", 'const unreadMsgNums = globalThis.__displayUnread')
const chat = (await fromSource(chatSource)).default
const cacheState = { cachedChatMsgs: {}, cachedChatKey: 'fixture' }
const message = { id: '1', msgId: 'image-url', chatType: 1, msgType: 2, msgContent: url, userinfo: { uid: 88 }, toUid: 77 }
chat.mutations.UPDATE_CACHE_MSGS(cacheState, message)
assert.equal(cacheState.cachedChatMsgs[88][0].msgContent, url)
assert.equal(pictures.chatImageSource(message.msgContent, 88, message.msgId), url)
console.log('PASS: historical URL survives actual store mutation; stale polluted cache is bypassed; bare JPEG-like base64 and existing data URI contracts preserved')

const badges = []
uni.setTabBarBadge = args => badges.push(['show', args.text])
uni.removeTabBarBadge = () => badges.push(['remove'])
globalThis.__displayMapGetters = mapGetters
const appOptions = await options('App.vue', 'const mapGetters = globalThis.__displayMapGetters; const Mac = {}; const getconfig = () => {};\n')
const store = createStore({
  modules: { chatMsg: { ...chat, state: () => ({ ...chat.state, unreadMsgNums: 6, totalPrivateMsgs: {} }) } },
  getters: { unreadMsgNums: state => state.chatMsg.unreadMsgNums, totalPrivateMsgs: state => state.chatMsg.totalPrivateMsgs, latitude: () => 0, longitude: () => 0, isDark: () => 0 }
})
const app = renderer.createApp({ ...appOptions, render: () => null })
app.use(store); app.mount({ children: [] })
await store.dispatch('chatMsg/refreshUnreadMsgnums'); await nextTick()
assert.equal(store.getters.unreadMsgNums, 0)
assert.deepEqual(badges.at(-1), ['remove'], '真实0必须清除徽标')
readCount = async () => ({ data: '3' })
await store.dispatch('chatMsg/refreshUnreadMsgnums'); await nextTick()
assert.deepEqual(badges.at(-1), ['show', '3'], '保留服务端其余群聊/私聊正数')
readCount = async () => ({ data: null })
await assert.rejects(store.dispatch('chatMsg/refreshUnreadMsgnums'), /未读总数响应不正确/)
assert.equal(store.getters.unreadMsgNums, 3)
const pending = []
readCount = () => new Promise(resolve => pending.push(resolve))
const old = store.dispatch('chatMsg/refreshUnreadMsgnums'), current = store.dispatch('chatMsg/refreshUnreadMsgnums')
pending[1]({ data: 0 }); await current
pending[0]({ data: 6 }); await old; await nextTick()
assert.equal(store.getters.unreadMsgNums, 0, '晚到旧6不能覆盖新0')
let sessionToken = 'fixture-a'
const originalStorage = uni.getStorageSync
uni.getStorageSync = key => key === 'token' ? sessionToken : originalStorage(key)
let finishPreviousSession
readCount = () => new Promise(resolve => { finishPreviousSession = resolve })
const previousSession = store.dispatch('chatMsg/refreshUnreadMsgnums')
sessionToken = 'fixture-b'
finishPreviousSession({ data: 6 }); await previousSession
assert.equal(store.getters.unreadMsgNums, 0, '旧会话晚到响应不能覆盖新会话计数')
uni.getStorageSync = originalStorage
app.unmount()
console.log('PASS: authoritative count accepts zero and remaining positives, rejects invalid data, drops stale replies; actual App Vue watcher clears/sets badge')

const record = parse(await read('components/recharge/record.vue')).descriptor.template.content
assert.ok(record.includes('{{item.consumeAmount}}') && !record.includes('{{item.consumeAmount}}积分'))
const renderRecord = new Function('Vue', require('@vue/compiler-dom').compile(record, { mode: 'function', prefixIdentifiers: true, isCustomElement: () => true }).code)(require('vue'))
const textContent = node => (node.text || '') + (node.children || []).map(textContent).join('')
for (const value of ['100密币', '100密币、2赠送密币、3收益积分、1.20密宝', '0']) {
  const root = { children: [] }
  const app = renderer.createApp({ data: () => ({ isDark: 0, recordList: [{ consumeName: '验收消费', consumeAmount: value, consumeDate: '2026-12-06' }], listStatus: 'nomore' }), methods: { onreachBottom() {} }, render: renderRecord })
  app.mount(root)
  assert.ok(textContent(root).includes('验收消费 ' + value), '原模板应原样显示服务端分币种金额')
  assert.ok(!textContent(root).includes(value + '积分'), '不能硬拼客户端单位')
  app.unmount()
}
const my = parse(await read('pages/tabber/My/My.vue')).descriptor.template.content
assert.ok(my.includes('@click="recharge(0)"'))
console.log('PASS: ledger renders server-provided amount/unit without local conversion or appended unit; recharge route uses explicit numeric index')
