import request from '@/utils/request'


// 查询用户身份证认证信息列表
export function listUserAuthInfo(query) {
  return request({
    url: '/mixun/admin/userAuthInfo/list',
    method: 'get',
    params: query
  })
}

// 查询用户身份证认证信息详细
export function getUserAuthInfo(id) {
  return request({
    url: '/mixun/admin/userAuthInfo/' + id,
    method: 'get'
  })
}

// 新增用户身份证认证信息
export function addUserAuthInfo(data) {
  return request({
    url: '/mixun/admin/userAuthInfo',
    method: 'post',
    data: data
  })
}

// 修改用户身份证认证信息
export function updateUserAuthInfo(data) {
  return request({
    url: '/mixun/admin/userAuthInfo',
    method: 'put',
    data: data
  })
}

// 删除用户身份证认证信息
export function delUserAuthInfo(id) {
  return request({
    url: '/mixun/admin/userAuthInfo/' + id,
    method: 'delete'
  })
}

// 导出用户身份证认证信息
export function exportUserAuthInfo(query) {
  return request({
    url: '/mixun/admin/userAuthInfo/export',
    method: 'post',
    responseType: 'blob',
    data: query
  })
}

// 身份证照片审核状态修改
export function changeidCardAuditStatus(id, idCardAuditStatus) {
  const data = {
      id,
      idCardAuditStatus
  }
  return request({
    url: '/mixun/admin/userAuthInfo/changeidCardAuditStatus',
    method: 'put',
    data: data
  })
}
// 视频审核状态修改
export function changevideoAuditStatus(id, videoAuditStatus) {
  const data = {
      id,
      videoAuditStatus
  }
  return request({
    url: '/mixun/admin/userAuthInfo/changevideoAuditStatus',
    method: 'put',
    data: data
  })
}
// 拍照认证图片审核状态修改
export function changepictureAuditStatus(id, pictureAuditStatus) {
  const data = {
      id,
      pictureAuditStatus
  }
  return request({
    url: '/mixun/admin/userAuthInfo/changepictureAuditStatus',
    method: 'put',
    data: data
  })
}
