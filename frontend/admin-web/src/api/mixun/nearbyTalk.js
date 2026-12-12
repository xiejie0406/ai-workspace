import request from '@/utils/request'

// 查询附近说说列表
export function listNearbyTalk(query) {
  return request({
    url: '/mixun/admin/nearbyTalk/list',
    method: 'get',
    params: query
  })
}

// 查询附近说说详细
export function getNearbyTalk(id) {
  return request({
    url: '/mixun/admin/nearbyTalk/' + id,
    method: 'get'
  })
}

// 新增附近说说
export function addNearbyTalk(data) {
  return request({
    url: '/mixun/admin/nearbyTalk',
    method: 'post',
    data: data
  })
}

// 修改附近说说
export function updateNearbyTalk(data) {
  return request({
    url: '/mixun/admin/nearbyTalk',
    method: 'put',
    data: data
  })
}

// 删除附近说说
export function delNearbyTalk(id) {
  return request({
    url: '/mixun/admin/nearbyTalk/' + id,
    method: 'delete'
  })
}
