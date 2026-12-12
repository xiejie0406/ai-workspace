import request from '@/utils/request'

// 查询用户钱包列表
export function listUserWalletBalance(query) {
  return request({
    url: '/mixun/admin/userWalletBalance/list',
    method: 'get',
    params: query
  })
}

// 查询用户钱包详细
export function getUserWalletBalance(id) {
  return request({
    url: '/mixun/admin/userWalletBalance/' + id,
    method: 'get'
  })
}

// 新增用户钱包
export function addUserWalletBalance(data) {
  return Promise.reject(new Error('资金记录禁止通用增删改，请使用模拟支付或审核业务操作'));
}

// 修改用户钱包
export function updateUserWalletBalance(data) {
  return Promise.reject(new Error('资金记录禁止通用增删改，请使用模拟支付或审核业务操作'));
}

// 删除用户钱包
export function delUserWalletBalance(id) {
  return Promise.reject(new Error('资金记录禁止通用增删改，请使用模拟支付或审核业务操作'));
}
