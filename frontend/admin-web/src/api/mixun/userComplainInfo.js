import request from '@/utils/request'


// 查询用户举报他人信息列表
export function listUserComplainInfo(query) {
  return request({
    url: '/mixun/admin/userComplainInfo/list',
    method: 'get',
    params: query
  })
}

// 查询用户举报他人信息详细
export function getUserComplainInfo(id) {
  return request({
    url: '/mixun/admin/userComplainInfo/' + id,
    method: 'get'
  })
}

// 新增用户举报他人信息
export function addUserComplainInfo(data) {
  return request({
    url: '/mixun/admin/userComplainInfo',
    method: 'post',
    data: data
  })
}

// 修改用户举报他人信息
export function updateUserComplainInfo(data) {
  return request({
    url: '/mixun/admin/userComplainInfo',
    method: 'put',
    data: data
  })
}

// 删除用户举报他人信息
export function delUserComplainInfo(id) {
  return request({
    url: '/mixun/admin/userComplainInfo/' + id,
    method: 'delete'
  })
}

// 导出用户举报他人信息
export function exportUserComplainInfo(query) {
  return request({
    url: '/mixun/admin/userComplainInfo/export',
    method: 'post',
    responseType: 'blob',
    data: query
  })
}

// 奖励：0-不需奖励， 1-待奖励水晶， 2-已奖励修改
export function changerewardStatus(id, rewardStatus) {
  const data = {
      id,
      rewardStatus
  }
  return request({
    url: '/mixun/admin/userComplainInfo/changerewardStatus',
    method: 'put',
    data: data
  })
}
