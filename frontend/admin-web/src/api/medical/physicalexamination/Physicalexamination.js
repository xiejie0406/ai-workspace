import request from '@/api/medical/client'

// 定义公共的api 
const BASE_URL = '/physicalexamination';

export default {

  // 查询所有
  findAll() {
    return request({
      url: `${BASE_URL}/findAll`,
      method: 'get',
    })
  },
  // 查询用户和分页
  findPhysicalExaminationByPageQuery(page, limit, searchObj) {
    return request({
      url: `${BASE_URL}/${page}/${limit}`,
      method: 'get',
      params: searchObj
    })
  },
  // 添加
  addPhysicalExamination(physicalExamination) {
    return request({
      url: `${BASE_URL}/add`,
      method: 'post',
      data: physicalExamination
    })
  },
  // 根据id去得到一个用户 
  findPhysicalExamination(id) {
    return request({
      url: `${BASE_URL}/findById/${id}`,
      method: 'get'
    })
  },
  // 修改
  updatePhysicalExamination(physicalExamination) {
    return request({
      url: `${BASE_URL}/update`,
      method: 'post',
      data: physicalExamination
    })
  },
  // 根据id去删除一个用户
  removePhysicalExamination(id) {
    return request({
      url: `${BASE_URL}/removeById/${id}`,
      method: 'delete'
    })
  },
  // 根据id数组批量删除元素
  removePhysicalExaminationByIds(ids) {
    return request({
      url: `${BASE_URL}/removeBatchByIds`,
      method: 'delete',
      data: ids
    })
  },
}
