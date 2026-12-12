import { request } from '@/api/knowflow/index.js'

const unwrap = response => response.data

export const getSalesOrderDrafts = params => {
  return request.get('/erp/sales-order-drafts', { params }).then(unwrap)
}

export const getSalesOrderDraft = id => {
  return request.get(`/erp/sales-order-drafts/${id}`).then(unwrap)
}

export const confirmSalesOrderDraft = (id, data) => {
  return request.post(`/erp/sales-order-drafts/${id}/confirm`, data || {}).then(unwrap)
}

export const pushSalesOrderDraftToOrderPool = (id, data) => {
  return request.post(`/erp/sales-order-drafts/${id}/push-to-order-pool`, data || {}).then(unwrap)
}

export const cancelSalesOrderDraft = (id, data) => {
  return request.post(`/erp/sales-order-drafts/${id}/cancel`, data || {}).then(unwrap)
}
