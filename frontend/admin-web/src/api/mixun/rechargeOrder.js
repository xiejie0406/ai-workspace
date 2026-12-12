import request from '@/utils/request'

// 查询用户充值记录（充值单）列表
export function listRechargeOrder(query) {
  return request({
    url: '/mixun/admin/rechargeOrder/list',
    method: 'get',
    params: query
  })
}

// 查询用户充值记录（充值单）详细
export function getRechargeOrder(id) {
  return request({
    url: '/mixun/admin/rechargeOrder/' + id,
    method: 'get'
  })
}

// 新增用户充值记录（充值单）
export function addRechargeOrder(data) {
  return Promise.reject(new Error('资金记录禁止通用增删改，请使用模拟支付或审核业务操作'));
}

// 修改用户充值记录（充值单）
export function updateRechargeOrder(data) {
  return Promise.reject(new Error('资金记录禁止通用增删改，请使用模拟支付或审核业务操作'));
}

// 删除用户充值记录（充值单）
export function delRechargeOrder(id) {
  return Promise.reject(new Error('资金记录禁止通用增删改，请使用模拟支付或审核业务操作'));
}
