const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const ts = require('typescript');
const path = require('node:path');
function fixture() {
  const exported = {},
    calls = [];
  vm.runInNewContext(
    ts.transpileModule(
      fs.readFileSync(path.join(__dirname, '../src/services/agent.ts'), 'utf8'),
      {
        compilerOptions: {
          module: ts.ModuleKind.CommonJS,
          target: ts.ScriptTarget.ES2022,
        },
      }
    ).outputText,
    {
      exports: exported,
      Number,
      JSON,
      Error,
      require: name => {
        if (name === './image-generation')
          return {
            generateOwnedImage: () => {
              throw Error('删除夹具不生成图片');
            },
          };
        if (name === '@/utils/http')
          return {
            default: {
              delete: async (...args) => {
                calls.push(['delete', ...args]);
                return null;
              },
              post: async (...args) => {
                calls.push(['post', ...args]);
                return null;
              },
            },
          };
        if (name === 'axios') return { default: {} };
        if (name === 'qs') return { default: { stringify: JSON.stringify } };
        throw Error(name);
      },
    }
  );
  return { api: exported, calls };
}
test('旧Bot删除必须先前读取revision，不能临时GET最新版', async () => {
  const f = fixture();
  for (const value of [
    undefined,
    null,
    -1,
    1.5,
    Number.MAX_SAFE_INTEGER + 1,
    'bad',
  ])
    await assert.rejects(f.api.deleteBotAPI(8, value));
  assert.equal(f.calls.length, 0);
  await f.api.deleteBotAPI('8', '2', '5');
  const call = f.calls[0];
  assert.equal(call[0], 'delete');
  assert.equal(call[1], '/sparkbot/deleteBot');
  assert.equal(call[2].headers['If-Match'], '"2"');
  assert.equal(call[2].params.revision, '2');
  assert.equal(call[2].params.workflowRevision, '5');
});
test('普通my-bot删除沿用原form消费者并显式携原Agent/Workflow revision', async () => {
  const f = fixture();
  await f.api.deleteAgent({ botId: 8, revision: 2, workflowRevision: 5 });
  const body = JSON.parse(f.calls[0][2]);
  assert.equal(body.revision, 2);
  assert.equal(body.workflowRevision, 5);
});
