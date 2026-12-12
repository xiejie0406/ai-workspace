import request from '@/utils/request'

// 查询登录信息列表
export function listUserIntercept(query) {
  return request({
    url: '/mixun/admin/userIntercept/list',
    method: 'get',
    params: query
  })
}

// 查询登录信息详细
export function getUserIntercept(uid) {
  return request({
    url: '/mixun/admin/userIntercept/' + uid,
    method: 'get'
  })
}

// 新增登录信息
export function addUserIntercept(data) {
  return request({
    url: '/mixun/admin/userIntercept',
    method: 'post',
    data: data
  })
}

// 修改登录信息
export function updateUserIntercept(data) {
  return request({
    url: '/mixun/admin/userIntercept',
    method: 'put',
    data: data
  })
}

// 删除登录信息
export function delUserIntercept(uid,radio) {

  return request({
    url: '/mixun/admin/userIntercept/' + uid +'/' + radio,
    method: 'delete'
  })
}


export function delUserInterceptCancel(uid) {
  return request({
    url: '/mixun/admin/userIntercept/cancel/' + uid,
    method: 'delete'
  })
}
