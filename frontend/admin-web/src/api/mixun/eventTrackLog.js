import request from '@/utils/request'

// 查询事件埋点数据列表
export function listEventTrackLog(query) {
  return request({
    url: '/mixun/admin/eventTrackLog/list',
    method: 'get',
    params: query
  })
}

// 查询事件埋点数据详细
export function getEventTrackLog(id) {
  return request({
    url: '/mixun/admin/eventTrackLog/' + id,
    method: 'get'
  })
}

// 新增事件埋点数据
export function addEventTrackLog(data) {
  return request({
    url: '/mixun/admin/eventTrackLog',
    method: 'post',
    data: data
  })
}

// 修改事件埋点数据
export function updateEventTrackLog(data) {
  return request({
    url: '/mixun/admin/eventTrackLog',
    method: 'put',
    data: data
  })
}

// 删除事件埋点数据
export function delEventTrackLog(id) {
  return request({
    url: '/mixun/admin/eventTrackLog/' + id,
    method: 'delete'
  })
}
