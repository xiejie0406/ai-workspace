import request from '@/utils/request'

// 查询问答题目列表
export function listQaQuestion(query) {
  return request({
    url: '/mixun/admin/qaQuestion/list',
    method: 'get',
    params: query
  })
}

// 查询问答题目详细
export function getQaQuestion(id) {
  return request({
    url: '/mixun/admin/qaQuestion/' + id,
    method: 'get'
  })
}

// 新增问答题目
export function addQaQuestion(data) {
  return request({
    url: '/mixun/admin/qaQuestion',
    method: 'post',
    data: data
  })
}

// 修改问答题目
export function updateQaQuestion(data) {
  return request({
    url: '/mixun/admin/qaQuestion',
    method: 'put',
    data: data
  })
}

// 删除问答题目
export function delQaQuestion(id) {
  return request({
    url: '/mixun/admin/qaQuestion/' + id,
    method: 'delete'
  })
}
