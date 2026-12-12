import { request } from '@/api/knowflow/index.js'

const unwrap = response => response.data
const unwrapAction = response => response.data?.overview || response.data

export const getPurchaseDemoTask = () => {
  return request.get('/erp-ai/purchase/tasks/demo').then(unwrap)
}

export const getPurchaseTask = taskId => {
  return request.get(`/erp-ai/purchase/tasks/${encodeURIComponent(taskId)}`).then(unwrap)
}

export const parsePurchaseDemand = data => {
  return request.post('/erp-ai/purchase/parse', data).then(unwrap)
}

export const uploadPurchaseFile = ({ taskId, file }) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post(`/erp-ai/purchase/tasks/${encodeURIComponent(taskId)}/files`, formData).then(unwrapAction)
}

export const confirmPurchaseLineMatch = ({ taskId, lineId }) => {
  return request.post(`/erp-ai/purchase/tasks/${encodeURIComponent(taskId)}/lines/${lineId}/match`).then(unwrapAction)
}

export const sendPurchaseInquiry = ({ taskId, lineId }) => {
  return request.post(`/erp-ai/purchase/tasks/${encodeURIComponent(taskId)}/lines/${lineId}/inquiry`).then(unwrapAction)
}

export const selectPurchaseSupplierOffer = ({ taskId, offerId }) => {
  return request.post(`/erp-ai/purchase/tasks/${encodeURIComponent(taskId)}/offers/${encodeURIComponent(offerId)}/select`).then(unwrapAction)
}

export const runPurchasePlatformCompare = taskId => {
  return request.post(`/erp-ai/purchase/tasks/${encodeURIComponent(taskId)}/compare`).then(unwrapAction)
}

export const selectPurchasePlatformOffer = ({ taskId, offerId }) => {
  return request.post(`/erp-ai/purchase/tasks/${encodeURIComponent(taskId)}/platform-offers/${encodeURIComponent(offerId)}/select`).then(unwrapAction)
}

export const getPurchaseRpaContactTasks = (status = 'pending') => {
  return request.get('/erp-ai/purchase/rpa/contact-tasks', { params: { status } }).then(unwrap)
}

export const savePurchaseDraft = taskId => {
  return request.post(`/erp-ai/purchase/tasks/${encodeURIComponent(taskId)}/draft`).then(unwrapAction)
}

export const validatePurchaseTask = taskId => {
  return request.post(`/erp-ai/purchase/tasks/${encodeURIComponent(taskId)}/validate`).then(unwrapAction)
}

export const chatWithPurchaseAssistant = ({ taskId, message, history }) => {
  return request.post(`/erp-ai/purchase/tasks/${encodeURIComponent(taskId)}/chat`, { message, history }).then(unwrap)
}
