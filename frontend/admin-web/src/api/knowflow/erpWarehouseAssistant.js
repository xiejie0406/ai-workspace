import { request } from '@/api/knowflow/index.js'

const unwrap = response => response.data

export const getWarehouseDashboard = () => {
  return request.get('/erp-ai/warehouse/dashboard').then(unwrap)
}

export const getWarehouseInventory = params => {
  return request.get('/erp-ai/warehouse/inventory', { params }).then(unwrap)
}

export const getInventoryBalance = balanceId => {
  return request.get(`/erp-ai/warehouse/inventory/balances/${balanceId}`).then(unwrap)
}

export const getAvailableQuantity = params => {
  return request.get('/erp-ai/warehouse/inventory/available-quantity', { params }).then(unwrap)
}

export const checkWarehouseAvailability = data => {
  return request.post('/erp-ai/warehouse/ai/availability-check', data).then(unwrap)
}

export const getWarehouseAnomalies = params => {
  return request.get('/erp-ai/warehouse/anomalies', { params }).then(unwrap)
}

export const getWarehouseReplenishmentSuggestions = () => {
  return request.get('/erp-ai/warehouse/replenishment-suggestions').then(unwrap)
}

export const getWarehouseTaskDrafts = () => {
  return request.get('/erp-ai/warehouse/task-drafts').then(unwrap)
}

export const chatWithWarehouseAssistant = data => {
  return request.post('/erp-ai/warehouse/ai/chat', data).then(unwrap)
}

export const recommendWarehousePicking = data => {
  return request.post('/erp-ai/warehouse/ai/picking-recommend', data).then(unwrap)
}

export const diagnoseWarehouseAnomaly = data => {
  return request.post('/erp-ai/warehouse/ai/anomaly-diagnose', data).then(unwrap)
}

export const createWarehouseTaskDraft = data => {
  return request.post('/erp-ai/warehouse/ai/task-drafts', data).then(unwrap)
}

export const getWarehouseTasks = params => {
  return request.get('/erp-ai/warehouse/tasks', { params }).then(unwrap)
}

export const getWarehouseTaskDetail = taskNo => {
  return request.get(`/erp-ai/warehouse/tasks/${taskNo}`).then(unwrap)
}

export const confirmWarehouseTaskDraft = (draftNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/task-drafts/${draftNo}/confirm`, data).then(unwrap)
}

export const startWarehouseTask = (taskNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/tasks/${taskNo}/start`, data).then(unwrap)
}

export const completeWarehouseTask = (taskNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/tasks/${taskNo}/complete`, data).then(unwrap)
}

export const cancelWarehouseTask = (taskNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/tasks/${taskNo}/cancel`, data).then(unwrap)
}

export const getInventoryTransactions = params => {
  return request.get('/erp-ai/warehouse/inventory-transactions', { params }).then(unwrap)
}

export const getInventoryBalanceTransactions = (balanceId, params = {}) => {
  return request.get(`/erp-ai/warehouse/inventory/balances/${balanceId}/transactions`, { params }).then(unwrap)
}

export const adjustInventoryBalance = (balanceId, data) => {
  return request.post(`/erp-ai/warehouse/inventory/balances/${balanceId}/adjust`, data).then(unwrap)
}

export const getInboundOrders = params => {
  return request.get('/erp-ai/warehouse/inbound-orders', { params }).then(unwrap)
}

export const createInboundOrder = data => {
  return request.post('/erp-ai/warehouse/inbound-orders', data).then(unwrap)
}

export const receiveInboundOrder = (inboundNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/inbound-orders/${inboundNo}/receive`, data).then(unwrap)
}

export const qualityCheckInboundOrder = (inboundNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/inbound-orders/${inboundNo}/quality-check`, data).then(unwrap)
}

export const recommendInboundPutaway = (inboundNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/inbound-orders/${inboundNo}/putaway-recommend`, data).then(unwrap)
}

export const getOutboundOrders = params => {
  return request.get('/erp-ai/warehouse/outbound-orders', { params }).then(unwrap)
}

export const createOutboundOrder = data => {
  return request.post('/erp-ai/warehouse/outbound-orders', data).then(unwrap)
}

export const checkOutboundOrderAvailability = (outboundNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/outbound-orders/${outboundNo}/availability-check`, data).then(unwrap)
}

export const allocateOutboundOrder = (outboundNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/outbound-orders/${outboundNo}/allocate`, data).then(unwrap)
}

export const recommendOutboundPicking = (outboundNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/outbound-orders/${outboundNo}/picking-recommend`, data).then(unwrap)
}

export const shipOutboundOrder = (outboundNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/outbound-orders/${outboundNo}/ship`, data).then(unwrap)
}

export const createInventoryAdjustment = data => {
  return request.post('/erp-ai/warehouse/inventory-adjustments', data).then(unwrap)
}

export const submitInventoryAdjustment = (adjustmentNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/inventory-adjustments/${adjustmentNo}/submit`, data).then(unwrap)
}

export const getWarehouseApprovals = params => {
  return request.get('/erp-ai/warehouse/approvals', { params }).then(unwrap)
}

export const decideWarehouseApproval = (approvalNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/approvals/${approvalNo}/decide`, data).then(unwrap)
}

export const runWarehouseAnomalyScan = data => {
  return request.post('/erp-ai/warehouse/anomaly-scans/run', data).then(unwrap)
}

export const getWarehouseAnomalyScans = params => {
  return request.get('/erp-ai/warehouse/anomaly-scans', { params }).then(unwrap)
}

export const closeWarehouseAnomaly = (anomalyNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/anomalies/${anomalyNo}/close`, data).then(unwrap)
}

export const getWarehouseAiActions = params => {
  return request.get('/erp-ai/warehouse/ai-actions', { params }).then(unwrap)
}

export const feedbackWarehouseAiAction = (actionNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/ai-actions/${actionNo}/feedback`, data).then(unwrap)
}

export const getWarehouseAiActionMetrics = () => {
  return request.get('/erp-ai/warehouse/ai-actions/metrics').then(unwrap)
}

export const getInventoryCountPlans = params => {
  return request.get('/erp-ai/warehouse/count-plans', { params }).then(unwrap)
}

export const createInventoryCountPlan = data => {
  return request.post('/erp-ai/warehouse/count-plans', data).then(unwrap)
}

export const publishInventoryCountPlan = (planNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/count-plans/${planNo}/publish`, data).then(unwrap)
}

export const getInventoryCountTasks = params => {
  return request.get('/erp-ai/warehouse/count-tasks', { params }).then(unwrap)
}

export const startInventoryCountTask = (taskNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/count-tasks/${taskNo}/start`, data).then(unwrap)
}

export const submitInventoryCountTask = (taskNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/count-tasks/${taskNo}/submit`, data).then(unwrap)
}

export const submitInventoryRecountTask = (taskNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/count-tasks/${taskNo}/recount`, data).then(unwrap)
}

export const analyzeInventoryCountVariance = (planNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/count-plans/${planNo}/variance/analyze`, data).then(unwrap)
}

export const createInventoryCountAdjustments = (planNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/count-plans/${planNo}/adjustments`, data).then(unwrap)
}

export const completeInventoryCountPlan = (planNo, data = {}) => {
  return request.post(`/erp-ai/warehouse/count-plans/${planNo}/complete`, data).then(unwrap)
}

export const getInventoryCountReport = planNo => {
  return request.get(`/erp-ai/warehouse/count-plans/${planNo}/report`).then(unwrap)
}

export const getInventoryCountReasons = () => {
  return request.get('/erp-ai/warehouse/count-reasons').then(unwrap)
}
