// 先复制新哈希资源，最后原子替换入口，避免本轮浏览器验收遇到构建清理窗口。
const fs = require('node:fs')
const path = require('node:path')
const root = path.resolve(__dirname, '..')
const source = path.join(root, 'dist/build/h5-staging')
const target = path.join(root, 'dist/build/h5')
if (!source.startsWith(path.join(root, 'dist') + path.sep) || !target.startsWith(path.join(root, 'dist') + path.sep)) throw new Error('预览产物越过 dist 边界')
if (!fs.existsSync(path.join(source, 'index.html'))) throw new Error('请先执行 npm run build:h5 -- staging')
const copy = (from, to) => {
  fs.mkdirSync(to, { recursive: true })
  for (const entry of fs.readdirSync(from, { withFileTypes: true })) {
    if (from === source && entry.name === 'index.html') continue
    const sourceFile = path.join(from, entry.name)
    const targetFile = path.join(to, entry.name)
    if (entry.isDirectory()) copy(sourceFile, targetFile)
    else fs.copyFileSync(sourceFile, targetFile)
  }
}
copy(source, target)
fs.copyFileSync(path.join(source, 'index.html'), path.join(target, 'index.html.next'))
fs.renameSync(path.join(target, 'index.html.next'), path.join(target, 'index.html'))
console.log('医疗 H5 预览产物已同步；保留浏览器可能仍在使用的旧哈希资源。')
