const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const ts = require('typescript');
const path = require('node:path');
const ref = 'paiflow-file:12345678-1234-1234-1234-123456789012';
function fixture(deferred = false) {
  const states = [],
    deps = [],
    cleanups = [],
    effects = [],
    subscribers = new Set();
  let cursor = 0,
    space = '42',
    resolve;
  const react = {
    createElement: (type, props, ...children) => ({
      type,
      props: { ...props, children },
    }),
    useState(initial) {
      const i = cursor++;
      if (!(i in states)) states[i] = initial;
      return [
        states[i],
        value => {
          states[i] = value;
        },
      ];
    },
    useRef(initial) {
      const i = cursor++;
      return (states[i] ??= { current: initial });
    },
    useEffect(fn, next) {
      const i = cursor++;
      if (!deps[i] || next.some((v, j) => v !== deps[i][j])) {
        deps[i] = next;
        effects.push(() => {
          cleanups[i]?.();
          cleanups[i] = fn();
        });
      }
    },
  };
  react.default = react;
  const exports = {};
  let displaySource = new Map();
  const http = {
    hydrateOwnedFiles: async value => {
      if (deferred) await new Promise(done => (resolve = done));
      const url = 'blob:private-audio';
      displaySource.set(url, value.fileUrl);
      return { fileUrl: url };
    },
    normalizeOwnedFileRequest: value => {
      if (!displaySource.has(value.fileUrl)) throw Error('old scope');
      return { fileUrl: displaySource.get(value.fileUrl) };
    },
  };
  const source = fs.readFileSync(
    path.join(__dirname, '../src/components/markdown-render/owned-audio.tsx'),
    'utf8'
  );
  vm.runInNewContext(
    ts.transpileModule(source, {
      compilerOptions: {
        module: ts.ModuleKind.CommonJS,
        target: ts.ScriptTarget.ES2022,
        jsx: ts.JsxEmit.React,
      },
    }).outputText,
    {
      exports,
      require: name =>
        ({
          react: react,
          'react-markdown': { defaultUrlTransform: url => 'default:' + url },
          '@/store/space-store': {
            default: {
              getState: () => ({
                spaceId: space,
                spaceType: 'personal',
                enterpriseId: '',
              }),
              subscribe: fn => {
                subscribers.add(fn);
                return () => subscribers.delete(fn);
              },
            },
          },
          '@/utils/http': http,
        })[name],
      localStorage: { getItem: () => 'test-token' },
      window: { addEventListener() {}, removeEventListener() {} },
      HTMLAudioElement: class {},
      Set,
      Map,
      Error,
      JSON,
      Promise,
    }
  );
  return {
    api: exports,
    render: src => {
      cursor = 0;
      const view = exports.OwnedAudio({ src, controls: true });
      while (effects.length) effects.shift()();
      return view;
    },
    change: next => {
      space = next;
      displaySource.clear();
      for (const f of subscribers) f();
    },
    finish: () => resolve?.(),
    flush: () => new Promise(setImmediate),
  };
}
test('原Markdown仅audio/source准确私有UUID保留，其余URL沿原默认过滤', () => {
  const f = fixture();
  assert.equal(f.api.ownedAudioUrl(ref, 'src', { tagName: 'source' }), ref);
  assert.equal(f.api.ownedAudioUrl(ref, 'src', { tagName: 'audio' }), ref);
  assert.equal(
    f.api.ownedAudioUrl(ref, 'href', { tagName: 'a' }),
    'default:' + ref
  );
  assert.equal(
    f.api.ownedAudioUrl('javascript:evil', 'src', { tagName: 'audio' }),
    'default:javascript:evil'
  );
  assert.equal(
    f.api.ownedAudioUrl('paiflow-file:not-an-id', 'src', { tagName: 'source' }),
    'default:paiflow-file:not-an-id'
  );
});
test('原audio布局保留并通过既有私有文件适配显示blob，源变更不闪现旧音频', async () => {
  const f = fixture();
  assert.equal(f.render(ref).props.src, undefined);
  await f.flush();
  const view = f.render(ref);
  assert.equal(view.type, 'audio');
  assert.equal(view.props.controls, true);
  assert.equal(view.props.src, 'blob:private-audio');
  assert.equal(
    f.render('paiflow-file:22345678-1234-1234-1234-123456789012').props.src,
    undefined
  );
});
test('空间ABA使晚到音频失效，不将旧空间blob显示在新空间', async () => {
  const f = fixture(true);
  f.render(ref);
  f.change('99');
  f.change('42');
  f.finish();
  await f.flush();
  assert.equal(f.render(ref).props.src, undefined);
});
test('切空间后已展示私有音频立即清除，外部URL不经Bearer文件请求', async () => {
  const f = fixture();
  f.render(ref);
  await f.flush();
  assert.equal(f.render(ref).props.src, 'blob:private-audio');
  f.change('99');
  assert.equal(f.render(ref).props.src, undefined);
  assert.equal(
    f.render('https://example.com/public.mp3').props.src,
    'https://example.com/public.mp3'
  );
});
