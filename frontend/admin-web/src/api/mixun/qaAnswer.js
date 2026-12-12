import request from '@/utils/request'

// 查询题目答案列表
export function listQaAnswer(query) {
  return request({
    url: '/mixun/admin/qaAnswer/list',
    method: 'get',
    params: query
  })
}

// 查询题目答案详细
export function getQaAnswer(id) {
  return request({
    url: '/mixun/admin/qaAnswer/' + id,
    method: 'get'
  })
}

// 新增题目答案
export function addQaAnswer(data) {
  return request({
    url: '/mixun/admin/qaAnswer',
    method: 'post',
    data: data
  })
}

// 修改题目答案
export function updateQaAnswer(data) {
  return request({
    url: '/mixun/admin/qaAnswer',
    method: 'put',
    data: data
  })
}

// 删除题目答案
export function delQaAnswer(id) {
  return request({
    url: '/mixun/admin/qaAnswer/' + id,
    method: 'delete'
  })
}
