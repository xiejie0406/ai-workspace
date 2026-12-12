import request from '@/utils/request'

// 查询任务完成记录列表
export function listEnrollRecord(query) {
  return request({
    url: '/mixun/admin/enrollRecord/list',
    method: 'get',
    params: query
  })
}

// 查询任务完成记录详细
export function getEnrollRecord(id) {
  return request({
    url: '/mixun/admin/enrollRecord/' + id,
    method: 'get'
  })
}

// 新增任务完成记录
export function addEnrollRecord(data) {
  return request({
    url: '/mixun/admin/enrollRecord',
    method: 'post',
    data: data
  })
}

// 修改任务完成记录
export function updateEnrollRecord(data) {
  return request({
    url: '/mixun/admin/enrollRecord',
    method: 'put',
    data: data
  })
}

// 删除任务完成记录
export function delEnrollRecord(id) {
  return request({
    url: '/mixun/admin/enrollRecord/' + id,
    method: 'delete'
  })
}
