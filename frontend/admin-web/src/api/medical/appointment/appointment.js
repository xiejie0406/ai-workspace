import request from '@/api/medical/client'

// 定义公共的api 
const BASE_URL = '/admin/appointment';

export default {
  // 查询用户和分页
  getAppointmentPageInfo(page, limit, searchObj) {
    return request({
      url: `${BASE_URL}/${page}/${limit}`,
      method: 'get',
      params: searchObj
    })
  },
  // 添加用户
  saveAppointment(appointment) {
    return request({
      url: `${BASE_URL}/add1`,
      method: 'post',
      data: appointment
    })
  },
  // 根据id去得到一个用户 
  getAppointmentById(id) {
    return request({
      url: `${BASE_URL}/findById/${id}`,
      method: 'get'
    })
  },
  // 修改
  updateAppointment(appointment) {
    return request({
      url: `${BASE_URL}/update`,
      method: 'post',
      data: appointment
    })
  },
  // 根据id去删除一个用户
  removeAppointmentById(id) {
    return request({
      url: `${BASE_URL}/removeById/${id}`,
      method: 'delete'
    })
  },
  // 根据id数组批量删除元素
  bactchremoveId(ids) {
    return request({
      url: `${BASE_URL}/removeBatchByIds`,
      method: 'delete',
      data: ids
    })
  },
}
