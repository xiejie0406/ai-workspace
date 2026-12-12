import { request } from '@/api/knowflow/index.js'

const unwrap = response => response.data

export const getCustomers = params => {
  return request.get('/erp/customers', { params }).then(unwrap)
}

export const createCustomer = data => {
  return request.post('/erp/customers', data).then(unwrap)
}

export const getCustomer = customerId => {
  return request.get(`/erp/customers/${customerId}`).then(unwrap)
}

export const updateCustomer = ({ customerId, data }) => {
  return request.put(`/erp/customers/${customerId}`, data).then(unwrap)
}

export const disableCustomer = customerId => {
  return request.delete(`/erp/customers/${customerId}`).then(unwrap)
}

export const saveCustomerContact = ({ customerId, data }) => {
  return request.post(`/erp/customers/${customerId}/contacts`, data).then(unwrap)
}

export const deleteCustomerContact = ({ customerId, contactId }) => {
  return request.delete(`/erp/customers/${customerId}/contacts/${contactId}`).then(unwrap)
}

export const updateCustomerQuoteProfile = ({ customerId, data }) => {
  return request.put(`/erp/customers/${customerId}/quote-profile`, data).then(unwrap)
}

export const getCustomerQuotes = customerId => {
  return request.get(`/erp/customers/${customerId}/quotes`).then(unwrap)
}
