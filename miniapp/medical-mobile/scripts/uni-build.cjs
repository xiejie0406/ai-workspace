// 复用 DCloud 官方 Vue 2 CLI，在项目根目录编译，不搬动原有源码目录。
const path = require('node:path')
const fs = require('node:fs')
const { spawn } = require('node:child_process')
const [platform = 'h5', mode = 'build', staging] = process.argv.slice(2)
if (!['h5', 'mp-weixin'].includes(platform) || !['build', 'dev'].includes(mode)) {
  throw new Error('用法：node scripts/uni-build.cjs <h5|mp-weixin> <build|dev>')
}
if (staging && (staging !== 'staging' || platform !== 'h5' || mode !== 'build')) throw new Error('staging 仅适用于 H5 生产构建')
const root = path.resolve(__dirname, '..')
const compilerNode = process.env.MEDICAL_NODE_BINARY || process.execPath
if (platform === 'mp-weixin' && Number(process.versions.node.split('.')[0]) >= 23 && !process.env.MEDICAL_NODE_BINARY) {
  throw new Error('Vue 2 小程序编译链需要 Node.js 20/22；请将 MEDICAL_NODE_BINARY 指向已安装的 Node.js 22 可执行文件。')
}
const output = path.join(root, 'dist', mode, platform + (staging ? '-staging' : ''))
if (!output.startsWith(path.join(root, 'dist') + path.sep)) throw new Error('构建输出越过项目 dist 边界')
if (mode === 'build') {
  // Windows开发者工具可能持有输出目录句柄；保留目录本身和工具的用户专属设置。
  fs.mkdirSync(output, { recursive: true })
  for (const entry of fs.readdirSync(output)) {
    if (entry === 'project.private.config.json') continue
    fs.rmSync(path.join(output, entry), { recursive: true, force: true, maxRetries: 3, retryDelay: 100 })
  }
}
const environment = {
  ...process.env,
  NODE_ENV: mode === 'build' ? 'production' : 'development',
  UNI_PLATFORM: platform,
  UNI_INPUT_DIR: root,
  UNI_OUTPUT_DIR: output
}
const command = mode === 'dev' && platform === 'h5' ? 'uni-serve' : 'uni-build'
const args = [require.resolve('@vue/cli-service/bin/vue-cli-service.js'), command]
if (mode === 'dev' && platform !== 'h5') args.push('--watch')
const child = spawn(compilerNode, args, { cwd: root, env: environment, stdio: 'inherit', windowsHide: true })
child.on('error', error => { console.error(error.message); process.exitCode = 1 })
child.on('exit', code => {
  const entry = path.join(output, platform === 'h5' ? 'index.html' : 'app.json')
  if (mode === 'build' && code === 0 && !fs.existsSync(entry)) {
    console.error('编译器未生成目标入口，不能把零退出码当作构建成功：' + entry)
    process.exitCode = 1
    return
  }
  process.exitCode = code === null ? 1 : code
})
