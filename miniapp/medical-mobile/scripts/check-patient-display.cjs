const fs = require('node:fs')
const path = require('node:path')
const vm = require('node:vm')
const assert = require('node:assert/strict')
const root = path.resolve(__dirname, '..')
const read = file => fs.readFileSync(path.join(root, file), 'utf8')
const hpv = read('pages/my/hpv-view/hpv-view.vue')
const label = hpv.match(/<text>{{(item.number \?[^}]+)}}<\/text>/)[1]
const number = hpv.match(/<text>{{(item.number \|\| item.id)}}<\/text>/)[1]
for (const [item, expectedLabel, expectedNumber] of [[{ id: 1, number: null }, '预约编号:', 1], [{ id: 1, number: 'EXISTING-ORDER' }, '订单编号:', 'EXISTING-ORDER']]) {
  assert.equal(vm.runInNewContext(label, { item }), expectedLabel)
  assert.equal(vm.runInNewContext(number, { item }), expectedNumber)
}
assert.match(hpv, /Cancel\(item.id\)/)
const apiCalls = []
const api = vm.runInNewContext(read('common/http.api.js').replace(/^import .*$/mg, '').replace(/export default\s*{\s*install\s*}/, '({ install })'), { request() {}, unavailable() {}, clearSession() {} })
const host = { $u: { get: (...args) => apiCalls.push(args) } }
api.install(null, host)
host.$u.api.getPatientInfoById(1)
host.$u.api.getDeptInfoById(3)
assert.equal(apiCalls[0].length, 1)
assert.equal(apiCalls[0][0], '/admin/patient/findById/1')
assert.equal(apiCalls[1].length, 1)
const hospitalSource = read('pages/my/hospitalization/hospitalization.vue')
const component = vm.runInNewContext(hospitalSource.match(/<script>([\s\S]*?)<\/script>/)[1].replace('export default', 'module.exports ='), { module: { exports: {} } })
function page(patientResponse) {
  const instance = { ...component.data(), $set(target, key, value) { target[key] = value }, $u: { api: {
    gethospitalization: async () => ({ data: [{ id: 1, opatientId: 1, odepartmentId: 3, obedNumber: 6001 }] }),
    getDeptInfoById: async id => ({ data: { id, name: '原二级诊室' } }),
    getPatientInfoById: patientResponse
  } } }
  for (const [name, method] of Object.entries(component.methods)) instance[name] = method.bind(instance)
  return instance
}
;(async () => {
  const female = page(async () => ({ data: { opatientName: '合成患者', ogender: 0 } }))
  await female.getData()
  assert.equal(female.hospitalizations[0].name, '合成患者')
  assert.equal(female.hospitalizations[0].ogender, 0)
  assert.equal(female.hospitalizations[0].departmentName, '原二级诊室')
  assert.equal(female.loading, false)
  const unknown = page(async () => ({ data: { opatientName: '合成患者', ogender: null } }))
  await unknown.getData()
  assert.equal(unknown.hospitalizations[0].ogender, null)
  const failed = page(async () => { throw new Error('合成患者加载失败') })
  await failed.getData()
  assert.equal(failed.hospitalizations[0].patientError, true)
  assert.equal(failed.loadError, '合成患者加载失败')
  assert.equal(failed.loading, false)
  const examinationSource = read('pages/my/physicalexamination/physicalexamination.vue')
  assert.match(examinationSource, /item.packageTitle/)
  assert.match(examinationSource, /:src="item.imageUrl"/)
  const examination = vm.runInNewContext(examinationSource.match(/<script>([\s\S]*?)<\/script>/)[1].replace('export default', 'module.exports ='), { module: { exports: {} } })
  const pending = {}
  const patientCalls = []
  const packageCalls = []
  let nextLoad = false
  const orders = { ...examination.data(), $u: { api: {
    getAppointment: async () => ({ code: 200, data: [{ id: 1, pid: 1, examinationId: 10, name: '旧错误套餐名', imageUrl: '/static/logo.png' }, { id: 2, pid: 2, examinationId: 20, name: '患者乙' }, { id: 3, pid: '1', examinationId: '10', name: '患者甲' }] }),
    getPatientInfoById: id => { patientCalls.push(id); return nextLoad ? Promise.resolve({ data: { opatientName: id === 1 ? '患者甲' : '患者乙' } }) : new Promise(resolve => { pending[id] = resolve }) },
    getPhysicalExaminationById: async ({ id }) => { packageCalls.push(id); return { data: { title: id === 10 ? '套餐甲' : '套餐乙' } } }
  } } }
  for (const [name, method] of Object.entries(examination.methods)) orders[name] = method.bind(orders)
  const loading = orders.fetchAppointmentData()
  await new Promise(resolve => setImmediate(resolve))
  pending[2]({ data: { opatientName: '患者乙' } })
  pending[1]({ data: { opatientName: '患者甲' } })
  await loading
  assert.equal(orders.scordList[0].patientName, '患者甲')
  assert.equal(orders.scordList[0].packageTitle, '套餐甲')
  assert.equal(orders.scordList[0].name, '旧错误套餐名')
  assert.equal(orders.scordList[1].patientName, '患者乙')
  assert.equal(orders.scordList[1].packageTitle, '套餐乙')
  assert.equal(orders.scordList[1].name, '患者乙')
  assert.equal(orders.scordList[0].imageUrl, '/static/logo.png')
  assert.equal(orders.scordList[2].patientName, '患者甲')
  assert.equal(orders.scordList[2].packageTitle, '套餐甲')
  assert.equal(patientCalls.join(','), '1,2')
  assert.equal(packageCalls.join(','), '10,20')
  nextLoad = true
  patientCalls.length = 0
  packageCalls.length = 0
  await orders.fetchAppointmentData()
  assert.equal(patientCalls.join(','), '1,2')
  assert.equal(packageCalls.join(','), '10,20')
  const nucleic = read('pages/my/vaccine/nucleic-acid/nucleic-acid.vue')
  const price = nucleic.match(/<text>{{(item.price === null[^}]+)}}<\/text>/)[1]
  assert.equal(vm.runInNewContext(price, { item: { price: null } }), '费用待确认')
  assert.equal(vm.runInNewContext(price, { item: { price: 0 } }), '¥0')
  const coupon = read('pages/my/coupon/coupon.vue')
  const notices = []
  const couponComponent = vm.runInNewContext(coupon.match(/<script>([\s\S]*?)<\/script>/)[1].replace('export default', 'module.exports ='), { module: { exports: {} }, uni: { showToast: options => notices.push(options.title) } })
  const ownedCoupons = { list: [{ id: 1, status: '已领取' }] }
  couponComponent.methods.submitClick.call(ownedCoupons, 1)
  assert.equal(ownedCoupons.list[0].status, '已领取')
  assert.equal(notices[0], '优惠券使用/核销暂未接入')
  console.log(JSON.stringify({ checks: 13, result: 'passed', networkCalls: 0 }))
})().catch(error => { console.error(error); process.exitCode = 1 })
