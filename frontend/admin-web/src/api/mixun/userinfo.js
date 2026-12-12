import request from '@/utils/request'

// 查询用户列表
export function listUserinfo(query) {
  return request({
    url: '/mixun/admin/userinfo/list',
    method: 'get',
    params: query
  })
}

// 查询用户详细
export function getUserinfo(userid) {
  return request({
    url: '/mixun/admin/userinfo/' + userid,
    method: 'get'
  })
}

// 新增用户
export function addUserinfo(data) {
  return request({
    url: '/mixun/admin/userinfo',
    method: 'post',
    data: data
  })
}

// 修改用户
export function updateUserinfo(data) {
  return request({
    url: '/mixun/admin/userinfo',
    method: 'put',
    data: data
  })
}

// 删除用户
export function delUserinfo(userid) {
  return request({
    url: '/mixun/admin/userinfo/' + userid,
    method: 'delete'
  })
}
