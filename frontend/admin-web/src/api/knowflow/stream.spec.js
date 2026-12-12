import { afterEach, describe, expect, it, vi } from 'vitest'
import { modulePath, readSse, connectSSE } from './stream'
vi.mock('@/utils/auth', () => ({ getToken: () => 'test-token' }))
vi.mock('element-plus', () => ({ ElMessage: { error: vi.fn() } }))
afterEach(() => vi.unstubAllGlobals())
const fakeResponse = chunks => ({
  ok: true, status: 200, headers: new Headers({ 'content-type': 'text/event-stream' }),
  body: new ReadableStream({ start(controller) {
    for (const text of chunks) controller.enqueue(new TextEncoder().encode(text))
    controller.close()
  } })
})
describe('KnowFlow 流式接入边界', () => {
  it('保留业务前缀且只在Authorization头携带认证', async () => {
    const fetcher = vi.fn().mockResolvedValue(fakeResponse(['data: 一\r', '\ndata: 二\r\n\r\n', 'event: complete\ndata: ok']))
    vi.stubGlobal('fetch', fetcher)
    const events = []
    await readSse('/ai/chat', { message: '内容' }, event => events.push(event))
    const [url, options] = fetcher.mock.calls[0]
    expect(url).toContain('/knowflow/ai/chat?message=')
    expect(url).not.toContain('test-token')
    expect(options.headers.Authorization).toBe('Bearer test-token')
    expect(events).toEqual([{ type: 'message', data: '一\n二' }, { type: 'complete', data: 'ok' }])
    expect(modulePath('/knowflow/kb')).toBe('/knowflow/kb')
  })
  it('拒绝HTTP200的会话错误JSON，不能作为对话文字显示', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok:true, status:200, headers:new Headers({'content-type':'application/json'}), json:async()=>({code:401,msg:'会话过期'}) }))
    await expect(readSse('/ai/chat', {}, vi.fn())).rejects.toThrow('会话过期')
  })
  it('只有HTTP及SSE响应校验成功后才宣布连接打开', async () => {
    let release
    vi.stubGlobal('fetch', vi.fn(() => new Promise(resolve => { release = resolve })))
    const opened = vi.fn()
    const source = connectSSE('/ai/chat', {})
    source.onopen = opened
    await new Promise(resolve => setTimeout(resolve, 0))
    expect(source.readyState).toBe(0)
    expect(opened).not.toHaveBeenCalled()
    release(fakeResponse(['data: hello\n\n']))
    await new Promise(resolve => setTimeout(resolve, 0))
    expect(opened).toHaveBeenCalledTimes(1)
  })
  it('页面关闭会取消fetch，不误报连接异常', async () => {
    let signal
    vi.stubGlobal('fetch', vi.fn((url, options) => {
      signal = options.signal
      return new Promise((resolve, reject) => signal.addEventListener('abort', () => reject(new DOMException('取消', 'AbortError'))))
    }))
    const source = connectSSE('/ai/chat', {})
    const error = vi.fn()
    source.onerror = error
    await new Promise(resolve => setTimeout(resolve, 0))
    source.close()
    await new Promise(resolve => setTimeout(resolve, 0))
    expect(signal.aborted).toBe(true)
    expect(error).not.toHaveBeenCalled()
    expect(source.readyState).toBe(2)
  })
})
