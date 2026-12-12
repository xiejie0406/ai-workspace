const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const ts = require('typescript');
const path = require('node:path');
function load(file, imports, extra = {}) {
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
      JSON,
      Error,
      Array,
      require: name => {
        if (name in imports) return imports[name];
        throw Error(name);
      },
      ...extra,
    }
  );
  return out;
}
function storeFixture() {
  let persistOptions;
  const result = load('store/spark-store/order-store.ts', {
    zustand: {
      create: () => creator => {
        let state;
        const get = () => state;
        const set = change =>
          Object.assign(
            state,
            typeof change === 'function' ? change(state) : change
          );
        const hook = () => state;
        hook.getState = get;
        state = creator(set, get, hook);
        return hook;
      },
    },
    'zustand/middleware': {
      persist: (creator, options) => {
        persistOptions = options;
        return creator;
      },
      createJSONStorage: () => ({}),
    },
  });
  return { state: result.default.getState(), options: persistOptions };
}
test('无商业来源时初始及清空状态为未知，不假设免费或未过期付费套餐', () => {
  const f = storeFixture();
  assert.equal(f.state.userOrderType, 'unknown');
  assert.equal(f.state.userOrderMeta.length, 0);
  assert.equal(f.state.orderDerivedInfo.useOrder.menu, 'NOT_CONFIGURED');
  assert.equal(f.state.orderDerivedInfo.useOrder.isExpired, null);
  assert.deepEqual(Array.from(f.state.orderDerivedInfo.orderShowArr), [-1, -1]);
  f.state.setUserOrderMeta([
    {
      menu: 'PERSONAL_EDITION',
      startTime: '2026-01-01',
      endTime: '2026-12-31',
      isExpired: false,
    },
  ]);
  assert.equal(f.state.orderDerivedInfo.orderShowArr[0], 1);
  f.state.setUserOrderMeta([]);
  assert.equal(f.state.orderDerivedInfo.useOrder.menu, 'NOT_CONFIGURED');
  assert.equal(f.state.orderDerivedInfo.orderTraceAndIcon, -1);
});
test('原已核实商业记录仍沿用原个人/团队展示规则，不跨会话持久缓存权益', () => {
  const f = storeFixture();
  f.state.setSpaceTypeAtom('team');
  f.state.setUserOrderMeta([
    {
      menu: 'TEAM_EDITION',
      startTime: '2026-01-01',
      endTime: '2026-12-31',
      isExpired: false,
    },
  ]);
  assert.equal(f.state.orderDerivedInfo.orderShowArr[1], 2);
  assert.equal(f.options.version, 1);
  assert.deepEqual(Object.keys(f.options.partialize(f.state)), []);
  assert.deepEqual(
    Object.keys(
      f.options.migrate({ userOrderMeta: [{ menu: 'ENTERPRISE_EDITION' }] })
    ),
    []
  );
});
function hookFixture() {
  const state = { spaceType: 'personal', spaceId: '42', enterpriseId: '' };
  let next = () => Promise.reject(Error('not-configured'));
  const changes = [];
  const actions = Object.fromEntries(
    [
      'setUserOrderList',
      'setUserOrderType',
      'setUserOrderNow',
      'setTraceColumn',
      'setUserOrderMeta',
      'setSpaceTypeAtom',
      'setIsSpecialUser',
    ].map(key => [key, value => changes.push([key, value])])
  );
  const space = selector => selector(state);
  space.getState = () => state;
  const api = Object.fromEntries(
    [
      'getOrderList',
      'getResourceUsage',
      'getUserMeta',
      'getTeamMeta',
      'getSpecialUser',
    ].map(key => [key, () => next()])
  );
  const source = load(
    'hooks/use-order-data.ts',
    {
      react: { useEffect: fn => fn() },
      '@/store/spark-store/order-store': { default: () => actions },
      '@/store/space-store': { default: space },
      '@/store/user-store': {
        default: selector => selector({ user: { uid: '7' } }),
      },
      '@/services/order': api,
    },
    { localStorage: { getItem: () => 'actor' } }
  );
  const hook = source.default();
  changes.length = 0;
  return { hook, changes, state, next: fn => (next = fn) };
}
test('原商业hook查询失败不把未知装成free，不沿用旧付费或特殊权限', async () => {
  const f = hookFixture();
  await f.hook.fetchOrderList();
  await f.hook.fetchUserMeta();
  await f.hook.fetchSpecialUser();
  assert.equal(
    f.changes.some(
      ([key, value]) => key === 'setUserOrderType' && value === 'free'
    ),
    false
  );
  assert.equal(
    f.changes.some(
      ([key, value]) => key === 'setUserOrderType' && value === 'unknown'
    ),
    true
  );
  assert.equal(
    f.changes.some(
      ([key, value]) => key === 'setIsSpecialUser' && value === false
    ),
    true
  );
});
test('商业资料迟到跨空间不更新新空间缓存，truthy对象不能充当特权布尔', async () => {
  const f = hookFixture();
  let reject;
  f.next(() => new Promise((_, r) => (reject = r)));
  const pending = f.hook.fetchOrderList();
  f.state.spaceId = '43';
  reject(Error('old'));
  await pending;
  assert.equal(f.changes.length, 0);
  f.next(() => Promise.resolve({ authorized: true }));
  await f.hook.fetchSpecialUser();
  assert.equal(f.changes.at(-1)[1], false);
});
