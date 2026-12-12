const fs = require('node:fs')
const path = require('node:path')
const vm = require('node:vm')
const assert = require('node:assert/strict')
const root = path.resolve(__dirname, '..')
class ClockDate extends Date { constructor(...args) { super(...(args.length ? args : [2026, 11, 29, 8])) } }
const context = { module: { exports: {} }, Date: ClockDate }
vm.runInNewContext(fs.readFileSync(path.join(root, 'common/common.js'), 'utf8'), context)
const common = context.module.exports
const formatted = start => common.weekDate(start).dayList.slice(0, 7).map(day => common.GetNowTime(new Date(day.year, day.month - 1, day.day)))
assert.equal(formatted(new Date(2026, 0, 29)).join(','), '2026-01-29,2026-01-30,2026-01-31,2026-02-01,2026-02-02,2026-02-03,2026-02-04')
assert.equal(formatted(new Date(2026, 11, 29)).join(','), '2026-12-29,2026-12-30,2026-12-31,2027-01-01,2027-01-02,2027-01-03,2027-01-04')
const original = new Date(2026, 11, 29)
common.weekDate(original)
assert.equal(original.getDate(), 29)
const source = fs.readFileSync(path.join(root, 'pages/vaccine/xinguan-vaccine/xinguan-vaccine.vue'), 'utf8')
const script = source.match(/<script>([\s\S]*?)<\/script>/)[1].replace(/^\s*import common[^\n]*\n/m, '').replace('export default', 'module.exports =')
const calls = []
const component = vm.runInNewContext(script, { module: { exports: {} }, common, Date: ClockDate, uni: { navigateTo() {} } })
const page = { ...component.data(), $u: { api: { addXinguan: async body => { calls.push(body); return { code: 200 } } } } }
for (const [name, method] of Object.entries(component.methods)) page[name] = method.bind(page)
component.onLoad.call(page)
assert.equal(page.week.length, 7)
assert.equal(new Set(page.week.map(day => day.date)).size, 7)
assert.equal(page.vaccine.time, '2026-12-29')
assert.equal(page.vaccine.week, '星期二')
page.chooseDate(6)
assert.equal(page.vaccine.time, '2027-01-04')
assert.equal(page.vaccine.week, '星期一')
const capacities = JSON.stringify(page.lasting)
page.ChooseTime('1-0', '下午时段', '12:15', '14:00', 0)
assert.equal(JSON.stringify(page.lasting), capacities)
page.vaccine.phone = '00000000002'
page.vaccine.id_card = '000000000000000002'
;(async () => {
  await page.Submit()
  assert.equal(calls[0].time, '2027-01-04')
  assert.equal(calls[0].timePeriod, '12:15-14:00')
  assert.equal(calls[0].phone, '00000000002')
  assert.equal(calls[0].idCard, '000000000000000002')
  const result = { checks: 6, result: 'passed', networkCalls: 0, submittedDate: calls[0].time, submittedTimePeriod: calls[0].timePeriod, coverage: ['跨月连续7日', '跨年连续7日', '不修改传入日期', '默认日期与星期一致', '时段选择不修改静态余量', '实际提交日期时段与字符串字段'] }
  fs.mkdirSync(path.join(root, 'logs'), { recursive: true })
  fs.writeFileSync(path.join(root, 'logs/vaccine-date-check.json'), JSON.stringify(result, null, 2) + '\n')
  console.log(JSON.stringify(result))
})().catch(error => { console.error(error); process.exitCode = 1 })
