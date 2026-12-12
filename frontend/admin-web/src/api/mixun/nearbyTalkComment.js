import request from '@/utils/request'

// 查询说说评论列表
export function listNearbyTalkComment(query) {
  return request({
    url: '/mixun/admin/nearbyTalkComment/list',
    method: 'get',
    params: query
  })
}

// 查询说说评论详细
export function getNearbyTalkComment(id) {
  return request({
    url: '/mixun/admin/nearbyTalkComment/' + id,
    method: 'get'
  })
}

// 新增说说评论
export function addNearbyTalkComment(data) {
  return request({
    url: '/mixun/admin/nearbyTalkComment',
    method: 'post',
    data: data
  })
}

// 修改说说评论
export function updateNearbyTalkComment(data) {
  return request({
    url: '/mixun/admin/nearbyTalkComment',
    method: 'put',
    data: data
  })
}

// 删除说说评论
export function delNearbyTalkComment(id) {
  return request({
    url: '/mixun/admin/nearbyTalkComment/' + id,
    method: 'delete'
  })
}
