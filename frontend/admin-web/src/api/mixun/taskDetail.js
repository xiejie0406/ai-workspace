import request from '@/utils/request'

// 查询lyj列表
export function listTaskDetail(query) {
  return request({
    url: '/mixun/admin/taskDetail/list',
    method: 'get',
    params: query
  })
}

// 查询lyj详细
export function getTaskDetail(id) {
  return request({
    url: '/mixun/admin/taskDetail/' + id,
    method: 'get'
  })
}

// 新增lyj
export function addTaskDetail(data) {
  return request({
    url: '/mixun/admin/taskDetail',
    method: 'post',
    data: data
  })
}

// 修改lyj
export function updateTaskDetail(data) {
  return request({
    url: '/mixun/admin/taskDetail',
    method: 'put',
    data: data
  })
}

// 删除lyj
export function delTaskDetail(id) {
  return request({
    url: '/mixun/admin/taskDetail/' + id,
    method: 'delete'
  })
}
