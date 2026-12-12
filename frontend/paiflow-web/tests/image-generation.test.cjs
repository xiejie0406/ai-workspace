const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const ts = require('typescript');
const path = require('node:path');
function load(file, imports = {}, extra = {}) {
  const out = {};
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
      exports: out,
      require: name => {
        if (name in imports) return imports[name];
        throw Error(name);
      },
      JSON,
      Object,
      Error,
      Array,
      Blob,
      Map,
      setTimeout: fn => {
        queueMicrotask(fn);
        return 1;
      },
      clearTimeout() {},
      encodeURIComponent,
      ...extra,
    }
  );
  return out;
}
const id = '12345678-1234-1234-1234-123456789012',
  ref = 'paiflow-file:' + id;
const queued = (runId = 'image_run') => ({
  schemaVersion: 'paiflow.image-generation.v1',
  phase: 'pending',
  requestId: 'image_request',
  runId,
});
const completed = () => ({
  ...queued(),
  phase: 'completed',
  state: 'UPLOADED',
  s3Key: id,
  fileRef: ref,
  downloadLink: ref,
});
function fixture(responses) {
  const state = { spaceId: '42', spaceType: 'personal', enterpriseId: '' };
  let seq = 0;
  const calls = [];
  const owned = load('utils/owned-files.ts');
  const transport = new owned.OwnedFileTransport(
    () => ({
      key: 'actor:' + state.spaceId,
      authorization: 'Bearer actor',
      spaceId: state.spaceId,
      center: '/paiflow/legacy',
    }),
    async () => new Blob(['local image']),
    () => 'blob:owned',
    () => {}
  );
  const assist = load('utils/prompt-assist.ts', {
    '@microsoft/fetch-event-source': {},
    uuid: { v4: () => `request_${++seq}` },
    antd: { message: { error() {} } },
    '@/components/workflow/utils': { getAuthorization: () => 'Bearer actor' },
    '@/store/space-store': { default: { getState: () => state } },
  });
  const service = load('services/image-generation.ts', {
    '@/utils/prompt-assist': assist,
    '@/utils/http': {
      normalizeOwnedFileRequest: value => transport.normalize(value),
      default: {
        get: async (...args) => {
          calls.push(args);
          let next = responses.shift();
          if (next instanceof Error) throw next;
          if (typeof next === 'function') next = next();
          return transport.hydrate(await next);
        },
      },
    },
  });
  return { service, calls, state, transport };
}
test('原图片生成精确编码描述，排队按同key回读到私有IMAGE注册', async () => {
  const f = fixture([queued(), completed()]);
  const result = await f.service.generateOwnedImage('a&b?#');
  assert.match(f.calls[0][0], /content=a%26b%3F%23$/);
  assert.equal(result.downloadLink, 'blob:owned');
  assert.equal(f.transport.normalize(result).downloadLink, ref);
  assert.equal(
    f.calls[0][1].headers['X-PaiFlow-Request-Key'],
    f.calls[1][1].headers['X-PaiFlow-Request-Key']
  );
  assert.equal(f.calls[0][1].headers['space-id'], '42');
});
test('图片网络未知重试不重派另一个Run', async () => {
  const f = fixture([new Error('unknown'), completed()]);
  await assert.rejects(f.service.generateOwnedImage('text'));
  await f.service.generateOwnedImage('text');
  assert.equal(
    f.calls[0][1].headers['X-PaiFlow-Request-Key'],
    f.calls[1][1].headers['X-PaiFlow-Request-Key']
  );
});
test('任意Provider URL或无真实文件注册的空成功不能进入原图片界面', async () => {
  for (const result of [
    'https://evil.example/image.png',
    { downloadLink: 'https://evil.example/image.png', s3Key: 'fake' },
    { ...completed(), downloadLink: 'https://evil.example/image.png' },
    { ...completed(), state: 'PENDING' },
  ]) {
    const f = fixture([result]);
    await assert.rejects(f.service.generateOwnedImage('text'));
  }
});
test('图片回读不能替换固定Run，跨space迟到不交付', async () => {
  const f = fixture([queued(), queued('changed')]);
  await assert.rejects(f.service.generateOwnedImage('text'), /正式Run来源/);
  const other = fixture([
    () => {
      other.state.spaceId = '43';
      return completed();
    },
  ]);
  await assert.rejects(other.service.generateOwnedImage('text'), /空间已结束/);
});
test('图片结束等待不伪装为Provider已停止，已aborted不提交新请求', async () => {
  const f = fixture([]);
  const controller = new AbortController();
  controller.abort();
  await assert.rejects(
    f.service.generateOwnedImage('text', controller.signal),
    /真实运行仍由中心核对/
  );
  assert.equal(f.calls.length, 0);
});
