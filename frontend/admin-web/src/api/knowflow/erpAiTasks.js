import { request } from '@/api/knowflow/index.js'

const unwrap = response => response.data

export const getErpAiTasks = params => {
  return request.get('/erp/ai-tasks', { params }).then(unwrap)
}

export const getErpAiTaskDetail = ({ taskType, taskId }) => {
  return request.get(`/erp/ai-tasks/${taskType}/${taskId}`).then(unwrap)
}

export const retryErpAiTask = ({ taskType, taskId }) => {
  return request.post(`/erp/ai-tasks/${taskType}/${taskId}/retry`).then(unwrap)
}

export const getErpAiTaskAuditLogs = params => {
  return request.get('/erp/ai-tasks/audit-logs', { params }).then(unwrap)
}
