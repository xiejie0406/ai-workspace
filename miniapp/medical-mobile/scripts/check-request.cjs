// 请求边界定向检查：替换 uni 网络接口，不连接任何真实服务。
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')

async function main() {
  const storage = new Map([['medicalToken', 'test-session']])
  const calls = []
  const notices = []
  globalThis.__medicalTestConfig = { serverBaseUrl: '/api', medicalPath: '/medical/app', timeout: 15000 }
  globalThis.uni = {
    getStorageSync: key => storage.get(key),
    removeStorageSync: key => storage.delete(key),
    showToast: notice => notices.push(notice.title),
    hideLoading: () => {},
    request: options => calls.push(options),
    uploadFile: options => calls.push(options)
  }
  const source = fs.readFileSync(path.join(__dirname, '../common/request.js'), 'utf8')
    .replace("import config from '@/config.js'", 'const config = globalThis.__medicalTestConfig')
  const module = await import('data:text/javascript;base64,' + Buffer.from(source).toString('base64'))

  const ok = module.medicalRequest('/me')
  const meCall = calls.at(-1)
  assert.equal(meCall.url, '/api/medical/app/me')
  assert.equal(meCall.header.Authorization, 'Bearer test-session')
  assert.equal(meCall.timeout, 15000)
  const payload = { code: 200, data: { id: 7 } }
  meCall.success({ statusCode: 200, data: payload })
  assert.equal(await ok, payload)

  const login = module.default({ url: '/login', method: 'POST', data: { username: 'test' }, auth: false })
  const loginCall = calls.at(-1)
  assert.equal(loginCall.url, '/api/login')
  assert.equal(loginCall.header.Authorization, undefined)
  loginCall.success({ statusCode: 200, data: { code: 200, token: 'test-token' } })
  assert.equal((await login).token, 'test-token')

  const denied = module.medicalRequest('/me')
  calls.at(-1).success({ statusCode: 403, data: { code: 403, msg: '尚未绑定医疗档案' } })
  await assert.rejects(denied, error => error.code === 403 && error.message === '尚未绑定医疗档案')
  assert.equal(storage.get('medicalToken'), 'test-session')

  storage.set('medicalUser', { id: 7 })
  storage.set('patientIds', [1])
  const expired = module.medicalRequest('/me')
  calls.at(-1).success({ statusCode: 200, data: { code: 401, msg: '登录过期' } })
  await assert.rejects(expired, error => error.code === 401)
  assert.equal(storage.size, 0)

  const offline = module.medicalRequest('/me')
  calls.at(-1).fail({ errMsg: 'request:fail' })
  await assert.rejects(offline, /无法连接当前若依服务/)

  storage.set('medicalToken', 'test-session')
  const upload = module.uploadMedicalImage('/tmp/test.png')
  const uploadCall = calls.at(-1)
  assert.equal(uploadCall.url, '/api/medical/app/uploads/image')
  assert.equal(uploadCall.name, 'file')
  assert.equal(uploadCall.header.Authorization, 'Bearer test-session')
  uploadCall.success({ statusCode: 200, data: JSON.stringify({ code: 200, data: '/medical/app/uploads/image/test' }) })
  assert.equal((await upload).data, '/medical/app/uploads/image/test')

  const refusedUpload = module.uploadMedicalImage('/tmp/test.png')
  calls.at(-1).success({ statusCode: 200, data: JSON.stringify({ code: 500, message: '文件类型不允许' }) })
  await assert.rejects(refusedUpload, /文件类型不允许/)

  const malformedUpload = module.uploadMedicalImage('/tmp/test.png')
  calls.at(-1).success({ statusCode: 200, data: '<html>error</html>' })
  await assert.rejects(malformedUpload, /图片上传失败/)

  const count = calls.length
  globalThis.__medicalTestConfig.serverBaseUrl = ''
  await assert.rejects(module.medicalRequest('/me'), /配置当前若依服务地址/)
  assert.equal(calls.length, count)
  globalThis.__medicalTestConfig.serverBaseUrl = '/api'
  await assert.rejects(module.default({ url: 'https://example.invalid/data' }), /站内路径/)
  assert.equal(calls.length, count)

  console.log(JSON.stringify({ checks: 10, result: 'passed', networkCalls: 0, notices: notices.length }))
}

main().catch(error => { console.error(error.message); process.exitCode = 1 })
