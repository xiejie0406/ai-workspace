import request from '@/utils/request'


// 查询用户提现记录列表
export function listSettleWithdrawDetail(query) {
  return request({
    url: '/mixun/admin/settleWithdrawDetail/list',
    method: 'get',
    params: query
  })
}

// 查询用户提现记录详细
export function getSettleWithdrawDetail(id) {
  return request({
    url: '/mixun/admin/settleWithdrawDetail/' + id,
    method: 'get'
  })
}

// 新增用户提现记录
export function addSettleWithdrawDetail(data) {
  return Promise.reject(new Error('资金记录禁止通用增删改，请使用模拟支付或审核业务操作'));
}

// 修改用户提现记录
export function updateSettleWithdrawDetail(data) {
  return Promise.reject(new Error('资金记录禁止通用增删改，请使用模拟支付或审核业务操作'));
}

// 删除用户提现记录
export function delSettleWithdrawDetail(id) {
  return Promise.reject(new Error('资金记录禁止通用增删改，请使用模拟支付或审核业务操作'));
}

// 退回水晶
export function returnUserCrystal(id) {
  const data = {id}
  return request({
    url: '/mixun/admin/settleWithdrawDetail/returnUserCrystal',
    method: 'put',
    data: data
  })
}
// 退回水晶
export function retry(id) {
  const data = {id}
  return request({
    url: '/mixun/admin/settleWithdrawDetail/retry',
    method: 'put',
    data: data
  })
}

// 导出用户提现记录
export function exportSettleWithdrawDetail(query) {
  return request({
    url: '/mixun/admin/settleWithdrawDetail/export',
    method: 'post',
    responseType: 'blob',
    data: query
  })
}

