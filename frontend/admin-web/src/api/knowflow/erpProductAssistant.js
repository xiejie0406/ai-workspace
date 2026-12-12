import { request } from '@/api/knowflow/index.js'

const unwrap = response => response.data

export const getProductAssistantSessions = () => {
  return request.get('/erp-ai/item/sessions').then(unwrap)
}

export const getProductImportTasks = params => {
  return request.get('/erp-ai/item/tasks', { params }).then(unwrap)
}

export const getProductProducts = params => {
  return request.get('/erp-ai/item/products', { params }).then(unwrap)
}

export const getProductsBySourceTask = ({ sourceTaskId, pageNo = 1, pageSize = 20 }) => {
  return getProductProducts({ sourceTaskId, pageNo, pageSize })
}

export const getProductOptions = () => {
  return request.get('/erp-ai/item/products/options').then(unwrap)
}

export const getProductGovernanceSummary = () => {
  return request.get('/erp-ai/item/governance/summary').then(unwrap)
}

export const getProductGovernanceDashboard = () => {
  return request.get('/erp-ai/item/governance/dashboard').then(unwrap)
}

export const scanProductGovernance = data => {
  return request.post('/erp-ai/item/governance/scan', data || {}).then(unwrap)
}

export const getProductCategories = () => {
  return request.get('/erp-ai/item/categories').then(unwrap)
}

export const saveProductCategory = data => {
  return request.post('/erp-ai/item/categories', data).then(unwrap)
}

export const getProductDetail = productId => {
  return request.get(`/erp-ai/item/products/${productId}`).then(unwrap)
}

export const getProductDetailBundle = productId => {
  return request.get(`/erp-ai/item/products/${productId}/bundle`).then(unwrap)
}

export const updateProductDetail = (productId, data) => {
  return request.put(`/erp-ai/item/products/${productId}`, data).then(unwrap)
}

export const createProductChangeRequest = ({ productId, data }) => {
  return request.post(`/erp-ai/item/products/${productId}/change-requests`, data).then(unwrap)
}

export const getProductChangeRequests = params => {
  return request.get('/erp-ai/item/change-requests', { params }).then(unwrap)
}

export const getProductChangeRequest = id => {
  return request.get(`/erp-ai/item/change-requests/${id}`).then(unwrap)
}

export const submitProductChangeRequest = (id, data) => {
  return request.post(`/erp-ai/item/change-requests/${id}/submit`, data || {}).then(unwrap)
}

export const approveProductChangeRequest = (id, data) => {
  return request.post(`/erp-ai/item/change-requests/${id}/approve`, data || {}).then(unwrap)
}

export const rejectProductChangeRequest = (id, data) => {
  return request.post(`/erp-ai/item/change-requests/${id}/reject`, data || {}).then(unwrap)
}

export const publishProductChangeRequest = (id, data) => {
  return request.post(`/erp-ai/item/change-requests/${id}/publish`, data || {}).then(unwrap)
}

export const deleteProductDetail = productId => {
  return request.delete(`/erp-ai/item/products/${productId}`).then(unwrap)
}

export const getSimilarProducts = productId => {
  return request.get(`/erp-ai/item/products/${productId}/similar`).then(unwrap)
}

export const executeProductMasterAction = data => {
  return request.post('/erp-ai/item/products/actions', data).then(unwrap)
}

export const createProductImportTask = data => {
  return request.post('/erp-ai/item/tasks', data).then(unwrap)
}

export const getProductImportTask = taskId => {
  return request.get(`/erp-ai/item/tasks/${taskId}`).then(unwrap)
}

export const applyProductErrorFix = ({ taskId, errorId }) => {
  return request.post(`/erp-ai/item/tasks/${taskId}/errors/${errorId}/apply-fix`).then(unwrap)
}

export const getProductAiMappingSuggestions = taskId => {
  return request.post(`/erp-ai/item/tasks/${taskId}/ai-map`).then(unwrap)
}

export const getProductAiFixSuggestions = taskId => {
  return request.post(`/erp-ai/item/tasks/${taskId}/ai-fix`).then(unwrap)
}

export const runProductDedupCheck = taskId => {
  return request.post(`/erp-ai/item/tasks/${taskId}/dedup-check`).then(unwrap)
}

