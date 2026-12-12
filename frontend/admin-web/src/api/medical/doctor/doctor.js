import request from '@/api/medical/client'

// 定义公共的api 
const BASE_URL = '/admin/doctor';

export default {
  // 查询用户和分页
  getDoctorPageInfo(page, limit, searchObj) {
    return request({
      url: `${BASE_URL}/${page}/${limit}`,
      method: 'get',
      params: searchObj
    })
  },
  // 添加用户
  saveDoctor(doctor) {
    return request({
      url: `${BASE_URL}/add`,
      method: 'post',
      data: doctor
    })
  },
  // 根据id去得到一个用户 
  getDoctorById(id) {
    return request({
      url: `${BASE_URL}/findById/${id}`,
      method: 'get'
    })
  },
  // 导出
  exportExel() {
    return request({
      url: `${BASE_URL}/getExcel1`,
      method: 'get',
    })
  },
  // 修改
  updateDoctor(doctor) {
    return request({
      url: `${BASE_URL}/update`,
      method: 'post',
      data: doctor
    })
  },
  // 根据id去删除一个用户
  removeDoctorById(id) {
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
