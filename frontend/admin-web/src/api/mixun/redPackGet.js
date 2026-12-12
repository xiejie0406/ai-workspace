import request from '@/utils/request'


// 查询红包配置领取列表
export function listRedPackGet(query) {
  return request({
    url: '/mixun/admin/redPackGet/list',
    method: 'get',
    params: query
  })
}

// 查询红包配置领取详细
export function getRedPackGet(id) {
  return request({
    url: '/mixun/admin/redPackGet/' + id,
    method: 'get'
  })
}

// 新增红包配置领取
export function addRedPackGet(data) {
  return request({
    url: '/mixun/admin/redPackGet',
    method: 'post',
    data: data
  })
}

export function importRedPackUrl(data) {
  return request({
    url: '/mixun/admin/redPackGet/importRedPackUrl',
    method: 'post',
    data: data
  })
}

// 修改红包配置领取
export function updateRedPackGet(data) {
  return request({
    url: '/mixun/admin/redPackGet',
    method: 'put',
    data: data
  })
}

// 删除红包配置领取
export function delRedPackGet(id) {
  return request({
    url: '/mixun/admin/redPackGet/' + id,
    method: 'delete'
  })
}
