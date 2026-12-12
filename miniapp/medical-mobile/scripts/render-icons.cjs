// uni-app 官方 image 文档说明：小程序只支持网络 SVG；本地图标保留 SVG 并生成 PNG 衍生资产。
const fs = require('node:fs')
const path = require('node:path')
const crypto = require('node:crypto')
const { Resvg } = require('@resvg/resvg-js')
const root = path.resolve(__dirname, '..')
const walk = directory => fs.readdirSync(directory, { withFileTypes: true }).flatMap(entry => {
  const file = path.join(directory, entry.name)
  return entry.isDirectory() ? walk(file) : [file]
})
const hashes = []
for (const file of walk(path.join(root, 'static')).filter(file => file.endsWith('.svg'))) {
  const input = fs.readFileSync(file)
  const render = new Resvg(input, { fitTo: { mode: 'width', value: 256 }, font: { loadSystemFonts: false } }).render()
  const png = render.asPng()
  fs.writeFileSync(file + '.png', png)
  hashes.push({
    source: path.relative(root, file).replaceAll('\\', '/'),
    target: path.relative(root, file + '.png').replaceAll('\\', '/'),
    sourceSha256: crypto.createHash('sha256').update(input).digest('hex'),
    targetSha256: crypto.createHash('sha256').update(png).digest('hex'),
    width: render.width, height: render.height
  })
}
fs.writeFileSync(path.join(root, 'rendered-icons.json'), JSON.stringify({ renderer: '@resvg/resvg-js@2.6.2', icons: hashes }, null, 2) + '\n')
console.log(JSON.stringify({ renderedIcons: hashes.length, originalSvgPreserved: true }))
