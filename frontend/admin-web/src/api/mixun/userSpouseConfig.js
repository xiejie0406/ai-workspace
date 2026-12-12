import request from '@/utils/request'

// 查询条件列表
export function listUserSpouseConfig(query) {
  return request({
    url: '/mixun/admin/userSpouseConfig/list',
    method: 'get',
    params: query
  })
}

// 查询条件详细
export function getUserSpouseConfig(id) {
  return request({
    url: '/mixun/admin/userSpouseConfig/' + id,
    method: 'get'
  })
}

// 新增条件
export function addUserSpouseConfig(data) {
  return request({
    url: '/mixun/admin/userSpouseConfig',
    method: 'post',
    data: data
  })
}

// 修改条件
export function updateUserSpouseConfig(data) {
  return request({
    url: '/mixun/admin/userSpouseConfig',
    method: 'put',
    data: data
  })
}

// 删除条件
export function delUserSpouseConfig(id) {
  return request({
    url: '/mixun/admin/userSpouseConfig/' + id,
    method: 'delete'
  })
}
