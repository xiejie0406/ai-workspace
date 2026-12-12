import { request } from '@/api/knowflow/index.js'

const unwrap = response => response.data

/**
 * ERP AI 助手统一聊天接口
 * @param {{ module: string, message: string, taskId?: number, quoteId?: number, planId?: string, history?: Array, extra?: object }} data
 * @returns {Promise<{replyText: string, actions: Array, needsConfirm: boolean, overview: object}>}
 */
export const erpAiChat = data => {
  return request.post('/erp-ai/chat', data).then(unwrap)
}
