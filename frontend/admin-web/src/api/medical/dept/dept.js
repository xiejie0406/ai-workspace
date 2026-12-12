import request from '@/api/medical/client'

// 定义公共的api 
const BASE_URL = '/admin/dept';

export default {
  // 查询用户和分页
  getDeptPageInfo(page, limit, searchObj) {
    return request({
      url: `${BASE_URL}/${page}/${limit}`,
      method: 'get',
      params: searchObj
    })
  },
  // 添加用户
  saveDept(dept) {
    return request({
      url: `${BASE_URL}/add`,
      method: 'post',
      data: dept
    })
  },
  // 根据id去得到一个用户 
  getDeptById(id) {
    return request({
      url: `${BASE_URL}/findById/${id}`,
      method: 'get'
    })
  },
  // 修改
  updateDept(dept) {
    return request({
      url: `${BASE_URL}/update`,
      method: 'post',
      data: dept
    })
  },
  // 根据id去删除一个用户
  removeDeptById(id) {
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
