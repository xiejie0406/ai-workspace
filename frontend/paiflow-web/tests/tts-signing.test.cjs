const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const ts = require('typescript');
const path = require('node:path');
const exported = {};
vm.runInNewContext(
  ts.transpileModule(
    fs.readFileSync(
      path.join(__dirname, '../src/utils/tts-signing.ts'),
      'utf8'
    ),
    {
      compilerOptions: {
        module: ts.ModuleKind.CommonJS,
        target: ts.ScriptTarget.ES2022,
      },
    }
  ).outputText,
  { exports: exported, URL, Date, Number, Error }
);
const receipt = () => ({
  appId: 'testapp',
  url: `${exported.TTS_ENDPOINT}?authorization=YWJjZA%3D%3D&date=Thu%2C+01+Aug+2019+01%3A53%3A21+GMT&host=cbm01.cn-huabei-1.xf-yun.com`,
  expiresAt: Math.floor(Date.now() / 1000) + 60,
  issued: true,
  payloadBinding: 'handshake-only',
  providerConnectionStatus: 'unverified',
});
test('TTS仅接受固定私有协议端点，签发状态不伪装Provider连接', () => {
  const value = receipt();
  assert.equal(exported.validateTtsSigningReceipt(value), value);
});
test('TTS拒绝其他主机、用户密码、明文协议、重复参数、额外查询', () => {
  for (const change of [
    u => u.replace('cbm01.cn-huabei-1.xf-yun.com', 'evil.example'),
    u => u.replace('wss://', 'ws://'),
    u => u.replace('wss://', 'wss://a:b@'),
    u => u + '&authorization=YWJj',
    u => u + '&url=https://evil.example',
  ])
    assert.throws(() =>
      exported.validateTtsSigningReceipt({
        ...receipt(),
        url: change(receipt().url),
      })
    );
});
test('TTS拒绝过期/超期以及伪造连接成功', () => {
  for (const update of [
    { expiresAt: 1 },
    { expiresAt: Math.floor(Date.now() / 1000) + 300 },
    { providerConnectionStatus: 'connected' },
    { payloadBinding: 'full-payload' },
  ])
    assert.throws(() =>
      exported.validateTtsSigningReceipt({ ...receipt(), ...update })
    );
});
const load = (file, imports, sandbox = {}) => {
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
      URL,
      Date,
      Number,
      Error,
      JSON,
      Map,
      WeakMap,
      Promise,
      FormData,
      setTimeout,
      clearTimeout,
      ...sandbox,
    }
  );
  return result;
};
function serviceFixture() {
  const state = { spaceId: '42', spaceType: 'personal', enterpriseId: '' };
  let token = 'actor';
  let notify;
  const listeners = {};
  const calls = [];
  let next = () => Promise.resolve(receipt());
  let sequence = 0;
  const service = load(
    'services/voice-synthesis.ts',
    {
      '@/utils/http': {
        default: {
          post: (...args) => {
            calls.push(args);
            return next();
          },
        },
      },
      '@/store/space-store': {
        default: {
          getState: () => state,
          subscribe: fn => {
            notify = fn;
            return () => {
              notify = null;
            };
          },
        },
      },
      uuid: { v4: () => `request_${++sequence}` },
      '@/utils/tts-signing': exported,
    },
    {
      localStorage: { getItem: () => token },
      window: {
        addEventListener: (n, f) => (listeners[n] = f),
        removeEventListener: (n, f) => {
          if (listeners[n] === f) delete listeners[n];
        },
      },
    }
  );
  return {
    service,
    calls,
    state,
    next: value => (next = value),
    change: () => {
      state.spaceId = '43';
      notify?.();
    },
    logout: () => {
      token = null;
      listeners.storage?.({ key: 'accessToken' });
    },
  };
}
test('实际签发服务携原FormData/当前space且未知重试同key，不携Provider凭据', async () => {
  const f = serviceFixture();
  const form = new FormData();
  form.set('text', 'text');
  form.set('tts', 'voice');
  f.next(() => Promise.reject(Error('unknown')));
  await assert.rejects(f.service.requestTtsSign(form));
  f.next(() => Promise.resolve(receipt()));
  await f.service.requestTtsSign(form);
  assert.equal(f.calls[0][0], '/iflygpt/api/tts_sign');
  assert.equal(f.calls[0][1], form);
  assert.equal(f.calls[0][2].headers['space-id'], '42');
  assert.equal(
    f.calls[0][2].headers['X-PaiFlow-Request-Key'],
    f.calls[1][2].headers['X-PaiFlow-Request-Key']
  );
  assert.equal(f.calls[0][2].headers['Content-Type'], 'multipart/form-data');
  assert.equal(Object.keys(f.calls[0][2].headers).length, 3);
});
test('签发迟到跨空间拒绝，租约在切空间/退出时通知播放器结束', async () => {
  const f = serviceFixture();
  let resolve;
  f.next(() => new Promise(r => (resolve = r)));
  const form = new FormData();
  form.set('text', 'x');
  form.set('tts', 'v');
  const pending = f.service.requestTtsSign(form);
  let stopped = 0;
  const lease = f.service.voiceSynthesisLease(() => {
    stopped++;
  });
  f.change();
  resolve(receipt());
  await assert.rejects(pending, /空间已变化/);
  assert.equal(lease.valid(), false);
  assert.equal(stopped, 1);
  lease.release();
});
function playerFixture() {
  const sockets = [];
  let resolve;
  let leaseCallback;
  let leaseValid = true;
  class FakeSocket {
    constructor(url) {
      this.url = url;
      this.readyState = 1;
      sockets.push(this);
    }
    close() {
      this.readyState = 3;
    }
    send(body) {
      this.sent = body;
    }
  }
  FakeSocket.OPEN = 1;
  const player = load(
    'utils/tts.ts',
    {
      '@/services/voice-synthesis': {
        voiceSynthesisLease: callback => {
          leaseCallback = callback;
          return {
            valid: () => leaseValid,
            release: () => {
              leaseValid = false;
            },
          };
        },
      },
      '@/services/chat': { getTtsSign: () => new Promise(r => (resolve = r)) },
      antd: { message: { info: () => {} } },
      'js-base64': {
        Base64: { encode: value => Buffer.from(value).toString('base64') },
      },
    },
    {
      window: { WebSocket: FakeSocket },
      WebSocket: FakeSocket,
      atob: value => Buffer.from(value, 'base64').toString('binary'),
      Float32Array,
      Int16Array,
      Uint8Array,
      ArrayBuffer,
    }
  );
  return {
    player: new player.default({ text: 'unit' }),
    sockets,
    resolve: () => resolve(receipt()),
    expire: () => {
      leaseValid = false;
      leaseCallback();
    },
  };
}
test('原播放器暂停后迟到签发不会建立WS，切scope关闭原连接且丢弃迟到音频', async () => {
  const a = playerFixture();
  a.player.getAudio();
  a.player.resetAudio();
  a.resolve();
  await Promise.resolve();
  await Promise.resolve();
  assert.equal(a.sockets.length, 0);
  const b = playerFixture();
  b.player.getAudio();
  b.resolve();
  await Promise.resolve();
  await Promise.resolve();
  assert.equal(b.sockets.length, 1);
  b.expire();
  const socket = b.sockets[0];
  assert.equal(socket.readyState, 3);
  socket.onmessage({
    data: JSON.stringify({
      header: { status: 1 },
      payload: { audio: { audio: 'AAAAAA==' } },
    }),
  });
  assert.equal(b.player.audioDatas.length, 0);
});
test('原PCM16 Base64解码及有符号归一化保持', () => {
  const f = playerFixture();
  const bytes = Buffer.alloc(6);
  bytes.writeInt16LE(-32768, 0);
  bytes.writeInt16LE(0, 2);
  bytes.writeInt16LE(32767, 4);
  const pcm = f.player.base64ToS16(bytes.toString('base64'));
  assert.deepEqual(Array.from(pcm), [-32768, 0, 32767]);
  assert.deepEqual(Array.from(f.player.transS16ToF32(pcm)), [-1, 0, 1]);
});
test('原播放器真实失败或畸形PCM不伪装音频完成且不继续积累', async () => {
  for (const frame of [
    { header: { code: 42, status: 2 } },
    { header: { code: 0, status: 1 }, payload: { audio: { audio: 'AA==' } } },
  ]) {
    const f = playerFixture();
    f.player.getAudio();
    f.resolve();
    await Promise.resolve();
    await Promise.resolve();
    const socket = f.sockets[0];
    socket.onmessage({ data: JSON.stringify(frame) });
    assert.equal(socket.readyState, 3);
    assert.equal(f.player.audioDatas.length, 0);
  }
});
test('签发FormData重复text或tts不产生请求，避免首get与服务端合并歧义', async () => {
  for (const field of ['text', 'tts']) {
    const f = serviceFixture();
    const form = new FormData();
    form.set('text', 'text');
    form.set('tts', 'voice');
    form.append(field, 'duplicate');
    await assert.rejects(f.service.requestTtsSign(form));
    assert.equal(f.calls.length, 0);
  }
});
