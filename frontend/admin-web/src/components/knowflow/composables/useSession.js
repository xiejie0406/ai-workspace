import { ref, computed, unref } from 'vue'
import {
  getAiSessions,
  createAiSession,
  renameAiSession,
  deleteAiSession
} from '@/api/knowflow/erpAiSession.js'

/**
 * 统一会话管理 composable
 *
 * @param {string} assistantType 助手类型（item/quote/planning/warehouse/finance）
 */
export function useSession(assistantType) {
  const sessions = ref([])
  const activeSessionId = ref(null)
  const loading = ref(false)
  const getAssistantType = () => unref(assistantType)

  const activeSession = computed(() =>
    sessions.value.find(s => s.id === activeSessionId.value) || null
  )

  /**
   * 加载会话列表
   */
  async function loadSessions() {
    loading.value = true
    try {
      sessions.value = await getAiSessions(getAssistantType())
      // 如果没有活跃会话且有会话列表，自动选中第一个
      if (!activeSessionId.value && sessions.value.length > 0) {
        activeSessionId.value = sessions.value[0].id
      }
    } finally {
      loading.value = false
    }
  }

  /**
   * 创建新会话
   */
  async function createSession() {
    loading.value = true
    try {
      const session = await createAiSession(getAssistantType(), '')
      sessions.value.unshift(session)
      activeSessionId.value = session.id
      return session
    } finally {
      loading.value = false
    }
  }

  /**
   * 重命名会话
   */
  async function renameSession(sessionId, newTitle) {
    const session = await renameAiSession(sessionId, newTitle)
    const idx = sessions.value.findIndex(s => s.id === sessionId)
    if (idx !== -1) {
      sessions.value[idx] = { ...sessions.value[idx], title: newTitle }
    }
    return session
  }

  /**
   * 删除会话
   */
  async function removeSession(sessionId) {
    await deleteAiSession(sessionId)
    sessions.value = sessions.value.filter(s => s.id !== sessionId)
    // 如果删除的是当前活跃会话，切换到第一个或清空
    if (activeSessionId.value === sessionId) {
      activeSessionId.value = sessions.value.length > 0 ? sessions.value[0].id : null
    }
  }

  /**
   * 选择会话
   */
  function selectSession(sessionId) {
    activeSessionId.value = sessionId
  }

  return {
    sessions,
    activeSessionId,
    activeSession,
    loading,
    loadSessions,
    createSession,
    renameSession,
    removeSession,
    selectSession
  }
}
