import request from '@/utils/request'

// 查询打赏商品列表
export function listRewards(query) {
  return request({
    url: '/mixun/admin/rewards/list',
    method: 'get',
    params: query
  })
}

// 查询打赏商品详细
export function getRewards(id) {
  return request({
    url: '/mixun/admin/rewards/' + id,
    method: 'get'
  })
}

// 新增打赏商品
export function addRewards(data) {
  return request({
    url: '/mixun/admin/rewards',
    method: 'post',
    data: data
  })
}

// 修改打赏商品
export function updateRewards(data) {
  return request({
    url: '/mixun/admin/rewards',
    method: 'put',
    data: data
  })
}

// 删除打赏商品
export function delRewards(id) {
  return request({
    url: '/mixun/admin/rewards/' + id,
    method: 'delete'
  })
}
