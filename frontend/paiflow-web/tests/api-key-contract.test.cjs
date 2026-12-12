// 原服务函数的请求合同与一次性密钥披露边界；直接执行目标TypeScript源码。
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const test = require('node:test');
const assert = require('node:assert/strict');
const ts = require('typescript');

function load() {
  const calls = [];
  let token = 'session';
  let space = { spaceType: 'personal', enterpriseId: '', spaceId: '3' };
  let responder = () => Promise.resolve('created-secret');
  const http = {
    post: (...args) => { calls.push(args); return responder(); },
    get: () => { throw new Error('不得在写入时另取最新版本'); },
  };
  const module = { exports: {} };
  const source = fs.readFileSync(path.join(__dirname, '../src/services/api-key.ts'), 'utf8');
  const javascript = ts.transpileModule(source, { compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 } }).outputText;
  vm.runInNewContext(javascript, {
    module, exports: module.exports,
    localStorage: { getItem: () => token },
    require: name => name === '@/utils/http' ? { default: http } : name === '@/store/space-store' ? { default: { getState: () => space } } : (() => { throw new Error(`未知依赖 ${name}`); })(),
  });
  return { api: module.exports, calls, setToken: value => { token = value; }, setSpace: value => { space = value; }, respond: value => { responder = value; } };
}

test('更新只发送先前读取的准确版本和可修改字段', async () => {
  const { api, calls } = load();
  await api.updateKey({ id: 'key-id', revision: 7, name: 'name', desc: 'description', apiSecret: 'must-not-forward', state: 'REVOKED' });
  assert.equal(calls[0][0], '/xingchen-api/update');
  assert.deepEqual(JSON.parse(JSON.stringify(calls[0][1])), { keyId: 'key-id', revision: 7, name: 'name', desc: 'description' });
});

test('缺少版本时拒绝更新和撤销，不临时读取最新版本', async () => {
  const { api, calls } = load();
  await assert.rejects(api.updateKey({ id: 'key-id', name: 'name' }), /版本/);
  await assert.rejects(api.deleteKey({ id: 'key-id' }), /版本/);
  assert.equal(calls.length, 0);
});

test('撤销携带原密钥ID和原版本', async () => {
  const { api, calls } = load();
  await api.deleteKey({ id: 'key-id', revision: 4 });
  assert.equal(calls[0][0], '/xingchen-api/delete');
  assert.deepEqual(JSON.parse(JSON.stringify(calls[0][2])), { params: { keyId: 'key-id', revision: 4 } });
});

test('会话切换后的迟到响应不披露旧会话一次性密钥', async () => {
  const state = load(); let resolve;
  state.respond(() => new Promise(done => { resolve = done; }));
  const pending = state.api.createKey({ name: 'name', desc: 'description' });
  state.setToken('other-session'); resolve('must-not-disclose');
  await assert.rejects(pending, /会话或空间已变化/);
});

test('空间切换后的迟到响应不披露其他空间一次性密钥', async () => {
  const state = load(); let resolve;
  state.respond(() => new Promise(done => { resolve = done; }));
  const pending = state.api.createKey({ name: 'name', desc: 'description' });
  state.setSpace({ spaceType: 'team', enterpriseId: '9', spaceId: '8' }); resolve('must-not-disclose');
  await assert.rejects(pending, /会话或空间已变化/);
});

test('未登录时不提交密钥创建请求', async () => {
  const state = load(); state.setToken(null);
  await assert.rejects(state.api.createKey({ name: 'name', desc: 'description' }), /登录/);
  assert.equal(state.calls.length, 0);
});
