import request from '@/api/medical/client'

// 定义公共的api 
const BASE_URL = '/medical-record';

export default {
  // 查询用户和分页
  findMedicalRecordByPageQuery(page, limit, searchObj) {
    return request({
      url: `${BASE_URL}/${page}/${limit}`,
      method: 'get',
      params: searchObj
    })
  },
  // 添加
  addMedicalRecord(doctor_schedule) {
    return request({
      url: `${BASE_URL}/addMedicalRecord`,
      method: 'post',
      data: doctor_schedule
    })
  },
  // 根据id去得到一个用户 
  findMedicalRecord(id) {
    return request({
      url: `${BASE_URL}/findMedicalRecord/${id}`,
      method: 'get'
    })
  },
  // 修改
  updateMedicalRecord(doctor_schedule) {
    return request({
      url: `${BASE_URL}/updateMedicalRecord`,
      method: 'post',
      data: doctor_schedule
    })
  },
  // 根据id去删除一个用户
  removeMedicalRecord(id) {
    return request({
      url: `${BASE_URL}/removeMedicalRecord/${id}`,
      method: 'delete'
    })
  },
  // 根据id数组批量删除元素
  removeMedicalRecordByIds(ids) {
    return request({
      url: `${BASE_URL}/removeMedicalRecordByIds`,
      method: 'delete',
      data: ids
    })
  },
}
