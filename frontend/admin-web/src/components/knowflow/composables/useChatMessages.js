import { ref, watch } from 'vue'
import { getAiMessages, saveAiMessage } from '@/api/knowflow/erpAiSession.js'

/**
 * 统一聊天消息管理 composable
 *
 * @param {import('vue').Ref} sessionId 当前会话 ID
 * @param {object} options 配置项
 * @param {function} options.onSend 用户消息发送后的回调（各助手自定义聊天逻辑）
 */
export function useChatMessages(sessionId, options = {}) {
  const messages = ref([])
  const loading = ref(false)

  /**
   * 加载指定会话的历史消息
   */
  async function loadMessages() {
    if (!sessionId.value) {
      messages.value = []
      return
    }
    loading.value = true
    try {
      const list = await getAiMessages(sessionId.value)
      messages.value = list.map(m => ({
        id: m.id,
        role: m.role,
        content: m.content,
        businessPayload: parsePayload(m.businessPayload),
        createdAt: m.createdAt
      }))
    } finally {
      loading.value = false
    }
  }

  /**
   * 发送用户消息
   *
   * 保存用户消息到数据库，然后调用助手自定义的聊天逻辑。
   */
  async function sendMessage(text) {
    if (!text.trim() || !sessionId.value) return

    // 保存用户消息到数据库
    const savedMsg = await saveAiMessage(sessionId.value, {
      role: 'user',
      content: text
    })

    // 添加到本地消息列表
    messages.value.push({
      id: savedMsg.id,
      role: 'user',
      content: text,
      businessPayload: null,
      createdAt: savedMsg.createdAt
    })

    // 调用助手自定义的聊天处理逻辑
    if (options.onSend) {
      await options.onSend(text, messages.value)
    }

    // 滚动到底部
    scrollToBottom()
  }

  /**
   * 将 AI 回复添加到消息列表并保存到数据库
   */
  async function addAssistantMessage(content, businessPayload = null) {
    if (!sessionId.value) return

    const savedMsg = await saveAiMessage(sessionId.value, {
      role: 'assistant',
      content,
      businessPayload
    })

    messages.value.push({
      id: savedMsg.id,
      role: 'assistant',
      content,
      businessPayload: parsePayload(businessPayload),
      createdAt: savedMsg.createdAt
    })

    scrollToBottom()
    return savedMsg
  }

  /**
   * 清空本地消息（不删除数据库）
   */
  function clearLocalMessages() {
    messages.value = []
  }

  /**
   * 解析 JSON 业务载荷
   */
  function parsePayload(payload) {
    if (!payload) return null
    if (typeof payload === 'object') return payload
    try {
      return JSON.parse(payload)
    } catch {
      return null
    }
  }

  /**
   * 滚动聊天到底部
   */
  function scrollToBottom() {
    requestAnimationFrame(() => {
      const container = document.querySelector('.chat-messages')
      if (container) {
        container.scrollTop = container.scrollHeight
      }
    })
  }

  // 监听会话切换，自动加载消息
  watch(sessionId, () => {
    loadMessages()
  })

  return {
    messages,
    loading,
    loadMessages,
    sendMessage,
    addAssistantMessage,
    clearLocalMessages
  }
}
