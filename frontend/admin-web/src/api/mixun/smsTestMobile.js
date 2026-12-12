import request from '@/utils/request'


// 查询测试手机号列表
export function listSmsTestMobile(query) {
  return request({
    url: '/mixun/admin/smsTestMobile/list',
    method: 'get',
    params: query
  })
}

// 查询测试手机号详细
export function getSmsTestMobile(id) {
  return request({
    url: '/mixun/admin/smsTestMobile/' + id,
    method: 'get'
  })
}

// 新增测试手机号
export function addSmsTestMobile(data) {
  return request({
    url: '/mixun/admin/smsTestMobile',
    method: 'post',
    data: data
  })
}

// 修改测试手机号
export function updateSmsTestMobile(data) {
  return request({
    url: '/mixun/admin/smsTestMobile',
    method: 'put',
    data: data
  })
}

// 删除测试手机号
export function delSmsTestMobile(id) {
  return request({
    url: '/mixun/admin/smsTestMobile/' + id,
    method: 'delete'
  })
}

// 导出测试手机号
export function exportSmsTestMobile(query) {
  return request({
    url: '/mixun/admin/smsTestMobile/export',
    method: 'post',
    responseType: 'blob',
    data: query
  })
}

