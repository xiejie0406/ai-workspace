import request from '@/utils/request'

// 查询用户答题卡列表
export function listQaAnswerSheet(query) {
  return request({
    url: '/mixun/admin/qaAnswerSheet/list',
    method: 'get',
    params: query
  })
}

// 查询用户答题卡详细
export function getQaAnswerSheet(id) {
  return request({
    url: '/mixun/admin/qaAnswerSheet/' + id,
    method: 'get'
  })
}

// 新增用户答题卡
export function addQaAnswerSheet(data) {
  return request({
    url: '/mixun/admin/qaAnswerSheet',
    method: 'post',
    data: data
  })
}

// 修改用户答题卡
export function updateQaAnswerSheet(data) {
  return request({
    url: '/mixun/admin/qaAnswerSheet',
    method: 'put',
    data: data
  })
}

// 删除用户答题卡
export function delQaAnswerSheet(id) {
  return request({
    url: '/mixun/admin/qaAnswerSheet/' + id,
    method: 'delete'
  })
}
