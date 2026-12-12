const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const ts = require('typescript');
const path = require('node:path');
function execute(file, imports, extra = {}) {
  const result = {};
  vm.runInNewContext(
    ts.transpileModule(
      fs.readFileSync(path.join(__dirname, '../src', file), 'utf8'),
      {
        compilerOptions: {
          module: ts.ModuleKind.CommonJS,
          target: ts.ScriptTarget.ES2022,
        },
      }
    ).outputText,
    {
      exports: result,
      require: name => {
        if (name in imports) return imports[name];
        throw Error(name);
      },
      JSON,
      Error,
      FormData,
      encodeURIComponent,
      AbortController,
      setTimeout: fn => {
        queueMicrotask(fn);
        return 1;
      },
      clearTimeout: () => {},
      ...extra,
    }
  );
  return result;
}
function fixture(responses) {
  let sequence = 0;
  let token = 'actor';
  const state = { spaceId: '42', spaceType: 'personal', enterpriseId: '' };
  const calls = [];
  const assist = execute('utils/prompt-assist.ts', {
    '@microsoft/fetch-event-source': {},
    uuid: { v4: () => `request_${++sequence}` },
    antd: { message: { error: () => {} } },
    '@/components/workflow/utils': { getAuthorization: () => token },
    '@/store/space-store': { default: { getState: () => state } },
  });
  const service = execute('services/bot-assist.ts', {
    '@/utils/prompt-assist': assist,
    '@/utils/http': {
      getLanguageCode: () => 'zh-CN',
      default: {
        post: async (...args) => {
          calls.push(args);
          const next = responses.shift();
          if (next instanceof Error) throw next;
          return typeof next === 'function' ? next() : next;
        },
      },
    },
  });
  return { service, calls, state };
}
const queued = (runId = 'run_one') => ({
  schemaVersion: 'paiflow.bot-assist.v1',
  phase: 'pending',
  runId,
  requestId: 'request_one',
});
test('原一句话入口准确URL编码并回读同key真实配置', async () => {
  const f = fixture([queued(), { botName: 'name', promptStructList: [] }]);
  const result = await f.service.botAssist('bot-sentence', {
    sentence: 'a&b?#',
  });
  assert.equal(result.botName, 'name');
  assert.equal(f.calls.length, 2);
  assert.match(f.calls[0][0], /sentence=a%26b%3F%23$/);
  assert.equal(
    f.calls[0][2].headers['X-PaiFlow-Request-Key'],
    f.calls[1][2].headers['X-PaiFlow-Request-Key']
  );
  assert.equal(f.calls[0][2].headers['space-id'], '42');
});
test('原输入示例仍为FormData三个字段，原开场白仍返回字符串', async () => {
  const f = fixture([['one', 'two', 'three'], 'hello']);
  const result = await f.service.botAssist('bot-input-example', {
    botName: 'name',
    botDesc: 'desc',
    prompt: 'prompt',
  });
  assert.equal(result.length, 3);
  assert.equal(f.calls[0][1].get('botName'), 'name');
  assert.equal(f.calls[0][1].get('botDesc'), 'desc');
  assert.equal(f.calls[0][1].get('prompt'), 'prompt');
  assert.equal(f.calls[0][2].headers['Content-Type'], 'multipart/form-data');
  assert.equal(
    await f.service.botAssist('bot-prologue', { name: 'name' }),
    'hello'
  );
});
test('助手辅助网络未知重试保留key，跨scope迟到拒绝', async () => {
  const f = fixture([
    new Error('unknown'),
    'ok',
    () => {
      f.state.spaceId = '43';
      return 'late';
    },
  ]);
  await assert.rejects(f.service.botAssist('bot-prologue', { name: 'name' }));
  await f.service.botAssist('bot-prologue', { name: 'name' });
  assert.equal(
    f.calls[0][2].headers['X-PaiFlow-Request-Key'],
    f.calls[1][2].headers['X-PaiFlow-Request-Key']
  );
  await assert.rejects(
    f.service.botAssist('bot-prologue', { name: 'other' }),
    /原空间/
  );
});
test('原助手辅助回读不能偷偷改换运行，不接受空成功', async () => {
  const f = fixture([queued(), queued('another_run')]);
  await assert.rejects(
    f.service.botAssist('bot-prologue', { name: 'name' }),
    /固定运行/
  );
  const empty = fixture(['']);
  await assert.rejects(
    empty.service.botAssist('bot-prologue', { name: 'name' }),
    /原业务结果/
  );
});
test('同次辅助等待冻结原输入，调用方修改对象不改换请求正文', async () => {
  const input = { name: 'first' };
  const f = fixture([
    () => {
      input.name = 'changed';
      return queued();
    },
    'done',
  ]);
  await f.service.botAssist('bot-prologue', input);
  assert.equal(f.calls[0][1].name, 'first');
  assert.equal(f.calls[1][1].name, 'first');
});
