import request from '@/utils/request'

// 查询聊天圈子列表
export function listChatCircle(query) {
  return request({
    url: '/mixun/admin/chatCircle/list',
    method: 'get',
    params: query
  })
}

// 查询聊天圈子详细
export function getChatCircle(id) {
  return request({
    url: '/mixun/admin/chatCircle/' + id,
    method: 'get'
  })
}

// 新增聊天圈子
export function addChatCircle(data) {
  return request({
    url: '/mixun/admin/chatCircle',
    method: 'post',
    data: data
  })
}

// 修改聊天圈子
export function updateChatCircle(data) {
  return request({
    url: '/mixun/admin/chatCircle',
    method: 'put',
    data: data
  })
}

// 删除聊天圈子
export function delChatCircle(id) {
  return request({
    url: '/mixun/admin/chatCircle/' + id,
    method: 'delete'
  })
}
