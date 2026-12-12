const test = require('node:test')
const assert = require('node:assert/strict')
const { readConfig, isExternalUrl } = require('../electron/platform-config')

test('桌面使用若依地址且不启动独立后端', () => {
  assert.equal(readConfig().webUrl, 'http://127.0.0.1:5173/knowflow/index')
  assert.equal(readConfig({ KNOWFLOW_WEB_URL: 'https://erp.example.com/knowflow/index' }).webUrl, 'https://erp.example.com/knowflow/index')
  assert.equal(readConfig({}, { webUrl: 'http://localhost:5173/knowflow/index' }).webUrl, 'http://localhost:5173/knowflow/index')
})

test('拒绝非本机明文地址和危险协议', () => {
  for (const webUrl of ['file:///private/index.html', 'javascript:alert(1)', 'http://erp.example.com', 'https://user:password@example.com']) {
    assert.throws(() => readConfig({ KNOWFLOW_WEB_URL: webUrl }))
  }
  assert.equal(isExternalUrl('https://example.com'), true)
  assert.equal(isExternalUrl('file:///private'), false)
  assert.equal(isExternalUrl('shell:AppsFolder'), false)
})
