// 仅提供本机已构建 H5 与医疗 API 代理，不使用旧开发工具链的 WebSocket/HMR 服务。
const fs = require('node:fs')
const path = require('node:path')
const http = require('node:http')
const https = require('node:https')
const root = path.resolve(__dirname, '../dist/build/h5')
const backend = new URL(process.env.MEDICAL_BACKEND_URL || 'http://127.0.0.1:18103')
const port = Number(process.env.MEDICAL_H5_PORT || 18086)
if (!fs.existsSync(path.join(root, 'index.html'))) throw new Error('请先执行 npm run build:h5')
const types = { '.html': 'text/html; charset=utf-8', '.js': 'application/javascript; charset=utf-8', '.css': 'text/css; charset=utf-8', '.json': 'application/json; charset=utf-8', '.png': 'image/png', '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg', '.gif': 'image/gif', '.svg': 'image/svg+xml', '.woff': 'font/woff', '.woff2': 'font/woff2', '.ttf': 'font/ttf' }
const server = http.createServer((request, response) => {
  const peer = request.socket.remoteAddress
  const loopback = ['127.0.0.1', '::1', '::ffff:127.0.0.1'].includes(peer)
  if (!loopback) { response.writeHead(403); response.end('Loopback only'); return }
  let pathname
  try { pathname = decodeURIComponent(new URL(request.url, 'http://127.0.0.1').pathname) }
  catch { response.writeHead(400); response.end('Invalid URL'); return }
  if (pathname.startsWith('/api/')) {
    const client = backend.protocol === 'https:' ? https : http
    const targetPath = request.url.slice(4)
    const requestHeaders = { ...request.headers, host: backend.host }
    // 此预览服务只监听 loopback；后端本机调试辅助仍由其原有 guard 判定，不注入或伪造转发身份。
    for (const header of ['forwarded', 'x-forwarded-for', 'x-real-ip']) delete requestHeaders[header]
    const proxy = client.request({ protocol: backend.protocol, hostname: backend.hostname, port: backend.port, path: targetPath, method: request.method, headers: requestHeaders }, upstream => {
      const headers = { ...upstream.headers, 'cache-control': 'no-store' }
      delete headers.connection
      response.writeHead(upstream.statusCode, headers)
      upstream.pipe(response)
    })
    proxy.setTimeout(30000, () => proxy.destroy(new Error('Backend timeout')))
    proxy.on('error', () => { if (!response.headersSent) response.writeHead(502, { 'content-type': 'application/json; charset=utf-8' }); response.end(JSON.stringify({ code: 502, msg: '医疗后端暂不可用，请核对本机通道' })) })
    request.pipe(proxy)
    return
  }
  if (!['GET', 'HEAD'].includes(request.method)) { response.writeHead(405); response.end(); return }
  const file = path.resolve(root, '.' + (pathname === '/' ? '/index.html' : pathname))
  if (file !== root && !file.startsWith(root + path.sep)) { response.writeHead(403); response.end(); return }
  fs.stat(file, (error, stat) => {
    if (error || !stat.isFile()) { response.writeHead(404); response.end('Not found'); return }
    response.writeHead(200, { 'content-type': types[path.extname(file).toLowerCase()] || 'application/octet-stream', 'content-length': stat.size, 'cache-control': 'no-cache', 'x-content-type-options': 'nosniff' })
    if (request.method === 'HEAD') response.end()
    else fs.createReadStream(file).pipe(response)
  })
})
server.on('error', error => { console.error(error.message); process.exitCode = 1 })
server.listen(port, '127.0.0.1', () => console.log('医疗 H5：http://127.0.0.1:' + port + '；API代理：' + backend.origin))
