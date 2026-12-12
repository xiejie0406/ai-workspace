import request from '@/utils/request'

// 查询消息通知列表
export function listMsgNotify(query) {
  return request({
    url: '/mixun/admin/msgNotify/list',
    method: 'get',
    params: query
  })
}

// 查询消息通知详细
export function getMsgNotify(id) {
  return request({
    url: '/mixun/admin/msgNotify/' + id,
    method: 'get'
  })
}

// 新增消息通知
export function addMsgNotify(data) {
  return request({
    url: '/mixun/admin/msgNotify',
    method: 'post',
    data: data
  })
}

// 修改消息通知
export function updateMsgNotify(data) {
  return request({
    url: '/mixun/admin/msgNotify',
    method: 'put',
    data: data
  })
}

// 删除消息通知
export function delMsgNotify(id) {
  return request({
    url: '/mixun/admin/msgNotify/' + id,
    method: 'delete'
  })
}
