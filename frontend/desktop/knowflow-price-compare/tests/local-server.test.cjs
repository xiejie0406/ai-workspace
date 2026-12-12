const test = require('node:test')
const assert = require('node:assert/strict')
const { once } = require('node:events')
const { createControlServer } = require('../src/localServer')

test('本地代理拒绝未配置token和外部监听地址', () => {
  assert.throws(() => createControlServer({}, { host: '127.0.0.1', port: 0 }))
  assert.throws(() => createControlServer({}, { host: '0.0.0.0', port: 0, token: 'test-token-only-123456' }))
})

test('认证失败时不调用比价工具，授权后保留业务协议', async () => {
  let comparisons = 0
  const token = 'test-token-only-123456'
  const server = createControlServer({ health: async () => ({ ok: true }), compare: async () => { comparisons++; return { ok: true } } }, { host: '127.0.0.1', port: 0, token })
  await once(server, 'listening')
  const url = `http://127.0.0.1:${server.address().port}/api/compare`
  try {
    const denied = await fetch(url, { method: 'POST', body: '{}' })
    assert.equal(denied.status, 401)
    assert.equal(comparisons, 0)
    const accepted = await fetch(url, { method: 'POST', headers: { 'x-agent-token': token }, body: '{}' })
    assert.equal(accepted.status, 200)
    assert.equal(comparisons, 1)
  } finally {
    server.closeAllConnections()
    await new Promise(resolve => server.close(resolve))
  }
})
