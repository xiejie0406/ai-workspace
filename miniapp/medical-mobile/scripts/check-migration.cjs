// 只读迁移检查。使用当前工作区已安装的解析器，不安装依赖、不请求服务。
const fs = require('node:fs')
const path = require('node:path')
const crypto = require('node:crypto')
const root = path.resolve(__dirname, '..')
const workspace = path.resolve(root, '../..')
const dependencyRoot = path.join(workspace, 'frontend/admin-web')
const parser = require(require.resolve('@babel/parser', { paths: [dependencyRoot] }))
const compiler = require(require.resolve('@vue/compiler-dom', { paths: [dependencyRoot] }))
const sfc = require(require.resolve('@vue/compiler-sfc', { paths: [dependencyRoot] }))
const failures = []
const check = (condition, message) => { if (!condition) failures.push(message) }
const walk = directory => fs.readdirSync(directory, { withFileTypes: true }).flatMap(entry => {
  const file = path.join(directory, entry.name)
  return entry.isDirectory() ? walk(file) : [file]
})
const jsonValue = node => {
  if (node.type === 'ObjectExpression') return Object.fromEntries(node.properties.map(property => [property.key.value || property.key.name, jsonValue(property.value)]))
  if (node.type === 'ArrayExpression') return node.elements.map(jsonValue)
  if (node.type === 'NullLiteral') return null
  if (['StringLiteral', 'NumericLiteral', 'BooleanLiteral'].includes(node.type)) return node.value
  throw new Error('配置中出现非 JSON 值：' + node.type)
}
const readJsonc = name => jsonValue(parser.parseExpression(fs.readFileSync(path.join(root, name), 'utf8')))
const pages = readJsonc('pages.json')
const manifest = readJsonc('manifest.json')
const sourceMap = JSON.parse(fs.readFileSync(path.join(root, 'migration-source-map.json'), 'utf8'))
check(sourceMap.files.length === sourceMap.sourceFileCount, '来源清单数量不一致')
for (const row of sourceMap.files) {
  const file = path.join(root, row.target)
  check(fs.existsSync(file), '来源文件缺失：' + row.target)
  if (fs.existsSync(file) && row.targetSha256) {
    const actual = crypto.createHash('sha256').update(fs.readFileSync(file)).digest('hex')
    check(actual === row.targetSha256, '目标文件已改变但映射未更新：' + row.target)
  }
}
for (const page of pages.pages) check(fs.existsSync(path.join(root, page.path + '.vue')), '注册页面缺失：' + page.path)
const routes = new Set(pages.pages.map(page => '/' + page.path))
for (const tab of pages.tabBar.list) check(routes.has('/' + tab.pagePath), '底部导航未注册：' + tab.pagePath)
check(manifest.vueVersion === '2', '患者端本轮必须保留 Vue 2 构建基线')
check(manifest['mp-weixin'].setting.urlCheck === true, '微信域名检查不能关闭')
check(manifest['mp-weixin'].appid === 'wxf3a30d111879a5ae', '小程序须复用已从原工程核实并获授权恢复的公共 AppID')
const businessFiles = ['pages', 'common', 'utils', 'components'].flatMap(name => walk(path.join(root, name)))
  .filter(file => /\.(js|vue)$/.test(file))
const apiSource = fs.readFileSync(path.join(root, 'common/http.api.js'), 'utf8')
const apiMethods = new Set(Array.from(apiSource.matchAll(/api\.(\w+)\s*=/g), match => match[1]))
let scriptCount = 0
let templateCount = 0
for (const file of businessFiles) {
  const relative = path.relative(root, file).replaceAll('\\', '/')
  const source = fs.readFileSync(file, 'utf8')
  const scripts = file.endsWith('.vue') ? Array.from(source.matchAll(/<script[^>]*>([\s\S]*?)<\/script>/g), match => match[1]) : [source]
  for (const script of scripts) {
    try { parser.parse(script, { sourceType: 'unambiguous', plugins: ['jsx'] }); scriptCount++ }
    catch (error) { failures.push(relative + ' 脚本语法：' + error.message) }
  }
  if (file.endsWith('.vue')) {
    const descriptor = sfc.parse(source).descriptor
    const template = descriptor.template
    if (template) {
      try {
        compiler.parse(template.content, { onError: error => failures.push(relative + ' 模板结构：' + error.message) })
        templateCount++
      } catch (error) { failures.push(relative + ' 模板结构：' + error.message) }
    }
  }
  for (const match of source.matchAll(/\$u\.api\.(\w+)/g)) check(apiMethods.has(match[1]), relative + ' 引用了未定义 API：' + match[1])
  check(!/\b(?:window|document)\s*\./.test(source), relative + ' 仍直接使用浏览器专属全局变量')
  check(!/https?:\/\/(?:139\.159\.135\.45|47\.115\.83\.135|192\.168\.|localhost:8085)/.test(source), relative + ' 仍引用旧业务服务器')
  check(!/eyJ[A-Za-z0-9_-]{15,}\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/.test(source), relative + ' 仍存在硬编码令牌')
  if (relative !== 'common/request.js') check(!/uni\.(?:request|uploadFile)\s*\(/.test(source), relative + ' 绕过医疗统一请求边界')
}
const result = {
  sourceFiles: sourceMap.files.length,
  registeredPages: pages.pages.length,
  apiMethods: apiMethods.size,
  parsedScripts: scriptCount,
  parsedTemplates: templateCount,
  failures
}
console.log(JSON.stringify(result, null, 2))
if (failures.length) process.exitCode = 1
