const fs = require('node:fs')
const path = require('node:path')
const root = path.resolve(__dirname, '..')
const expectedPages = Array.from(fs.readFileSync(path.join(root, 'pages.json'), 'utf8').matchAll(/"path"\s*:\s*"([^"]+)"/g), match => match[1])
const output = name => path.join(root, 'dist/build', name)
const files = directory => fs.existsSync(directory) ? fs.readdirSync(directory, { withFileTypes: true }).flatMap(entry => entry.isDirectory() ? files(path.join(directory, entry.name)) : [path.join(directory, entry.name)]) : []
const failures = []
const check = (condition, message) => { if (!condition) failures.push(message) }
const h5 = output('h5')
const mp = output('mp-weixin')
check(fs.existsSync(path.join(h5, 'index.html')), '缺少 H5 入口')
check(fs.existsSync(path.join(mp, 'app.json')), '缺少微信小程序 app.json')
if (fs.existsSync(path.join(mp, 'project.config.json'))) {
  const project = JSON.parse(fs.readFileSync(path.join(mp, 'project.config.json'), 'utf8'))
  check(project.appid === 'wxf3a30d111879a5ae', '微信产物未使用已核实的原公共 AppID')
  check(project.setting && project.setting.urlCheck === true, '微信产物不应关闭域名检查')
} else check(false, '缺少微信项目配置')
let actualPages = []
if (fs.existsSync(path.join(mp, 'app.json'))) {
  const application = JSON.parse(fs.readFileSync(path.join(mp, 'app.json'), 'utf8'))
  actualPages = application.pages
  for (const item of application.tabBar.list) {
    for (const state of ['iconPath', 'selectedIconPath']) {
      const reference = item[state]
      check(/^\/static\/tabs\/.+\.png$/.test(reference), '微信tab图标未保留已验证的根绝对路径：' + reference)
      const relative = reference.replace(/^\/+/, '')
      const asset = path.join(mp, relative)
      check(fs.existsSync(asset), '微信tab图标缺失：' + reference)
      if (fs.existsSync(asset)) {
        const bytes = fs.readFileSync(asset)
        check(bytes.subarray(0, 8).equals(Buffer.from([137, 80, 78, 71, 13, 10, 26, 10])), '微信tab图标不是PNG：' + reference)
        check(bytes.equals(fs.readFileSync(path.join(root, relative))), '微信tab图标与原PNG不一致：' + reference)
      }
    }
  }
  for (const page of expectedPages) {
    check(actualPages.includes(page), '微信小程序漏编页面：' + page)
    for (const suffix of ['.js', '.json', '.wxml']) check(fs.existsSync(path.join(mp, page + suffix)), '微信小程序页面产物缺失：' + page + suffix)
  }
}
const h5Files = files(h5)
const h5Script = h5Files.filter(file => file.endsWith('.js')).map(file => fs.readFileSync(file, 'utf8')).join('\n')
for (const page of expectedPages) check(h5Script.includes(page), 'H5 路由未出现在产物中：' + page)
if (fs.existsSync(path.join(h5, 'index.html'))) {
  const html = fs.readFileSync(path.join(h5, 'index.html'), 'utf8')
  check(html.includes('智慧医疗'), 'H5 标题仍为默认模板')
  const styles = Array.from(html.matchAll(/<link\b[^>]*rel="stylesheet"[^>]*href="([^"]+)"/g), match => match[1])
  check(styles.some(href => /\/static\/index\.[a-f0-9]+\.css$/.test(href)), 'H5 HTML 未加载 uni-app 基础样式')
  for (const match of html.matchAll(/(?:src|href)="(\/static\/[^"?#]+)"/g)) check(fs.existsSync(path.join(h5, match[1])), 'H5 入口引用资源缺失：' + match[1])
}
const icons = JSON.parse(fs.readFileSync(path.join(root, 'rendered-icons.json'), 'utf8')).icons
for (const icon of icons) {
  check(fs.existsSync(path.join(h5, icon.target)), 'H5 PNG 图标未复制：' + icon.target)
  check(fs.existsSync(path.join(mp, icon.target)), '小程序 PNG 图标未复制：' + icon.target)
  check(fs.existsSync(path.join(root, icon.source)), '原 SVG 图标丢失：' + icon.source)
}
const mpFiles = files(mp)
for (const file of mpFiles.filter(file => file.endsWith('.wxml'))) {
  const wxml = fs.readFileSync(file, 'utf8')
  check(!/(?:src|iconPath)="\/?static\/[^"{}]+\.svg"/.test(wxml), '小程序仍引用不支持的本地 SVG：' + path.relative(mp, file))
}
const size = list => list.reduce((total, file) => total + fs.statSync(file).size, 0)
const result = { expectedPages: expectedPages.length, compiledMpPages: actualPages.length, preservedSvgIcons: icons.length, pngIconsPerPlatform: icons.length, h5Files: h5Files.length, h5Bytes: size(h5Files), mpFiles: mpFiles.length, mpBytes: size(mpFiles), failures }
fs.mkdirSync(path.join(root, 'logs'), { recursive: true })
fs.writeFileSync(path.join(root, 'logs/compiled-artifact-check.json'), JSON.stringify(result, null, 2) + '\n')
console.log(JSON.stringify(result, null, 2))
if (failures.length) process.exitCode = 1
