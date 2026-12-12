import request from '@/utils/request'

// 查询查看用户列表
export function listUserLookRecord(query) {
  return request({
    url: '/mixun/admin/userLookRecord/list',
    method: 'get',
    params: query
  })
}

// 查询查看用户详细
export function getUserLookRecord(bId) {
  return request({
    url: '/mixun/admin/userLookRecord/' + bId,
    method: 'get'
  })
}

// 新增查看用户
export function addUserLookRecord(data) {
  return request({
    url: '/mixun/admin/userLookRecord',
    method: 'post',
    data: data
  })
}

// 修改查看用户
export function updateUserLookRecord(data) {
  return request({
    url: '/mixun/admin/userLookRecord',
    method: 'put',
    data: data
  })
}

// 删除查看用户
export function delUserLookRecord(bId) {
  return request({
    url: '/mixun/admin/userLookRecord/' + bId,
    method: 'delete'
  })
}
