import request from '@/utils/request'


// 查询处罚：用户登录、聊天、提现、设备、身份证列表
export function listPunish(query) {
  return request({
    url: '/mixun/admin/punish/list',
    method: 'get',
    params: query
  })
}

// 查询处罚：用户登录、聊天、提现、设备、身份证详细
export function getPunish(id) {
  return request({
    url: '/mixun/admin/punish/' + id,
    method: 'get'
  })
}

// 新增处罚：用户登录、聊天、提现、设备、身份证
export function addPunish(data) {
  return request({
    url: '/mixun/admin/punish',
    method: 'post',
    data: data
  })
}

// 修改处罚：用户登录、聊天、提现、设备、身份证
export function updatePunish(data) {
  return request({
    url: '/mixun/admin/punish',
    method: 'put',
    data: data
  })
}

// 删除处罚：用户登录、聊天、提现、设备、身份证
export function delPunish(id) {
  return request({
    url: '/mixun/admin/punish/' + id,
    method: 'delete'
  })
}

// 导出处罚：用户登录、聊天、提现、设备、身份证
export function exportPunish(query) {
  return request({
    url: '/mixun/admin/punish/export',
    method: 'post',
    responseType: 'blob',
    data: query
  })
}

