import request from '@/utils/request'

// 查询点赞分享列表
export function listNearbyTalkLikeShare(query) {
  return request({
    url: '/mixun/admin/nearbyTalkLikeShare/list',
    method: 'get',
    params: query
  })
}

// 查询点赞分享详细
export function getNearbyTalkLikeShare(id) {
  return request({
    url: '/mixun/admin/nearbyTalkLikeShare/' + id,
    method: 'get'
  })
}

// 新增点赞分享
export function addNearbyTalkLikeShare(data) {
  return request({
    url: '/mixun/admin/nearbyTalkLikeShare',
    method: 'post',
    data: data
  })
}

// 修改点赞分享
export function updateNearbyTalkLikeShare(data) {
  return request({
    url: '/mixun/admin/nearbyTalkLikeShare',
    method: 'put',
    data: data
  })
}

// 删除点赞分享
export function delNearbyTalkLikeShare(id) {
  return request({
    url: '/mixun/admin/nearbyTalkLikeShare/' + id,
    method: 'delete'
  })
}
