const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const ts = require('typescript');
const source = fs.readFileSync(path.join(__dirname, '../src/utils/conversation-application.ts'), 'utf8');
const compiled = ts.transpileModule(source, { compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 } }).outputText;
const loaded = {};
let token = 'actor-seven-token';
const space = { spaceType: 'personal', spaceId: '42' };
const chat = { currentChatId: 11 };
vm.runInNewContext(compiled, { exports: loaded, FormData, localStorage: { getItem: () => token }, require: name => {
  if (name === '@/store/space-store') return { default: { getState: () => space } };
  if (name === '@/store/chat-store') return { default: { getState: () => chat } };
  if (name === 'uuid') return { v4: () => 'test-request-key' };
  throw new Error(name);
} }, { filename: 'conversation-application.js' });
const { ConversationApplicationTransport } = loaded;
function transport() { const value = new ConversationApplicationTransport(); value.setScope('actor-seven/space-42'); return value; }
function packet() { return { botId: 3, chatId: 11, applicationBindingStatus: 'bound', applicationId: 'app-one', applicationRevision: 2, workflowVersionId: 55,
  applicationCandidates: [{ applicationId: 'app-one', applicationRevision: 2, workflowVersionId: 55 }] }; }
function bind(value) { value.commit(value.begin(3), packet()); }
function form(text = 'question') { const value = new FormData(); value.set('text', text); value.set('chatId', '11'); return value; }

test('正式聊天只携页面先读的准确固定应用版本', () => {
  const value = transport(); bind(value); const body = form(); value.prepare(11, body, 'chat', () => 'request-one');
  assert.equal(body.get('applicationId'), 'app-one'); assert.equal(body.get('applicationRevision'), '2'); assert.equal(body.get('requestKey'), 'request-one');
  assert.throws(() => value.prepare(12, form(), 'chat', () => 'wrong-chat'));
});
test('同次未知请求或字段顺序变化重试复用原消息键，输入变化才新建', () => {
  const value = transport(); bind(value); let calls = 0; const uuid = () => `request-${++calls}`; const first = form();
  value.prepare(11, first, 'chat', uuid); value.prepare(11, first, 'chat', uuid);
  const reordered = new FormData(); reordered.set('chatId', '11'); reordered.set('text', 'question'); value.prepare(11, reordered, 'chat', uuid);
  assert.equal(first.get('requestKey'), 'request-1'); assert.equal(reordered.get('requestKey'), 'request-1'); assert.equal(calls, 1);
  const changed = form('changed'); value.prepare(11, changed, 'chat', uuid); assert.equal(changed.get('requestKey'), 'request-2');
});
test('实际结束后同样文字的下一次明确发送使用新键，重新回答独立绑定', () => {
  const value = transport(); bind(value); const first = form(); value.prepare(11, first, 'chat', () => 'first'); value.completed(11, 'chat');
  const next = form(); value.prepare(11, next, 'chat', () => 'next'); assert.equal(next.get('requestKey'), 'next');
  const again = form(); value.prepare(11, again, 're-answer', () => 'again'); assert.equal(again.get('requestKey'), 'again');
});
test('切换用户或空间后拒绝旧读取和旧会话绑定', () => {
  const value = transport(); const old = value.begin(3); value.commit(old, packet()); value.setScope('actor-seven/space-other');
  assert.throws(() => value.prepare(11, form(), 'chat', () => 'bad')); assert.throws(() => value.commit(old, packet()));
});
test('迟到响应和多应用候选不能静默选最新版本', () => {
  const value = transport(); const old = value.begin(3); const latest = value.begin(3); value.commit(latest, packet()); assert.throws(() => value.commit(old, packet()));
  const ambiguous = packet(); ambiguous.applicationBindingStatus = 'selection_required'; ambiguous.applicationCandidates.push({ ...ambiguous.applicationCandidates[0], applicationId: 'other' });
  value.commit(value.begin(3), ambiguous); assert.throws(() => value.prepare(11, form(), 'chat', () => 'bad'));
});
test('服务端候选标识或revision与回执不一致不能生成消息', () => {
  for (const mutate of [p => { p.applicationCandidates[0].applicationRevision = 3; }, p => { p.botId = 4; }, p => { p.workflowVersionId = 5.5; }]) {
    const value = transport(); const reply = packet(); mutate(reply); assert.throws(() => value.commit(value.begin(3), reply));
  }
});
test('根会话的已读版本可精确继承到服务器返回的新分支', () => {
  const value = transport(); bind(value); value.inherit(11, 12); const body = form(); body.set('chatId', '12'); value.prepare(12, body, 'chat', () => 'branch-request');
  assert.equal(body.get('applicationId'), 'app-one'); assert.equal(body.get('applicationRevision'), '2');
});
test('跨智能体切换后迟到的旧页面读取不能覆盖当前会话', () => {
  const value = transport(); const old = value.begin(3); const latest = value.begin(4); const reply = packet(); reply.botId = 4; reply.chatId = 12;
  value.commit(latest, reply); assert.throws(() => value.commit(old, packet()));
});
test('已准备消息流每次核对当前会话及登录空间，旧流不能写新会话', () => {
  loaded.acceptConversationRead(loaded.beginConversationRead(3), packet()); const body = form(); loaded.prepareConversationForm(11, body, 'chat');
  assert.equal(loaded.conversationFormHeaders(body)['space-id'], '42'); chat.currentChatId = 12; assert.throws(() => loaded.conversationFormHeaders(body));
  chat.currentChatId = 11; token = 'another-actor'; assert.throws(() => loaded.conversationFormHeaders(body));
});
