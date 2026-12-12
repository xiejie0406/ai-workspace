import request from '@/api/medical/client'

// 定义公共的api 
const BASE_URL = '/doctor-schedule';

export default {
  // 查询用户和分页
  findDoctorScheduleByPageQuery(page, limit, searchObj) {
    return request({
      url: `${BASE_URL}/${page}/${limit}`,
      method: 'get',
      params: searchObj
    })
  },
  // 添加
  addDoctorSchedule(doctor_schedule) {
    return request({
      url: `${BASE_URL}/addDoctorSchedule`,
      method: 'post',
      data: doctor_schedule
    })
  },
  // 根据id去得到一个用户 
  findDoctorSchedule(id) {
    return request({
      url: `${BASE_URL}/findDoctorSchedule/${id}`,
      method: 'get'
    })
  },
  // 修改
  updateDoctorSchedule(doctor_schedule) {
    return request({
      url: `${BASE_URL}/updateDoctorSchedule`,
      method: 'post',
      data: doctor_schedule
    })
  },
  // 根据id去删除一个用户
  removeDoctorSchedule(id) {
    return request({
      url: `${BASE_URL}/removeDoctorSchedule/${id}`,
      method: 'delete'
    })
  },
  // 根据id数组批量删除元素
  removeDoctorScheduleByIds(ids) {
    return request({
      url: `${BASE_URL}/removeDoctorScheduleByIds`,
      method: 'delete',
      data: ids
    })
  },
}
