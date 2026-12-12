const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const test = require('node:test');
const assert = require('node:assert/strict');
const ts = require('typescript');

function load() {
  let token = 'session';
  let space = { spaceType: 'personal', enterpriseId: '', spaceId: '3' };
  const calls = [];
  let response = () =>
    Promise.resolve({
      id: '2',
      revision: 4,
      version: 'V1.0',
      operationId: 'lookup',
    });
  const http = Object.fromEntries(
    ['get', 'post', 'put', 'delete'].map(method => [
      method,
      (...args) => {
        calls.push({ method, args });
        return response();
      },
    ])
  );
  const module = { exports: {} };
  const source = fs.readFileSync(
    path.join(__dirname, '../src/services/plugin.ts'),
    'utf8'
  );
  const js = ts.transpileModule(source, {
    compilerOptions: {
      module: ts.ModuleKind.CommonJS,
      target: ts.ScriptTarget.ES2022,
    },
  }).outputText;
  vm.runInNewContext(js, {
    module,
    exports: module.exports,
    localStorage: { getItem: () => token },
    require: name => {
      if (name === './plugin-authorization')
        return {
          preparePluginAuthorization: () => {
            throw Error('此夹具不发起插件授权');
          },
          pluginAuthorizationScopeGuard: () => () => true,
        };
      if (name === '@/utils/http') return { default: http };
      if (name === '@/store/space-store')
        return { default: { getState: () => space } };
      if (name === 'antd') return { message: { success() {}, error() {} } };
      throw new Error(name);
    },
  });
  return {
    api: module.exports,
    calls,
    token: value => {
      token = value;
    },
    space: value => {
      space = value;
    },
    respond: value => {
      response = value;
    },
  };
}
const plain = value => JSON.parse(JSON.stringify(value));
const debug = {
  id: '2',
  name: 'lookup',
  endPoint: 'https://approved.invalid/lookup',
  method: 'GET',
  webSchema: '{"toolRequestInput":[]}',
  authInfo: 'never-forward-browser-credential',
  revision: 999,
};
test('删除携带读取行的准确revision且缺失时不读取或写入', async () => {
  const state = load();
  await assert.rejects(state.api.deleteTool({ id: '2' }), /版本/);
  assert.equal(state.calls.length, 0);
  await state.api.deleteTool({ id: '2', revision: 7 });
  assert.deepEqual(plain(state.calls[0]), {
    method: 'delete',
    args: ['/tool/delete-tool', { params: { id: '2', revision: 7 } }],
  });
});
test('调试只用先前详情的固定revision和version且不转发浏览器密钥', async () => {
  const state = load();
  await state.api.getToolDetail({ id: '2', temporary: true });
  await state.api.debugTool(debug, 'click_key_123');
  const call = state.calls[1];
  assert.equal(call.args[1].revision, 4);
  assert.equal(call.args[1].version, 'V1.0');
  assert.equal(call.args[1].operationId, 'lookup');
  assert.equal(call.args[1].authInfo, undefined);
  assert.equal(call.args[2].headers['X-PaiFlow-Request-Key'], 'click_key_123');
  assert.equal(state.calls.filter(call => call.method === 'get').length, 1);
});
test('没有当前范围已读快照时拒绝调试且不临时读取最新工具', async () => {
  const state = load();
  await assert.rejects(
    state.api.debugTool(debug, 'click_key_123'),
    /保存或读取/
  );
  assert.equal(state.calls.length, 0);
});
test('暂存响应版本贯穿下一次保存而不额外读取最新版本', async () => {
  const state = load();
  await state.api.temporaryTool({ name: 'new' });
  await state.api.temporaryTool({ id: '2', name: 'changed' });
  assert.equal(state.calls[1].args[1].revision, 4);
  assert.equal(state.calls.filter(call => call.method === 'get').length, 0);
});
test('会话切换后不能复用另一个会话的工具快照', async () => {
  const state = load();
  await state.api.getToolDetail({ id: '2' });
  state.token('other');
  await assert.rejects(
    state.api.debugTool(debug, 'click_key_123'),
    /保存或读取/
  );
  assert.equal(state.calls.length, 1);
});
test('调试的迟到结果不能在另一空间披露为成功', async () => {
  const state = load();
  await state.api.getToolDetail({ id: '2' });
  let resolve;
  state.respond(
    () =>
      new Promise(done => {
        resolve = done;
      })
  );
  const pending = state.api.debugTool(debug, 'click_key_123');
  state.space({ spaceType: 'team', enterpriseId: '4', spaceId: '5' });
  resolve({ privateOldScopeResult: true });
  await assert.rejects(pending, /会话或空间已变化/);
});
test('详情调试使用明确传入的已读版本，不被另一组件较新缓存替换', async () => {
  const state = load();
  await state.api.getToolDetail({ id: '2' });
  await state.api.debugTool(debug, 'click_key_123', {
    id: '2',
    revision: 2,
    version: 'V0.1',
    operationId: 'old-operation',
  });
  assert.equal(state.calls[1].args[1].revision, 2);
  assert.equal(state.calls[1].args[1].version, 'V0.1');
  assert.equal(state.calls[1].args[1].operationId, 'old-operation');
  await assert.rejects(
    state.api.debugTool(debug, 'click_key_456', { id: 'other', revision: 2 }),
    /准确版本/
  );
  assert.equal(state.calls.length, 2);
});
