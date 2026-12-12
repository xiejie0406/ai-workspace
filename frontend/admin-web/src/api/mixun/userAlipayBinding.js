import request from '@/utils/request'

// 查询用户支付宝绑定数据列表
export function listUserAlipayBinding(query) {
  return request({
    url: '/mixun/admin/userAlipayBinding/list',
    method: 'get',
    params: query
  })
}

// 查询用户支付宝绑定数据详细
export function getUserAlipayBinding(id) {
  return request({
    url: '/mixun/admin/userAlipayBinding/' + id,
    method: 'get'
  })
}

// 新增用户支付宝绑定数据
export function addUserAlipayBinding(data) {
  return request({
    url: '/mixun/admin/userAlipayBinding',
    method: 'post',
    data: data
  })
}

// 修改用户支付宝绑定数据
export function updateUserAlipayBinding(data) {
  return request({
    url: '/mixun/admin/userAlipayBinding',
    method: 'put',
    data: data
  })
}

// 删除用户支付宝绑定数据
export function delUserAlipayBinding(id) {
  return request({
    url: '/mixun/admin/userAlipayBinding/' + id,
    method: 'delete'
  })
}
