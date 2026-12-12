import { saveAs } from 'file-saver'
import { request } from '@/api/knowflow/index.js'

const unwrap = response => response.data

export const getQuoteCustomers = params => {
  return request.get('/erp-ai/quote/customers', { params }).then(unwrap)
}

export const getQuoteCustomer = customerId => {
  return request.get(`/erp-ai/quote/customers/${customerId}`).then(unwrap)
}

export const createQuoteCustomer = data => {
  return request.post('/erp-ai/quote/customers', data).then(unwrap)
}

export const getQuoteStrategies = () => {
  return request.get('/erp-ai/quote/strategies').then(unwrap)
}

export const getQuoteTemplates = params => {
  return request.get('/erp-ai/quote/templates', { params }).then(unwrap)
}

export const getQuotes = params => {
  return request.get('/erp-ai/quote/quotes', { params }).then(unwrap)
}

export const createQuote = data => {
  return request.post('/erp-ai/quote/quotes', data).then(unwrap)
}

export const getQuote = quoteId => {
  return request.get(`/erp-ai/quote/quotes/${quoteId}`).then(unwrap)
}

export const addQuoteLine = ({ quoteId, data }) => {
  return request.post(`/erp-ai/quote/quotes/${quoteId}/lines`, data).then(unwrap)
}

export const updateQuoteLine = ({ quoteId, lineId, data }) => {
  return request.put(`/erp-ai/quote/quotes/${quoteId}/lines/${lineId}`, data).then(unwrap)
}

export const deleteQuoteLine = ({ quoteId, lineId }) => {
  return request.delete(`/erp-ai/quote/quotes/${quoteId}/lines/${lineId}`).then(unwrap)
}

export const uploadQuoteRfq = ({ quoteId, file }) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post(`/erp-ai/quote/quotes/${quoteId}/files`, formData).then(unwrap)
}

export const pasteQuoteRfq = ({ quoteId, text }) => {
  return request.post(`/erp-ai/quote/quotes/${quoteId}/paste-rfq`, { text }).then(unwrap)
}

export const matchQuoteProducts = quoteId => {
  return request.post(`/erp-ai/quote/quotes/${quoteId}/match-products`).then(unwrap)
}

export const selectQuoteMatchCandidate = ({ quoteId, lineId, candidateId, data }) => {
  return request.post(`/erp-ai/quote/quotes/${quoteId}/lines/${lineId}/match-candidates/${candidateId}/select`, data || {}).then(unwrap)
}

export const markTemporaryQuoteProduct = ({ quoteId, lineId, data }) => {
  return request.post(`/erp-ai/quote/quotes/${quoteId}/lines/${lineId}/temporary-product`, data || {}).then(unwrap)
}

export const calculateQuotePrice = ({ quoteId, data }) => {
  return request.post(`/erp-ai/quote/quotes/${quoteId}/calculate`, data).then(unwrap)
}

export const submitQuoteApproval = quoteId => {
  return request.post(`/erp-ai/quote/quotes/${quoteId}/submit-approval`, {
    operatorName: 'sales',
    operatorRole: 'sales'
  }).then(unwrap)
}

export const approveQuote = ({ quoteId, data }) => {
  return request.post(`/erp-ai/quote/quotes/${quoteId}/approve`, data).then(unwrap)
}

export const exportQuote = ({ quoteId, data }) => {
  return request.post(`/erp-ai/quote/quotes/${quoteId}/export`, data).then(unwrap)
}

export const acceptQuote = ({ quoteId, data }) => {
  return request.post(`/erp-ai/quote/quotes/${quoteId}/accept`, data || {}).then(unwrap)
}

export const createSalesOrderDraftFromQuote = ({ quoteId, data }) => {
  return request.post(`/erp-ai/quote/quotes/${quoteId}/sales-order-draft`, data || {}).then(unwrap)
}

export const validateQuote = quoteId => {
  return request.post(`/erp-ai/quote/quotes/${quoteId}/validate`).then(unwrap)
}

export const chatWithQuoteAssistant = ({ quoteId, message, history, operatorName }) => {
  return request.post(`/erp-ai/quote/quotes/${quoteId}/chat`, { message, history, operatorName }).then(unwrap)
}

export const downloadQuoteFile = async ({ quoteId, fileId }) => {
  const { data } = await request.get(`/erp-ai/quote/quotes/${quoteId}/files/${fileId}/download`, { responseType: 'blob', preserveBusinessError: true })
  const extensions = { 'application/pdf':'pdf', 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet':'xlsx', 'application/vnd.openxmlformats-officedocument.presentationml.presentation':'pptx' }
  const extension = extensions[data.type] || 'bin'
  saveAs(data, `quote-${quoteId}-${fileId}.${extension}`)
}
