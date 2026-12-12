import { request } from '@/api/knowflow/index.js'

const unwrap = response => response.data

export const getErpDashboardOverview = () => {
  return request.get('/erp/dashboard/overview').then(unwrap)
}
