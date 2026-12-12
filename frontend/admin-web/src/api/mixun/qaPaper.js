import request from '@/utils/request'

// 查询问答卷列表
export function listQaPaper(query) {
  return request({
    url: '/mixun/admin/qaPaper/list',
    method: 'get',
    params: query
  })
}

// 查询问答卷详细
export function getQaPaper(id) {
  return request({
    url: '/mixun/admin/qaPaper/' + id,
    method: 'get'
  })
}

// 新增问答卷
export function addQaPaper(data) {
  return request({
    url: '/mixun/admin/qaPaper',
    method: 'post',
    data: data
  })
}

// 修改问答卷
export function updateQaPaper(data) {
  return request({
    url: '/mixun/admin/qaPaper',
    method: 'put',
    data: data
  })
}

// 删除问答卷
export function delQaPaper(id) {
  return request({
    url: '/mixun/admin/qaPaper/' + id,
    method: 'delete'
  })
}
