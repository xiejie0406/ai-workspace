import request from '@/utils/request'

// 查询用户提现审核列表
export function listAudit(query) {
  return request({
    url: '/mixun/admin/audit/list',
    method: 'get',
    params: query
  })
}

// 查询用户提现审核详细
export function getAudit(id) {
  return request({
    url: '/mixun/admin/audit/' + id,
    method: 'get'
  })
}

// 新增用户提现审核
export function addAudit(data) {
  return Promise.reject(new Error('资金记录禁止通用增删改，请使用模拟支付或审核业务操作'));
}

// 修改用户提现审核
export function updateAudit(data) {
  return Promise.reject(new Error('资金记录禁止通用增删改，请使用模拟支付或审核业务操作'));
}

export function updateWithdraw(data) {
  return request({ url: '/mixun/admin/audit/handleWithdraw', method: 'post', data })
}


// 删除用户提现审核
export function delAudit(id) {
  return Promise.reject(new Error('资金记录禁止通用增删改，请使用模拟支付或审核业务操作'));
}
