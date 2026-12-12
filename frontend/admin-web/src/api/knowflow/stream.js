import { getToken } from '@/utils/auth'
import { ElMessage } from 'element-plus'

export const modulePath = path => path.startsWith('/knowflow/') ? path : `/knowflow${path}`
export const streamUrl = (path, params = {}) => {
  const base = String(import.meta.env.VITE_APP_BASE_API || '').replace(/\/$/, '')
  const query = new URLSearchParams(Object.entries(params).filter(([, value]) => value != null)).toString()
  return `${base}${modulePath(path)}${query ? `?${query}` : ''}`
}

// 处理跨块CRLF、多行data、自定义事件及EOF；凭据只放认证头。
export async function readSse(path, params, onEvent, signal, onOpen) {
  const token = getToken()
  if (!token) throw new Error('登录状态已过期，请重新登录')
  const response = await fetch(streamUrl(path, params), {
    headers: { Accept: 'text/event-stream', Authorization: `Bearer ${token}` }, signal
  })
  const type = response.headers.get('content-type') || ''
  if (!response.ok || !type.includes('text/event-stream')) {
    let message = `流式请求失败：${response.status}`
    if (type.includes('application/json')) {
      const body = await response.json()
      message = body.msg || body.message || body.error || message
    }
    if (response.status === 401) message = '登录状态已过期，请重新登录'
    ElMessage.error(message)
    throw new Error(message)
  }
  if (!response.body) throw new Error('当前浏览器不支持流式读取')
  onOpen?.()
  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  const dispatch = block => {
    let event = 'message'
    const data = []
    for (const line of block.split('\n')) {
      if (line.startsWith('event:')) event = line.slice(6).trim()
      if (line.startsWith('data:')) data.push(line.slice(5).replace(/^ /, ''))
    }
    if (data.length) onEvent({ type: event, data: data.join('\n') })
  }
  try {
    while (true) {
      const { value, done } = await reader.read()
      buffer += done ? decoder.decode() : decoder.decode(value, { stream: true })
      buffer = buffer.replace(/\r\n/g, '\n')
      let boundary
      while ((boundary = buffer.indexOf('\n\n')) !== -1) {
        dispatch(buffer.slice(0, boundary))
        buffer = buffer.slice(boundary + 2)
      }
      if (done) break
    }
    if (buffer.trim()) dispatch(buffer)
  } finally {
    await reader.cancel().catch(() => {})
    reader.releaseLock()
  }
}

// 兼容原页面事件接口，底层是可取消的fetch而非无认证EventSource。
export function connectSSE(path, params, onMessage, onError) {
  const controller = new AbortController()
  const listeners = new Map()
  let closed = false
  const source = {
    readyState: 0, onmessage: null, onerror: null, onopen: null,
    addEventListener(type, listener) { listeners.set(type, [...(listeners.get(type) || []), listener]) },
    close() { closed = true; source.readyState = 2; controller.abort() }
  }
  queueMicrotask(async () => {
    try {
      await readSse(path, params, event => {
        if (closed) return
        if (event.type === 'message') { source.onmessage?.(event); onMessage?.(event.data) }
        for (const listener of listeners.get(event.type) || []) listener(event)
      }, controller.signal, () => {
        if (!closed) { source.readyState = 1; source.onopen?.() }
      })
      if (!closed) {
        source.onmessage?.({ type: 'message', data: '[DONE]' })
        onMessage?.('[DONE]')
        for (const listener of listeners.get('complete') || []) listener({ type: 'complete', data: '' })
      }
    } catch (error) {
      if (!closed && error.name !== 'AbortError') { source.onerror?.(error); onError?.(error) }
    } finally { source.readyState = 2 }
  })
  return source
}
