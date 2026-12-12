import request from '@/utils/request'

// 查询登录信息列表
export function listUser(query) {
  return request({
    url: '/mixun/admin/user/list',
    method: 'get',
    params: query
  })
}

// 查询登录信息详细
export function getUser(userid) {

  return request({
    url: '/mixun/admin/user/' + userid,
    method: 'get'
  })
}

// 新增登录信息
export function addUser(data) {
  return request({
    url: '/mixun/admin/user',
    method: 'post',
    data: data
  })
}

// 修改登录信息
export function updateUser(data) {
  return request({
    url: '/mixun/admin/user',
    method: 'put',
    data: data
  })
}

// 删除登录信息
export function delUser(userid) {
  return request({
    url: '/mixun/admin/user/' + userid,
    method: 'delete'
  })
}
