import { request } from '@/api/knowflow/index.js'

const unwrap = response => response.data

/**
 * 查询会话列表
 */
export const getAiSessions = assistantType => {
  return request.get('/erp-ai/sessions', { params: { assistantType } }).then(unwrap)
}

/**
 * 创建新会话
 */
export const createAiSession = (assistantType, title) => {
  return request.post('/erp-ai/sessions', { assistantType, title }).then(unwrap)
}

/**
 * 重命名会话
 */
export const renameAiSession = (sessionId, title) => {
  return request.put(`/erp-ai/sessions/${sessionId}`, { title }).then(unwrap)
}

/**
 * 删除会话
 */
export const deleteAiSession = sessionId => {
  return request.delete(`/erp-ai/sessions/${sessionId}`).then(unwrap)
}

/**
 * 查询会话消息列表
 */
export const getAiMessages = sessionId => {
  return request.get(`/erp-ai/sessions/${sessionId}/messages`).then(unwrap)
}

/**
 * 保存消息到会话
 */
export const saveAiMessage = (sessionId, { role, content, businessPayload }) => {
  return request.post(`/erp-ai/sessions/${sessionId}/messages`, {
    role,
    content,
    businessPayload
  }).then(unwrap)
}
