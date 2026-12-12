// 仅用合成响应核对科室选择与异步边界，不访问真实医疗服务。
const fs = require('node:fs')
const path = require('node:path')
const vm = require('node:vm')
const assert = require('node:assert/strict')
const source = fs.readFileSync(path.join(__dirname, '../pages/guahao/guahao.vue'), 'utf8')
const component = vm.runInNewContext(source.match(/<script>([\s\S]*?)<\/script>/)[1].replace('export default', 'module.exports ='), { module: { exports: {} } })
function page(api) {
  const instance = { ...component.data(), $u: { api } }
  for (const [name, method] of Object.entries(component.methods)) instance[name] = method.bind(instance)
  return instance
}
;(async () => {
  const requested = []
  const first = page({ getDeptData: async () => ({ data: [{ id: null }, { id: 3, name: '内科' }, { id: 9 }] }), getDeptdetail: async params => { requested.push(params.id); return { data: [{ id: 20, deptId: params.id }] } } })
  await first.getDeptData()
  assert.equal(requested.join(','), '3')
  assert.equal(first.deptdetail[0].deptId, 3)
  const empty = page({ getDeptData: async () => ({ data: [] }), getDeptdetail: async () => { throw new Error('空列表不应请求详情') } })
  await empty.getDeptData()
  assert.equal(empty.selectedDeptId, null)
  assert.equal(empty.deptLoading, false)
  assert.equal(empty.deptError, '')
  const pending = {}
  const switching = page({ getDeptdetail: ({ id }) => new Promise(resolve => { pending[id] = resolve }) })
  const old = switching.getDeptdetail(3)
  const latest = switching.getDeptdetail(9)
  pending[9]({ data: [{ deptId: 9 }] }); await latest
  pending[3]({ data: [{ deptId: 3 }] }); await old
  assert.equal(switching.deptdetail[0].deptId, 9)
  first.menuHeight = 100
  first.menuItemHeight = 20
  await first.swichMenu(1, 9)
  assert.equal(requested.join(','), '3,9')
  assert.equal(first.current, 1)
  const failed = page({ getDeptData: async () => { throw new Error('合成加载失败') } })
  await failed.getDeptData()
  assert.equal(failed.deptError, '合成加载失败')
  assert.equal(failed.deptLoading, false)
  console.log(JSON.stringify({ checks: 5, result: 'passed', networkCalls: 0 }))
})().catch(error => { console.error(error); process.exitCode = 1 })
