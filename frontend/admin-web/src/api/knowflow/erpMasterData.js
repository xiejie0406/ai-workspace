import { request } from '@/api/knowflow/index.js'

const unwrap = response => response.data

export const getMasterDataOverview = () => {
  return request.get('/erp/master-data/overview').then(unwrap)
}

export const listMasterData = (domain, resource, params = {}) => {
  return request.get(`/erp/master-data/${domain}/${resource}`, { params }).then(unwrap)
}

export const createMasterData = (domain, resource, data) => {
  return request.post(`/erp/master-data/${domain}/${resource}`, data).then(unwrap)
}

export const updateMasterData = (domain, resource, id, data) => {
  return request.put(`/erp/master-data/${domain}/${resource}/${id}`, data).then(unwrap)
}

export const deleteMasterData = (domain, resource, id) => {
  return request.delete(`/erp/master-data/${domain}/${resource}/${id}`).then(unwrap)
}