export const decideProductDedupCandidate = ({ taskId, data }) => {
  return request.post(`/erp-ai/item/tasks/${taskId}/dedup-decisions`, data).then(unwrap)
}

export const runProductAiCleanup = taskId => {
  return request.post(`/erp-ai/item/tasks/${taskId}/ai-cleanup`).then(unwrap)
}

export const restoreProductCleanup = ({ taskId, rowId, fieldName }) => {
  return request.post(`/erp-ai/item/tasks/${taskId}/rows/${rowId}/cleanup/restore`, { fieldName }).then(unwrap)
}

export const chatWithProductAssistant = data => {
  return request.post('/erp-ai/item/chat', data).then(unwrap)
}

export const executeProductAiAction = data => {
  return request.post('/erp-ai/item/actions/execute', data).then(unwrap)
}

export const cancelProductAiAction = actionId => {
  return request.post(`/erp-ai/item/actions/${actionId}/cancel`).then(unwrap)
}

export const revertProductAiAction = (actionId, data) => {
  return request.post(`/erp-ai/item/actions/${actionId}/revert`, data).then(unwrap)
}

export const markProductFileManualReview = ({ fileId, data }) => {
  return request.post(`/erp-ai/item/files/${fileId}/mark-manual-review`, data || {}).then(unwrap)
}

export const scanProductMergeTasks = data => {
  return request.post('/erp-ai/item/merge-tasks/scan', data || {}).then(unwrap)
}

export const getProductMergeTasks = params => {
  return request.get('/erp-ai/item/merge-tasks', { params }).then(unwrap)
}

export const approveProductMergeTask = (id, data) => {
  return request.post(`/erp-ai/item/merge-tasks/${id}/approve`, data || {}).then(unwrap)
}

export const executeProductMergeTask = (id, data) => {
  return request.post(`/erp-ai/item/merge-tasks/${id}/execute`, data || {}).then(unwrap)
}

export const ignoreProductMergeTask = (id, data) => {
  return request.post(`/erp-ai/item/merge-tasks/${id}/ignore`, data || {}).then(unwrap)
}

export const getProductAiFeedbackSamples = params => {
  return request.get('/erp-ai/item/ai-feedback', { params }).then(unwrap)
}

export const createProductAiFeedbackSample = data => {
  return request.post('/erp-ai/item/ai-feedback', data).then(unwrap)
}

export const markProductAiFeedbackGolden = (id, data) => {
  return request.post(`/erp-ai/item/ai-feedback/${id}/golden`, data || {}).then(unwrap)
}

export const getProductAiFeedbackMetrics = () => {
  return request.get('/erp-ai/item/ai-feedback/metrics').then(unwrap)
}

export const getProductParserJobs = params => {
  return request.get('/erp-ai/item/parser-jobs', { params }).then(unwrap)
}

export const retryProductParserJob = (id, data) => {
  return request.post(`/erp-ai/item/parser-jobs/${id}/retry`, data || {}).then(unwrap)
}

export const switchProductParser = (id, data) => {
  return request.post(`/erp-ai/item/parser-jobs/${id}/switch-parser`, data || {}).then(unwrap)
}

export const uploadProductImportFile = ({ taskId, file }) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post(`/erp-ai/item/tasks/${taskId}/files`, formData).then(unwrap)
}

export const updateProductImportMapping = ({ taskId, mappingId, data }) => {
  return request.put(`/erp-ai/item/tasks/${taskId}/mappings/${mappingId}`, data).then(unwrap)
}

export const updateProductImportRow = ({ taskId, rowId, data }) => {
  return request.put(`/erp-ai/item/tasks/${taskId}/rows/${rowId}`, data).then(unwrap)
}

export const validateProductImportTask = taskId => {
  return request.post(`/erp-ai/item/tasks/${taskId}/validate`).then(unwrap)
}

export const confirmProductImportTask = taskId => {
  return request.post(`/erp-ai/item/tasks/${taskId}/confirm`).then(unwrap)
}

export const importProductImportTask = taskId => {
  return request.post(`/erp-ai/item/tasks/${taskId}/import`).then(unwrap)
}
