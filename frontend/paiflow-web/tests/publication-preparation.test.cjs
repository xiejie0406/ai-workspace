const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const ts = require('typescript');

const source = fs.readFileSync(path.join(__dirname, '../src/utils/publication-preparation.ts'), 'utf8');
const compiled = ts.transpileModule(source, {
  compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 },
}).outputText;
const exportsObject = {};
vm.runInNewContext(compiled, { exports: exportsObject }, { filename: 'publication-preparation.js' });
const { PublicationPreparationTransport } = exportsObject;
const id = '12345678-1234-1234-1234-123456789abc';
function response() {
  return { success: true, data: { publishType: 'API', success: true, preparationId: id,
    preparations: [{ id, applicationId: 'application-one', workflowVersionId: 5, applicationRevision: 2 }] } };
}
function transport() { const result = new PublicationPreparationTransport(); result.setScope('user-one/space-one'); return result; }

test('只回传页面实际读过的唯一应用固定版本准备', () => {
  const value = transport(); const ticket = value.begin(1, 'API'); value.commit(ticket, response());
  assert.equal(value.preparePublish(1, 'API'), id);
  assert.equal(value.preparePublish(1, 'API', id), id);
  assert.throws(() => value.preparePublish(2, 'API'));
  assert.throws(() => value.preparePublish(1, 'MARKET'));
  assert.throws(() => value.preparePublish(1, 'API', 'other'));
});
test('多候选或没有候选不能静默挑最新固定版本', () => {
  const value = transport(); const reply = response(); reply.success = false; reply.data.success = false;
  reply.data.preparationId = null; reply.data.preparations.push({ ...reply.data.preparations[0], id: 'second' });
  value.commit(value.begin(1, 'API'), reply); assert.throws(() => value.preparePublish(1, 'API'));
});
test('旧发布准备响应不能覆盖后发请求', () => {
  const value = transport(); const old = value.begin(1, 'API'); const latest = value.begin(1, 'API');
  value.commit(latest, response()); assert.throws(() => value.commit(old, response()));
  assert.equal(value.preparePublish(1, 'API'), id);
});
test('切换用户空间或退出后清除所有准备并拒绝旧回执', () => {
  const value = transport(); const ticket = value.begin(1, 'API'); value.commit(ticket, response());
  value.setScope('user-one/space-two'); assert.throws(() => value.preparePublish(1, 'API')); assert.throws(() => value.commit(ticket, response()));
  value.setScope(null); assert.throws(() => value.begin(1, 'API'));
});
test('候选回执的id版本和渠道都必须匹配本次读取', () => {
  for (const mutate of [r => { r.data.publishType = 'MARKET'; }, r => { r.data.preparations[0].workflowVersionId = 1.5; }, r => { r.data.preparations[0].applicationRevision = -1; }, r => { r.data.preparationId = 'different'; }]) {
    const value = transport(); const reply = response(); mutate(reply);
    assert.throws(() => value.commit(value.begin(1, 'API'), reply)); assert.throws(() => value.preparePublish(1, 'API'));
  }
});
test('发布成功或重新读取时旧准备不再被隐式复用', () => {
  const value = transport(); value.commit(value.begin(1, 'API'), response()); value.completed(1, 'API'); assert.throws(() => value.preparePublish(1, 'API'));
  value.commit(value.begin(1, 'API'), response()); value.begin(1, 'API'); assert.throws(() => value.preparePublish(1, 'API'));
});
test('候选缓存有界，淘汰后旧请求不能重新建立准备', () => {
  const value = transport(); const oldest = value.begin(1, 'API');
  for (let bot = 2; bot <= 129; bot++) value.begin(bot, 'API');
  assert.throws(() => value.commit(oldest, response()));
});
