// 执行活跃前端源码的局部函数；只用内存API替身，不启动浏览器或连接业务服务。
const fs = require('node:fs')
const path = require('node:path')
const vm = require('node:vm')
const assert = require('node:assert/strict')
const crypto = require('node:crypto')
const root = path.resolve(__dirname, '../../../../')
const vue = require(path.join(root, 'frontend/admin-web/node_modules/vue'))
const babel = require(path.join(root, 'frontend/admin-web/node_modules/@babel/parser'))
const sfc = require(path.join(root, 'frontend/admin-web/node_modules/@vue/compiler-sfc'))
const pageFile = 'frontend/admin-web/src/views/knowflow/pages/ErpAiAssistant.vue'
const sessionFile = 'frontend/admin-web/src/components/knowflow/composables/useSession.js'
const page = fs.readFileSync(path.join(root, pageFile), 'utf8')
const script = sfc.parse(page).descriptor.scriptSetup.content
const ast = babel.parse(script, {sourceType: 'module'})
function actualFunction(name) {
  for (const statement of ast.program.body) {
    if (statement.type !== 'VariableDeclaration') continue
    const declaration = statement.declarations.find(d => d.id.name === name)
    if (declaration) return script.slice(declaration.init.start, declaration.init.end)
  }
  throw new Error('未找到实际函数: ' + name)
}

async function run() {
  const results = []
  const assistant = vue.ref('item')
  const source = fs.readFileSync(path.join(root, sessionFile), 'utf8')
    .replace(/import[\s\S]*?from\s+['"][^'"]+['"]\s*/g, '')
    .replace('export function useSession', 'function useSession')
  const sessionsContext = {
    ref: vue.ref, computed: vue.computed, unref: vue.unref,
    getAiSessions: async type => type === 'item' ? [{id: 101}] : [{id: 202}],
    createAiSession: async () => ({}), renameAiSession: async () => ({}), deleteAiSession: async () => {}
  }
  vm.runInNewContext(source + '\nglobalThis.factory = useSession', sessionsContext)
  const state = sessionsContext.factory(assistant)
  await state.loadSessions()
  assistant.value = 'quote'
  await state.loadSessions()
  assert.equal(state.sessions.value[0].id, 202)
  assert.equal(state.activeSessionId.value, 101)
  assert.equal(state.activeSession.value, null)
  results.push({name: '切换助手仍保留旧会话ID', observed: {listId: 202, activeId: 101, activeSession: null}})

  let reset = 0, selected = 0
  const selectContext = {
    activeSessionId: vue.ref(null), activeKey: vue.ref('quote'),
    sessionState: {selectSession() {}}, quoteSessions: vue.ref([{id: 'quote-7', quoteId: 7}]),
    handleQuoteSelect: async () => { selected++ }, resetQuoteWorkspace: () => { reset++ }
  }
  assert.ok(page.includes(':sessions="sessionState.sessions.value"'))
  vm.runInNewContext('globalThis.invoke = ' + actualFunction('selectSession'), selectContext)
  await selectContext.invoke(7)
  assert.equal(selected, 0)
  assert.equal(reset, 1)
  results.push({name: '数值ERP会话不能命中报价字符串会话', observed: {selectedQuote: selected, resetWorkspace: reset}})

  let reply
  const pending = new Promise(resolve => { reply = resolve })
  const chatContext = {
    draft: vue.ref('商品问题A'), userMessages: vue.ref([]), isChatLoading: vue.ref(false),
    activeKey: vue.ref('item'), activeTaskId: vue.ref(11),
    quoteOverview: vue.ref(null), itemOverview: vue.ref(null), erpAiChat: () => pending
  }
  vm.runInNewContext('globalThis.buildChatHistory = ' + actualFunction('buildChatHistory'), chatContext)
  vm.runInNewContext('globalThis.invoke = ' + actualFunction('sendMessage'), chatContext)
  const sending = chatContext.invoke()
  // 实际watch(activeKey)在切助手时清空userMessages；旧请求尚未返回。
  chatContext.activeKey.value = 'quote'
  chatContext.userMessages.value = []
  reply({replyText: '商品A旧回复', actions: [], overview: {taskOverview: {id: 11}}})
  await sending
  assert.equal(chatContext.userMessages.value[0].text, '商品A旧回复')
  assert.equal(chatContext.itemOverview.value.id, 11)
  results.push({name: '旧助手迟到回复写入新助手视图', observed: {activeModule: 'quote', reply: '商品A旧回复', oldTaskId: 11}})

  const report = {
    date: '2026-12-06', method: '从活跃Vue/JS提取实际函数执行；Vue ref/computed使用已安装真实库，API为内存替身',
    limitation: '验证前端确定性分支与迟到响应；不证明页面实际截图、数据库、权限或真实模型链路',
    sources: [pageFile, sessionFile].map(file => ({file, sha256: crypto.createHash('sha256').update(fs.readFileSync(path.join(root, file))).digest('hex')})),
    counterexamples: results, errors: []
  }
  fs.writeFileSync(path.join(__dirname, '业务逻辑离线复现.json'), JSON.stringify(report, null, 2))
  console.log(JSON.stringify({counterexamples: results.length, errors: []}))
}
run().catch(error => { console.error(error); process.exitCode = 1 })
