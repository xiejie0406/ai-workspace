import { getToken } from '@/utils/auth'
import type { ExecutionEvent } from './workflow'
/** Header 认证流：不在 URL 传播 token；只断开订阅，不冒充取消运行。 */
export async function executeWorkflowStream(id: number, inputData: string, onEvent: (event: ExecutionEvent) => void, onComplete: () => void, onError: (error: Error) => void) {
  const controller = new AbortController()
  const consume = async () => {
    let completed = false
    try {
      const response = await fetch(`${import.meta.env.VITE_APP_BASE_API || ''}/paiagent/workflows/${id}/execute/stream`, {
        method: 'POST', headers: { Authorization: `Bearer ${getToken()}`, 'Content-Type': 'application/json', Accept: 'text/event-stream' }, body: JSON.stringify({ inputData }), signal: controller.signal,
      })
      if (!response.ok || !response.headers.get('content-type')?.includes('text/event-stream')) throw new Error(`运行订阅失败 (${response.status})`)
      if (!response.body) throw new Error('浏览器不支持流式响应')
      const reader = response.body.getReader(), decoder = new TextDecoder()
      let buffer = ''
      const dispatch = (block: string) => {
        const lines = block.split('\n'), data = lines.filter(line => line.startsWith('data:')).map(line => line.slice(5).trimStart()).join('\n')
        if (!data) return
        const event = JSON.parse(data) as ExecutionEvent
        // EventSource 原协议以 SSE event 名分派；服务端 ERROR 可能包着完成 DTO。
        const frameType = lines.find(line => line.startsWith('event:'))?.slice(6).trim()
        event.eventType = frameType || event.eventType || 'message'
        onEvent(event)
        if (event.eventType === 'WORKFLOW_COMPLETE') completed = true
        if (event.eventType === 'ERROR') throw new Error(typeof event.data === 'string' && event.data.trim() ? event.data : event.message || '运行失败')
      }
      try {
        while (true) {
          const { done, value } = await reader.read()
          buffer = (buffer + decoder.decode(value, { stream: !done })).replace(/\r\n/g, '\n')
          let separator: number
          while ((separator = buffer.indexOf('\n\n')) >= 0) { dispatch(buffer.slice(0, separator)); buffer = buffer.slice(separator + 2) }
          if (done) { if (buffer.trim()) dispatch(buffer); break }
        }
      } finally { await reader.cancel().catch(() => {}); reader.releaseLock() }
      if (!completed) throw new Error('连接中断，请查询最近执行记录；不要直接重复运行')
      onComplete()
    } catch (error) { if (!controller.signal.aborted) onError(error instanceof Error ? error : new Error(String(error))) }
  }
  void consume()
  return { close: () => controller.abort() }
}
