import request from '@/utils/request'

// 查询任务完成记录列表
export function listUserEnroll(query) {
  return request({
    url: '/mixun/admin/userEnroll/list',
    method: 'get',
    params: query
  })
}

// 查询任务完成记录详细
export function getUserEnroll(id) {
  return request({
    url: '/mixun/admin/userEnroll/' + id,
    method: 'get'
  })
}

// 新增任务完成记录
export function addUserEnroll(data) {
  return request({
    url: '/mixun/admin/userEnroll',
    method: 'post',
    data: data
  })
}

// 修改任务完成记录
export function updateUserEnroll(data) {
  return request({
    url: '/mixun/admin/userEnroll',
    method: 'put',
    data: data
  })
}

// 删除任务完成记录
export function delUserEnroll(id) {
  return request({
    url: '/mixun/admin/userEnroll/' + id,
    method: 'delete'
  })
}
