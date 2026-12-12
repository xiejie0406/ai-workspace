import request from '@/utils/request'

// 查询聊天用户列表列表
export function listChatUserList(query) {
  return request({
    url: '/mixun/admin/chatUserList/list',
    method: 'get',
    params: query
  })
}

// 查询聊天用户列表详细
export function getChatUserList(id) {
  return request({
    url: '/mixun/admin/chatUserList/' + id,
    method: 'get'
  })
}

// 新增聊天用户列表
export function addChatUserList(data) {
  return request({
    url: '/mixun/admin/chatUserList',
    method: 'post',
    data: data
  })
}

// 修改聊天用户列表
export function updateChatUserList(data) {
  return request({
    url: '/mixun/admin/chatUserList',
    method: 'put',
    data: data
  })
}

// 删除聊天用户列表
export function delChatUserList(id) {
  return request({
    url: '/mixun/admin/chatUserList/' + id,
    method: 'delete'
  })
}
