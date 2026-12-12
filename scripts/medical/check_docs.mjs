// 定向核对本轮文档与入口链接；全库检查器结果另行记录。
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..')
const project = path.join(root, '文档/项目/智慧医疗项目')
const walk = p => fs.readdirSync(p, { withFileTypes: true }).flatMap(e => e.isDirectory() ? walk(path.join(p, e.name)) : [path.join(p, e.name)])
const files = walk(project).filter(f => f.endsWith('.md'))
files.push(path.join(root, 'ruoyi-backend/ruoyi-medical/README.md'), path.join(root, '参考项目/智慧医疗原始工程/README.md'))
const indexFiles = ['README.md', '文档/README.md', '文档/项目/README.md'].map(f => path.join(root, f))
const errors = []; let checked = 0
for (const file of [...files, ...indexFiles]) {
  const content = fs.readFileSync(file, 'utf8')
  for (const match of content.matchAll(/!?\[[^\]]*\]\(([^)]+)\)/g)) {
    let target = match[1].trim().replace(/^<|>$/g, '').split('#')[0]
    if (!target || /^(?:https?:|mailto:|data:|javascript:|[A-Za-z]:[\/\\])/.test(target)) continue
    if (indexFiles.includes(file) && !target.includes('智慧医疗')) continue
    target = decodeURIComponent(target)
    const resolved = path.resolve(path.dirname(file), target)
    checked++
    if (!fs.existsSync(resolved)) errors.push({ file: path.relative(root, file), target, error: '本地链接缺失' })
  }
}
const result = { date: '2026-12-06', projectDocuments: files.length, indexFiles: indexFiles.length, checkedLinks: checked, errors,
  scope: '本项目正文、独立复核、后端/保全说明及相关索引的医疗入口；不代表全库检查通过' }
fs.writeFileSync(path.join(project, '证据/文档定向检查.json'), JSON.stringify(result, null, 2) + '\n')
console.log(JSON.stringify({ ...result, errors: errors.length }))
if (errors.length) process.exitCode = 1
