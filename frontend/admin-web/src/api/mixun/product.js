import request from '@/utils/request'

// 查询充值商品配置列表
export function listProduct(query) {
  return request({
    url: '/mixun/admin/product/list',
    method: 'get',
    params: query
  })
}

// 查询充值商品配置详细
export function getProduct(id) {
  return request({
    url: '/mixun/admin/product/' + id,
    method: 'get'
  })
}

// 新增充值商品配置
export function addProduct(data) {
  return request({
    url: '/mixun/admin/product',
    method: 'post',
    data: data
  })
}

// 修改充值商品配置
export function updateProduct(data) {
  return request({
    url: '/mixun/admin/product/changestatus',
    method: 'put',
    data: data
  })
}

// 删除充值商品配置
export function delProduct(id) {
  return request({
    url: '/mixun/admin/product/' + id,
    method: 'delete'
  })
}
