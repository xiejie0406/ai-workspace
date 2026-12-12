const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const ts = require('typescript');
const path = require('node:path');
function execute(file, imports, extra) {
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
      Error,
      Map,
      Date,
      Number,
      URL,
      encodeURIComponent,
      ...extra,
    }
  );
  return out;
}
function fixture() {
  let token = 'actor';
  let state = { spaceId: '42', spaceType: 'personal', enterpriseId: '' };
  let notify;
  let next;
  let read;
  let seq = 0;
  const calls = [],
    redirects = [];
  const window = {
    addEventListener() {},
    location: { assign: url => redirects.push(url) },
  };
  const store = {
    getState: () => state,
    subscribe: f => {
      notify = f;
      return () => {};
    },
  };
  const http = {
    get: async (...args) => {
      calls.push(['get', ...args]);
      return read ? read() : { id: '2', revision: 4, version: 'V1.0' };
    },
    post: async (...args) => {
      calls.push(['post', ...args]);
      return next ? next() : receipt();
    },
  };
  const common = { window, localStorage: { getItem: () => token } };
  const service = execute(
    'services/plugin-authorization.ts',
    {
      '@/utils/http': { default: http },
      '@/store/space-store': { default: store },
      uuid: { v4: () => `request_${++seq}` },
    },
    common
  );
  const plugin = execute(
    'services/plugin.ts',
    {
      './plugin-authorization': service,
      '@/utils/http': { default: http },
      '@/store/space-store': { default: store },
      antd: { message: { success() {}, error() {} } },
    },
    common
  );
  return {
    service,
    plugin,
    calls,
    redirects,
    next: fn => (next = fn),
    read: fn => (read = fn),
    space: id => {
      state = { ...state, spaceId: id };
      notify();
    },
    logout: () => {
      token = null;
      notify();
    },
  };
}
function receipt(extra = {}) {
  return {
    schemaVersion: 'paiflow.plugin-authorization.v1',
    state: 'AUTHORIZATION_PENDING',
    installed: false,
    providerVerified: false,
    intentId: 'intent_one',
    toolId: 2,
    revision: 4,
    version: 'V1.0',
    returnPath: '/plugin/create',
    authorizationEndpoint: 'https://oauth.example/authorize',
    authorizationUrl: 'https://oauth.example/authorize?state=opaque',
    expiresAt: Math.floor(Date.now() / 1000) + 300,
    ...extra,
  };
}
test('原install两消费者先读取准确Tool版本，再发同key意向；不是安装成功', async () => {
  const f = fixture();
  const handle = await f.plugin.installPlugin(2, '/plugin/create');
  assert.equal(f.calls[0][1], '/tool/detail');
  const post = f.calls[1];
  assert.equal(post[2].revision, 4);
  assert.equal(post[2].version, 'V1.0');
  assert.equal(post[3].headers['If-Match'], '"4"');
  assert.equal(post[3].headers['space-id'], '42');
  assert.equal(f.redirects.length, 0);
  handle.redirect();
  assert.equal(f.redirects[0], 'https://oauth.example/authorize?state=opaque');
});
test('未知安装意向重试保持同key，不能改换revision偷偷重派', async () => {
  const f = fixture();
  f.next(() => {
    throw Error('unknown');
  });
  await assert.rejects(f.plugin.installPlugin(2, '/plugin/create'));
  await assert.rejects(f.plugin.installPlugin(2, '/plugin/create'));
  const posts = f.calls.filter(c => c[0] === 'post');
  assert.equal(
    posts[0][3].headers['X-PaiFlow-Request-Key'],
    posts[1][3].headers['X-PaiFlow-Request-Key']
  );
  f.read(() => ({ id: '2', revision: 5, version: 'V2.0' }));
  await assert.rejects(
    f.plugin.installPlugin(2, '/plugin/create'),
    /不能改换工具版本/
  );
  assert.equal(f.calls.filter(c => c[0] === 'post').length, 2);
});
test('裸URL/伪装安装成功及任意跨端点跳转回执均被拒绝', async () => {
  for (const result of [
    'https://evil.example/',
    receipt({ installed: true }),
    receipt({ authorizationUrl: 'https://evil.example/authorize' }),
    receipt({ authorizationUrl: 'https://oauth.example/other' }),
    receipt({ authorizationUrl: 'https://user:pass@oauth.example/authorize' }),
    receipt({ authorizationUrl: 'javascript:alert(1)' }),
  ]) {
    const f = fixture();
    f.next(() => result);
    await assert.rejects(f.plugin.installPlugin(2, '/plugin/create'));
    assert.equal(f.redirects.length, 0);
  }
});
test('授权回执或Tool读取跨scope即使往返也不能迟到跳转', async () => {
  const f = fixture();
  let resolve;
  f.next(() => new Promise(r => (resolve = r)));
  const pending = f.plugin.installPlugin(2, '/plugin/create');
  await new Promise(setImmediate);
  f.space('43');
  f.space('42');
  resolve(receipt());
  await assert.rejects(pending, /已结束的会话或空间/);
  assert.equal(f.redirects.length, 0);
});
test('0.5秒提示期间切空间/退出后，原handle拒绝浏览器跳转', async () => {
  const f = fixture();
  const handle = await f.plugin.installPlugin(2, '/plugin/create');
  f.logout();
  assert.throws(() => handle.redirect(), /已失效/);
  assert.equal(f.redirects.length, 0);
});
test('原固定返回路径不得由浏览器换成外部或协议相对地址', async () => {
  const f = fixture();
  for (const redirect of [
    'https://evil.example/',
    '//evil.example/',
    '/plugin/create?next=evil',
  ])
    await assert.rejects(f.plugin.installPlugin(2, redirect));
  assert.equal(f.calls.length, 0);
});
test('Tool详情未返回时空间往返，安装意向根本不提交', async () => {
  const f = fixture();
  let resolve;
  f.read(() => new Promise(r => (resolve = r)));
  const pending = f.plugin.installPlugin(2, '/plugin/create');
  f.space('43');
  f.space('42');
  resolve({ id: '2', revision: 4, version: 'V1.0' });
  await assert.rejects(pending, /空间已变化/);
  assert.equal(f.calls.filter(c => c[0] === 'post').length, 0);
});
