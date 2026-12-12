const path = require('node:path')
const { spawnSync } = require('node:child_process')
const root = path.resolve(__dirname, '..')
const [mode = 'build', platform = 'h5'] = process.argv.slice(2)
if (!['build', 'dev'].includes(mode) || !['h5', 'mp-weixin'].includes(platform)) throw new Error('不支持的本地构建目标')
const binary = path.join(root, 'node_modules/@dcloudio/vite-plugin-uni/bin/uni.js')
const args = [...(mode === 'build' ? ['build'] : []), '-p', platform]
if (mode === 'dev' && platform === 'h5') args.push('--port', '9096')
// uni 的静态资源 watcher 需要绝对输入目录；相对路径会漏拷动态表情等资源。
const result = spawnSync(process.execPath, [binary, ...args], {
  cwd: root, env: { ...process.env, UNI_INPUT_DIR: root }, stdio: 'inherit', windowsHide: true
})
if (result.error) throw result.error
process.exitCode = result.status ?? 1
