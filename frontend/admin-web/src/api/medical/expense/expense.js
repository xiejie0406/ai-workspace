import request from '@/api/medical/client'

// 定义公共的api 
const BASE_URL = '/medical-expense';

export default {
  // 查询用户和分页
  findMedicalExpenseByPageQuery(page, limit, searchObj) {
    return request({
      url: `${BASE_URL}/${page}/${limit}`,
      method: 'get',
      params: searchObj
    })
  },
  // 添加
  addMedicalExpense(medicalExpense) {
    return request({
      url: `${BASE_URL}/addMedicalExpense`,
      method: 'post',
      data: medicalExpense
    })
  },
  // 根据id去得到一个用户 
  findMedicalExpense(id) {
    return request({
      url: `${BASE_URL}/findMedicalExpense/${id}`,
      method: 'get'
    })
  },
  // 修改
  updateMedicalExpense(medicalExpense) {
    return request({
      url: `${BASE_URL}/updateMedicalExpense`,
      method: 'post',
      data: medicalExpense
    })
  },
  // 根据id去删除一个用户
  removeMedicalExpense(id) {
    return request({
      url: `${BASE_URL}/removeMedicalExpense/${id}`,
      method: 'delete'
    })
  },
  // 根据id数组批量删除元素
  removeMedicalExpenseByIds(ids) {
    return request({
      url: `${BASE_URL}/removeMedicalExpenseByIds`,
      method: 'delete',
      data: ids
    })
  },
}
