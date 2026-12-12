const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const ts = require('typescript');
const path = require('node:path');
const exportsObject = {};
vm.runInNewContext(
  ts.transpileModule(
    fs.readFileSync(
      path.join(__dirname, '../src/utils/node-debug-run.ts'),
      'utf8'
    ),
    {
      compilerOptions: {
        module: ts.ModuleKind.CommonJS,
        target: ts.ScriptTarget.ES2022,
      },
    }
  ).outputText,
  { exports: exportsObject, TextEncoder, JSON, Error, Map, Promise }
);
const { NodeDebugRequests, nodeDebugProtocolRoute, nodeDebugCancelRoute } =
  exportsObject;
const pending = (id = 'run_1', version = 7) => ({
  code: 202,
  data: {
    schemaVersion: 'paiflow.node-debug.v1',
    phase: 'pending',
    runId: id,
    state: 'RUNNING',
    workflowVersionId: version,
  },
});
function fixture(responses) {
  let sequence = 0;
  const calls = [];
  let context = 'space1';
  const port = {
    capture: () => context,
    current: c => c === context,
    scope: c => c,
    key: () => `request_${++sequence}`,
    delay: async () => {},
    call: async (...args) => {
      calls.push(args);
      const response = responses.shift();
      if (response instanceof Error) throw response;
      return typeof response === 'function' ? response(...args) : response;
    },
  };
  return {
    requests: new NodeDebugRequests(port),
    calls,
    change: () => (context = 'space2'),
  };
}
test('只对准确202来源回读，任意代码JSON不被当作排队', async () => {
  const f = fixture([
    pending(),
    { code: 0, data: { runId: 'business', state: 'RUNNING' } },
  ]);
  const result = await f.requests.run('/workflow/code/run', { code: 'x' });
  assert.equal(result.data.runId, 'business');
  assert.deepEqual(
    f.calls.map(c => c[0]),
    ['post', 'get']
  );
  assert.equal(f.calls[0][3], f.calls[1][3]);
});
test('无准确schema的202拒绝而非本地成功', async () => {
  const f = fixture([
    { code: 202, data: { runId: 'run_1' } },
    { code: 0, data: 1 },
  ]);
  await assert.rejects(
    f.requests.run('/workflow/code/run', { code: 'x' }),
    /202/
  );
  await f.requests.run('/workflow/code/run', { code: 'x' });
  assert.equal(f.calls[0][3], f.calls[1][3]);
});
test('未知请求重试保持最初正文revision，修改代码才新key', async () => {
  const f = fixture([new Error('lost'), new Error('lost'), { code: 0 }]);
  await assert.rejects(
    f.requests.run('/workflow/code/run', { revision: 2, code: 'x' })
  );
  await assert.rejects(
    f.requests.run('/workflow/code/run', { revision: 3, code: 'x' })
  );
  await f.requests.run('/workflow/code/run', { revision: 3, code: 'y' });
  assert.equal(f.calls[0][2], f.calls[1][2]);
  assert.equal(f.calls[0][3], f.calls[1][3]);
  assert.notEqual(f.calls[1][3], f.calls[2][3]);
});
test('固定Run/版本回读不能替换', async () => {
  const f = fixture([pending(), pending('run_2')]);
  await assert.rejects(
    f.requests.run('/workflow/code/run', { code: 'x' }),
    /固定运行或版本/
  );
});
test('EFFECT_UNKNOWN保留原key并只回读既有Run', async () => {
  const f = fixture([
    pending(),
    { code: 25000, data: { runId: 'run_1', state: 'EFFECT_UNKNOWN' } },
    { code: 0, data: 'done' },
  ]);
  const result = await f.requests.run('/workflow/code/run', { code: 'x' });
  assert.equal(result.code, 25000);
  await f.requests.run('/workflow/code/run', { code: 'x' });
  assert.equal(f.calls[2][0], 'get');
  assert.equal(f.calls[0][3], f.calls[2][3]);
});
test('丢失start响应时Abort按同key登记取消，不重派start', async () => {
  const controller = new AbortController();
  const f = fixture([
    () => {
      controller.abort();
      throw Error('lost');
    },
    pending(),
  ]);
  await assert.rejects(
    f.requests.run('/workflow/code/run', { code: 'x' }, controller.signal),
    { name: 'NodeDebugCancellationPending' }
  );
  assert.equal(f.calls.length, 2);
  assert.equal(f.calls[1][1], '/workflow/node-debug/cancel');
  assert.equal(f.calls[0][3], f.calls[1][3]);
  assert.equal(f.calls[1][6], true);
});
test('取消连接失败后允许同key再次核对取消，不再执行', async () => {
  const controller = new AbortController();
  const f = fixture([
    () => {
      controller.abort();
      throw Error('lost');
    },
    new Error('cancel-lost'),
    { code: 0, data: { state: 'CANCELLED' } },
  ]);
  await assert.rejects(
    f.requests.run('/workflow/code/run', { code: 'x' }, controller.signal)
  );
  await assert.rejects(f.requests.run('/workflow/code/run', { code: 'x' }));
  assert.equal(f.calls[2][1], '/workflow/node-debug/cancel');
  assert.equal(f.calls[0][3], f.calls[2][3]);
});
test('取消端口仅精确相对路由，不能对外带身份', () => {
  assert.equal(
    nodeDebugProtocolRoute('post', 'https://evil/workflow/code/run'),
    false
  );
  assert.equal(nodeDebugCancelRoute('post', '/workflow/code/run'), false);
  assert.equal(
    nodeDebugCancelRoute('post', '/workflow/node-debug/cancel'),
    true
  );
  assert.equal(
    nodeDebugProtocolRoute('get', '/workflow/node-debug/runs/run_1?url=x'),
    false
  );
});
test('取消202不是停止证明，下次核对同key读取新中心状态', async () => {
  const controller = new AbortController();
  const f = fixture([
    () => {
      controller.abort();
      throw Error('lost');
    },
    pending(),
    { code: 0, data: { state: 'CANCELLED' } },
  ]);
  await assert.rejects(
    f.requests.run('/workflow/code/run', { code: 'x' }, controller.signal)
  );
  await assert.rejects(f.requests.run('/workflow/code/run', { code: 'x' }));
  assert.equal(f.calls.length, 3);
  assert.equal(f.calls[1][1], '/workflow/node-debug/cancel');
  assert.equal(f.calls[2][1], '/workflow/node-debug/cancel');
  assert.equal(f.calls[0][3], f.calls[2][3]);
});
