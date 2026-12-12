// 最终医疗页面及API定向语法/本地导入检查，不运行服务，不请求数据。
const fs = require('node:fs')
const path = require('node:path')
const root = path.resolve(__dirname, '../..')
const admin = path.join(root, 'frontend/admin-web')
const { parse, compileScript, compileTemplate } = require(require.resolve('@vue/compiler-sfc', { paths: [admin] }))
const parser = require(require.resolve('@babel/parser', { paths: [admin] }))
const walk = dir => fs.readdirSync(dir, { withFileTypes: true }).flatMap(e => e.isDirectory() ? walk(path.join(dir, e.name)) : [path.join(dir, e.name)])
const errors = []
const pages = walk(path.join(admin, 'src/views/medical')).filter(p => p.endsWith('.vue'))
const apis = walk(path.join(admin, 'src/api/medical')).filter(p => p.endsWith('.js'))
let imports = 0
function checkImports(source, filename) {
  const ast = parser.parse(source, { sourceType: 'module', plugins: ['typescript'] })
  for (const item of ast.program.body) {
    if (item.type !== 'ImportDeclaration') continue
    const target = item.source.value
    if (!(target.startsWith('@/') || target.startsWith('.'))) continue
    const base = target.startsWith('@/') ? path.join(admin, 'src', target.slice(2)) : path.resolve(path.dirname(filename), target)
    const candidates = [base, ...['.js', '.ts', '.vue', '.json', '/index.js', '/index.ts'].map(e => base + e)]
    if (!candidates.some(p => fs.existsSync(p) && fs.statSync(p).isFile())) errors.push({ file: path.relative(root, filename), import: target, error: '本地导入缺失' })
    imports++
  }
}
for (const file of pages) {
  const result = parse(fs.readFileSync(file, 'utf8'), { filename: file })
  for (const e of result.errors) errors.push({ file: path.relative(root, file), error: String(e) })
  const d = result.descriptor
  try {
    if (d.script || d.scriptSetup) {
      compileScript(d, { id: file })
      checkImports((d.script?.content || '') + '\n' + (d.scriptSetup?.content || ''), file)
    }
    if (d.template) for (const e of compileTemplate({ source: d.template.content, filename: file, id: file }).errors) errors.push({ file: path.relative(root, file), error: String(e) })
  } catch (e) { errors.push({ file: path.relative(root, file), error: e.message }) }
}
for (const file of apis) {
  try { checkImports(fs.readFileSync(file, 'utf8'), file) } catch (e) { errors.push({ file: path.relative(root, file), error: e.message }) }
}
const result = { date: '2026-12-06', components: pages.length, apiFiles: apis.length, localImports: imports, errors,
  scope: '最终冻结代码的SFC/script/API语法与本地导入；不证明真实页面操作或Vue2/微信编译' }
const output = path.join(root, '文档/项目/智慧医疗项目/证据/管理端最终定向检查.json')
fs.writeFileSync(output, JSON.stringify(result, null, 2) + '\n')
console.log(JSON.stringify({ ...result, errors: errors.length }))
if (errors.length) process.exitCode = 1
