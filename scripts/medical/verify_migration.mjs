// 原医疗文件逐项追溯；仅检查本地文件，不执行SQL、HTTP或第三方服务。
import fs from 'node:fs'
import path from 'node:path'
import crypto from 'node:crypto'
import { fileURLToPath } from 'node:url'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..')
const evidence = path.join(root, '文档/项目/智慧医疗项目/证据')
const read = p => JSON.parse(fs.readFileSync(path.join(root, p), 'utf8'))
const norm = p => p.replaceAll('\\', '/')
const source = read('文档/项目/智慧医疗项目/证据/原始文件清单.json')
const backend = read('ruoyi-backend/ruoyi-medical/migration-source-map.json')
const admin = read('frontend/admin-web/src/views/medical/migration-source-map.json')
const mobile = read('miniapp/medical-mobile/migration-source-map.json')
const mapping = new Map()
for (const item of backend) {
  const target = norm(item.target)
  mapping.set(norm(item.source), { target: target.startsWith('src/') ? 'ruoyi-backend/ruoyi-medical/' + target : target,
    reason: item.reason || '医疗后端适配' })
}
for (const item of admin) mapping.set('medical-vue-v1/src/' + norm(item.source), { target: norm(item.target), reason: '若依Vue3业务页面/API适配，登录/权限/布局复用平台' })
for (const item of mobile.files) mapping.set('uview1.0上线/' + norm(item.source), { target: 'miniapp/medical-mobile/' + norm(item.target), reason: '独立患者uni-app工程；必要鉴权和平台差异兼容' })

const errors = [], rows = []
for (const item of source.files) {
  const copyPath = path.join(root, item.target)
  if (!fs.existsSync(copyPath)) errors.push({ source: item.source, error: '参考基线缺失' })
  else {
    const hash = crypto.createHash('sha256').update(fs.readFileSync(copyPath)).digest('hex')
    if (hash !== item.targetSha256) errors.push({ source: item.source, error: '参考基线哈希不一致' })
  }
  const active = mapping.get(item.source)
  if (active && !fs.existsSync(path.join(root, active.target))) errors.push({ source: item.source, target: active.target, error: '映射目标缺失' })
  const isActive = !!active && !active.target.startsWith('参考项目/')
  rows.push({ source: item.source, sourceSha256: item.sourceSha256, baseline: item.target,
    baselineStatus: item.status, target: active?.target || item.target,
    category: isActive ? '活跃工程已迁入' : '原实现保全或平台替代',
    reason: active?.reason || '原说明、原型、框架、构建模板或资源完整保全；活跃若依工程只使用明确适配项',
    note: '文件存在与哈希检查不代表真实业务通过' })
}
const sources = new Set(source.files.map(x => x.source))
for (const key of mapping.keys()) if (!sources.has(key)) errors.push({ source: key, error: '端映射无来源清单条目' })

const menu = fs.readFileSync(path.join(root, 'ruoyi-backend/sql/ruoyi-medical-menu.sql'), 'utf8')
const components = [...menu.matchAll(/'(medical\/[^']+)'/g)].map(m => m[1])
for (const component of components) if (!fs.existsSync(path.join(root, 'frontend/admin-web/src/views', component + '.vue'))) errors.push({ component, error: '菜单组件缺失' })
const parent = fs.readFileSync(path.join(root, 'ruoyi-backend/pom.xml'), 'utf8')
const adminPom = fs.readFileSync(path.join(root, 'ruoyi-backend/ruoyi-admin/pom.xml'), 'utf8')
if (!parent.includes('<module>ruoyi-medical</module>') || !adminPom.includes('<artifactId>ruoyi-medical</artifactId>')) errors.push({ error: 'Maven聚合/admin依赖未接入' })

const summary = { date: '2026-12-06', sourceFiles: rows.length, activeSourceMappings: rows.filter(x => x.category === '活跃工程已迁入').length,
  preservedOrReplaced: rows.filter(x => x.category !== '活跃工程已迁入').length, backendMappings: backend.length,
  adminMappings: admin.length, mobileMappings: mobile.files.length, menuComponents: components.length, errors }
fs.mkdirSync(evidence, { recursive: true })
fs.writeFileSync(path.join(evidence, '代码迁移映射.json'), JSON.stringify({ summary, files: rows }, null, 2) + '\n')
fs.writeFileSync(path.join(evidence, '代码完整性检查.json'), JSON.stringify(summary, null, 2) + '\n')
console.log(JSON.stringify({ ...summary, errors: errors.length }))
if (errors.length) process.exitCode = 1
