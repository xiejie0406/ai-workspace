import { readSse } from './stream'
import { request } from '@/api/knowflow/index.js'

const unwrap = response => response.data

export const getPlanningOrders = params => {
  return request.get('/erp/planning/orders', { params }).then(unwrap)
}

export const pushSalesDraftToPlanning = draftId => {
  return request.post(`/erp/planning/orders/from-sales-draft/${draftId}`).then(unwrap)
}

export const getManufacturingOverview = () => {
  return request.get('/erp/manufacturing/overview').then(unwrap)
}

export const createManufacturingBom = data => {
  return request.post('/erp/manufacturing/boms', data).then(unwrap)
}

export const updateManufacturingBom = (id, data) => {
  return request.put(`/erp/manufacturing/boms/${encodeURIComponent(id)}`, data).then(unwrap)
}

export const publishManufacturingBom = id => {
  return request.post(`/erp/manufacturing/boms/${encodeURIComponent(id)}/publish`).then(unwrap)
}

export const createManufacturingRouting = data => {
  return request.post('/erp/manufacturing/routings', data).then(unwrap)
}

export const updateManufacturingRouting = (id, data) => {
  return request.put(`/erp/manufacturing/routings/${encodeURIComponent(id)}`, data).then(unwrap)
}

export const createManufacturingResource = data => {
  return request.post('/erp/manufacturing/resources', data).then(unwrap)
}

export const updateManufacturingResource = (id, data) => {
  return request.put(`/erp/manufacturing/resources/${encodeURIComponent(id)}`, data).then(unwrap)
}

export const createManufacturingCalendar = data => {
  return request.post('/erp/manufacturing/calendars', data).then(unwrap)
}

export const updateManufacturingCalendar = (id, data) => {
  return request.put(`/erp/manufacturing/calendars/${encodeURIComponent(id)}`, data).then(unwrap)
}

export const checkPlanningReadiness = data => {
  return request.post('/erp/planning/readiness-check', data).then(unwrap)
}

export const generatePlanningPlan = data => {
  return request.post('/erp/planning/generate', data).then(unwrap)
}

export const getPlanningPlan = planId => {
  return request.get(`/erp/planning/plans/${planId}`).then(unwrap)
}

export const adjustPlanningPlan = (planId, data) => {
  return request.post(`/erp/planning/plans/${planId}/adjust`, data).then(unwrap)
}

export const movePlanningTask = (planId, taskId, data) => {
  return request.post(`/erp/planning/plans/${planId}/tasks/${taskId}/move`, data).then(unwrap)
}

export const getPlanningAdjustments = planId => {
  return request.get(`/erp/planning/plans/${planId}/adjustments`).then(unwrap)
}

export const undoPlanningAdjustment = planId => {
  return request.post(`/erp/planning/plans/${planId}/undo`).then(unwrap)
}

export const lockPlanningTask = (planId, data) => {
  return request.post(`/erp/planning/plans/${planId}/lock`, data).then(unwrap)
}

export const getPlanningVersions = planId => {
  return request.get(`/erp/planning/plans/${planId}/versions`).then(unwrap)
}

export const publishPlanningPlan = planId => {
  return request.post(`/erp/planning/plans/${planId}/publish`).then(unwrap)
}

export const getPlanningPublishDrafts = planId => {
  return request.get(`/erp/planning/plans/${planId}/publish-drafts`).then(unwrap)
}

export const getPlanningAiSuggestions = planId => {
  return request.get(`/erp/planning/plans/${planId}/ai/suggestions`).then(unwrap)
}

export const acceptPlanningAiSuggestion = (planId, id) => {
  return request.post(`/erp/planning/plans/${planId}/ai/suggestions/${id}/accept`).then(unwrap)
}

export const ignorePlanningAiSuggestion = (planId, id) => {
  return request.post(`/erp/planning/plans/${planId}/ai/suggestions/${id}/ignore`).then(unwrap)
}

export const streamPlanningAiChat = async (planId, message, onChunk, signal) => {
  await readSse(`/erp/planning/plans/${encodeURIComponent(planId)}/ai/chat/stream`, { message }, event => {
    if (event.type === 'message' && event.data !== '[DONE]') onChunk(event.data)
  }, signal)
}
