import request from '@/utils/request'


// 查询平台字典配置列表
export function listAppDictionary(query) {
  return request({
    url: '/mixun/admin/appDictionary/list',
    method: 'get',
    params: query
  })
}

// 查询平台字典配置详细
export function getAppDictionary(id) {
  return request({
    url: '/mixun/admin/appDictionary/' + id,
    method: 'get'
  })
}

// 新增平台字典配置
export function addAppDictionary(data) {
  return request({
    url: '/mixun/admin/appDictionary',
    method: 'post',
    data: data
  })
}

// 修改平台字典配置
export function updateAppDictionary(data) {
  return request({
    url: '/mixun/admin/appDictionary',
    method: 'put',
    data: data
  })
}

// 删除平台字典配置
export function delAppDictionary(id) {
  return request({
    url: '/mixun/admin/appDictionary/' + id,
    method: 'delete'
  })
}

// 导出平台字典配置
export function exportAppDictionary(query) {
  return request({
    url: '/mixun/admin/appDictionary/export',
    method: 'post',
    responseType: 'blob',
    data: query
  })
}
// 导出平台字典配置
export function refreshCacheAppDictionary() {
  return request({
    url: '/mixun/admin/appDictionary/refreshCache',
    method: 'delete'
  })
}
