import { request } from '@/api/knowflow/index.js'

const unwrap = response => response.data

export const getFinanceOverview = () => {
  return request.get('/erp-ai/finance/overview').then(unwrap)
}

export const getFinanceReceivables = params => {
  return request.get('/erp/finance/receivables', { params }).then(unwrap)
}

export const getFinancePayables = params => {
  return request.get('/erp/finance/payables', { params }).then(unwrap)
}

export const getFinanceCashflows = params => {
  return request.get('/erp/finance/cashflows', { params }).then(unwrap)
}

export const getFinanceInvoices = params => {
  return request.get('/erp/finance/invoices', { params }).then(unwrap)
}

export const getFinanceRisks = params => {
  return request.get('/erp/finance/risks', { params }).then(unwrap)
}

export const getFinanceMatchSuggestions = data => {
  return request.post('/erp/finance/match-suggestions', data).then(unwrap)
}

export const createFinanceReconciliation = data => {
  return request.post('/erp/finance/reconciliations', data).then(unwrap)
}

export const getFinanceReconciliations = params => {
  return request.get('/erp/finance/reconciliations', { params }).then(unwrap)
}

export const getFinanceReconciliationDetail = reconciliationId => {
  return request.get(`/erp/finance/reconciliations/${reconciliationId}`).then(unwrap)
}

export const updateFinanceReconciliation = ({ reconciliationId, data }) => {
  return request.put(`/erp/finance/reconciliations/${reconciliationId}`, data).then(unwrap)
}

export const submitFinanceReconciliation = reconciliationId => {
  return request.post(`/erp/finance/reconciliations/${reconciliationId}/submit`).then(unwrap)
}

export const rejectFinanceReconciliation = ({ reconciliationId, data }) => {
  return request.post(`/erp/finance/reconciliations/${reconciliationId}/reject`, data).then(unwrap)
}

export const cancelFinanceReconciliation = ({ reconciliationId, data }) => {
  return request.post(`/erp/finance/reconciliations/${reconciliationId}/cancel`, data).then(unwrap)
}

export const confirmFinanceReconciliation = reconciliationId => {
  return request.post(`/erp/finance/reconciliations/${reconciliationId}/confirm`).then(unwrap)
}

export const getFinanceReconciliationAuditLogs = reconciliationId => {
  return request.get(`/erp/finance/reconciliations/${reconciliationId}/audit-logs`).then(unwrap)
}

export const uploadFinanceFile = ({ file, purpose = 'finance' }) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/erp/finance/files', formData, {
    params: { purpose },
    headers: { 'Content-Type': 'multipart/form-data' }
  }).then(unwrap)
}

export const importFinanceCashflows = ({ file, purpose = 'cashflow' }) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/erp/finance/cashflows/import', formData, {
    params: { purpose },
    headers: { 'Content-Type': 'multipart/form-data' }
  }).then(unwrap)
}

export const createFinanceApproval = data => {
  return request.post('/erp/finance/approvals', data).then(unwrap)
}

export const approveFinanceApproval = ({ approvalId, data }) => {
  return request.post(`/erp/finance/approvals/${approvalId}/approve`, data).then(unwrap)
}

export const createFinanceExport = data => {
  return request.post('/erp/finance/exports', data).then(unwrap)
}

export const downloadFinanceExport = taskId => {
  return request.get(`/erp/finance/exports/${taskId}/download`, { responseType: 'blob', preserveBusinessError: true })
}

export const createFinanceImportBatch = ({ file, sourceType = 'bank_statement' }) => {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/erp/finance/import-batches', formData, {
    params: { sourceType },
    headers: { 'Content-Type': 'multipart/form-data' }
  }).then(unwrap)
}

export const getFinanceImportBatches = params => {
  return request.get('/erp/finance/import-batches', { params }).then(unwrap)
}

export const getFinanceParseResults = batchId => {
  return request.get(`/erp/finance/import-batches/${batchId}/parse-results`).then(unwrap)
}

export const reviewFinanceImportBatch = ({ batchId, data }) => {
  return request.post(`/erp/finance/import-batches/${batchId}/review`, data).then(unwrap)
}

export const importReviewedFinanceBatch = batchId => {
  return request.post(`/erp/finance/import-batches/${batchId}/import`).then(unwrap)
}

export const getFinanceRules = params => {
  return request.get('/erp/finance/rules', { params }).then(unwrap)
}

export const enableFinanceRule = ruleKey => {
  return request.post(`/erp/finance/rules/${ruleKey}/enable`).then(unwrap)
}

export const disableFinanceRule = ruleKey => {
  return request.post(`/erp/finance/rules/${ruleKey}/disable`).then(unwrap)
}

export const previewFinanceRule = data => {
  return request.post('/erp/finance/rules/preview', data).then(unwrap)
}

export const handleFinanceRisk = ({ riskId, action, data }) => {
  return request.post(`/erp/finance/risks/${riskId}/${action}`, data).then(unwrap)
}

export const createFinanceReport = ({ reportType, data }) => {
  const pathMap = {
    collection: '/erp/finance/reports/collection-list',
    customer_statement: '/erp/finance/reports/customer-statement',
    supplier_statement: '/erp/finance/reports/supplier-statement',
    payment_plan: '/erp/finance/reports/payment-plan',
    finance_daily: '/erp/finance/reports/daily'
  }
  return request.post(pathMap[reportType] || pathMap.finance_daily, data || {}).then(unwrap)
}

export const explainFinanceMatch = data => {
  return request.post('/erp-ai/finance/explain-match', data).then(unwrap)
}

export const chatWithFinanceAssistantSources = data => {
  return request.post('/erp-ai/finance/chat-with-sources', data).then(unwrap)
}

export const explainFinanceRisk = data => {
  return request.post('/erp-ai/finance/risk-explain', data).then(unwrap)
}

export const explainFinanceStatementDiff = data => {
  return request.post('/erp-ai/finance/statement-diff', data).then(unwrap)
}
