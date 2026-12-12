import store from '../store/index.js'
import { runtime } from './runtime.js'

let task = null
let ready = false
let stopped = true
let retry = 0
let retryTimer = null
let heartbeatTimer = null
let params = {}
const pending = []
const acknowledgements = new Map()
const MAX_PENDING = 100
const MAX_RETRIES = 5

function rejectPending(message) {
  pending.splice(0).forEach(item => item.reject(new Error(message)))
  for (const item of acknowledgements.values()) {
    clearTimeout(item.timer)
    item.reject(new Error(message))
  }
  acknowledgements.clear()
}
function rawSend(message) {
  return new Promise((resolve, reject) => {
    if (!task || !ready) { reject(new Error('聊天连接未就绪')); return }
    task.send({ data: JSON.stringify(message), success: resolve, fail: reject })
  })
}
function scheduleReconnect() {
  ready = false
  clearInterval(heartbeatTimer)
  if (stopped || retryTimer) return
  if (retry >= MAX_RETRIES) {
    rejectPending('聊天连接失败，请返回会话重试')
    uni.$emit('mixun:socket-error', { message: '连接失败，请重试' })
    return
  }
  retryTimer = setTimeout(() => {
    retryTimer = null
    retry += 1
    connectSocket(params)
  }, Math.min(1000 * 2 ** retry, 15000))
}

export function connectSocket(args) {
  const token = uni.getStorageSync('token')
  if (!token) { rejectPending('请先登录'); return false }
  if (task) return true
  stopped = false
  params = { ...params, ...(args || {}) }
  const delimiter = runtime.socketUrl.includes('?') ? '&' : '?'
  task = uni.connectSocket({
    // H5 WebSocket 无自定义请求头，后端同时支持查询参数；严禁记录完整 URL。
    url: `${runtime.socketUrl}${delimiter}token=${encodeURIComponent(token)}`,
    header: { Authorization: `Bearer ${token}`, 'X-App-Token': token },
    fail: () => { task = null; scheduleReconnect() }
  })
  const socket = task
  socket.onOpen(() => {
    if (task !== socket) return
    ready = true
    retry = 0
    heart(params)
    pending.splice(0).forEach(item => rawSend(item.message).then(item.resolve, item.reject))
  })
  socket.onMessage(async event => {
    if (task !== socket) return
    try {
      const message = JSON.parse(event.data)
      if (message.type === 'ack') {
        const waiting = acknowledgements.get(String(message.msgId))
        if (waiting) {
          clearTimeout(waiting.timer)
          acknowledgements.delete(String(message.msgId))
          waiting.resolve(message)
        }
        return
      }
      if (['heartbeat', 'pong'].includes(message.type)) return
      if (message.type === 'error') {
        const waiting = acknowledgements.get(String(message.msgId))
        if (waiting) {
          clearTimeout(waiting.timer)
          acknowledgements.delete(String(message.msgId))
          waiting.reject(new Error(message.message || message.msg || '消息发送失败'))
        }
        uni.$emit('mixun:socket-error', { message: message.message || message.msg || '消息发送失败' })
        return
      }
      if (!message.msgType) return
      const cacheKey = `mixun:delivery-ids:${uni.getStorageSync('uid')}`
      const seen = uni.getStorageSync(cacheKey) || []
      if (message.deliveryId && seen.includes(message.deliveryId)) {
        await rawSend({ type: 'ack', deliveryId: message.deliveryId })
        return
      }
      if (message.msgType === 2 && message.msgContent && !/^(data:|https?:|wxfile:|blob:)/.test(message.msgContent)) {
        message.msgContent = 'data:image/png;base64,' + message.msgContent
      }
      await store.dispatch('chatMsg/updatePrivateMsgsTotal', message)
      await store.dispatch('chatMsg/updateCacheMsgs', message)
      if (message.deliveryId) {
        uni.setStorageSync(cacheKey, [...seen.slice(-499), message.deliveryId])
        // 这是收妥确认；已读仍沿用独立 readMsg 业务接口。
        await rawSend({ type: 'ack', deliveryId: message.deliveryId })
      }
    } catch (_) {
      // 缓存失败不发 ACK，让服务端保持未投递状态；不输出正文或凭据。
      uni.$emit('mixun:socket-error', { message: '消息接收失败，连接恢复后重试' })
    }
  })
  socket.onError(() => { if (task !== socket) return; task = null; scheduleReconnect() })
  socket.onClose(() => { if (task !== socket) return; task = null; scheduleReconnect() })
  return true
}

export function close() {
  stopped = true
  ready = false
  clearInterval(heartbeatTimer)
  clearTimeout(retryTimer)
  retryTimer = null
  const current = task
  task = null
  if (current) current.close()
  rejectPending('聊天连接已关闭')
}
export function reconnect() {
  close()
  retry = 0
  return connectSocket(params)
}
export function heart(args) {
  params = { ...params, ...(args || {}) }
  clearInterval(heartbeatTimer)
  const beat = () => rawSend({ ...params, type: 'heartbeat', uid: uni.getStorageSync('uid') || 0 }).catch(() => {})
  beat()
  heartbeatTimer = setInterval(beat, 30000)
}
export function sendMsg(message) {
  if (!uni.getStorageSync('token')) return Promise.reject(new Error('请先登录'))
  if (pending.length >= MAX_PENDING) return Promise.reject(new Error('待发送消息过多，请稍后重试'))
  const msgId = String(message.msgId || `${Date.now()}-${Math.random().toString(16).slice(2)}`)
  if (acknowledgements.has(msgId)) return Promise.reject(new Error('该消息正在发送，请等待'))
  const request = { ...message, msgId }
  return new Promise((resolve, reject) => {
    const timer = setTimeout(() => {
      acknowledgements.delete(msgId)
      const index = pending.findIndex(item => item.message.msgId === msgId)
      if (index >= 0) pending.splice(index, 1)
      reject(new Error('未收到服务端发送确认，请核对消息记录后重试'))
    }, 30000)
    acknowledgements.set(msgId, { resolve, reject, timer })
    const fail = error => {
      clearTimeout(timer)
      acknowledgements.delete(msgId)
      reject(error)
    }
    // WebSocket.send 成功仅代表交给网络；业务成功必须等待服务端事务提交 ACK。
    if (ready) rawSend(request).catch(fail)
    else {
      pending.push({ message: request, resolve: () => {}, reject: fail })
      connectSocket()
    }
  })
}
