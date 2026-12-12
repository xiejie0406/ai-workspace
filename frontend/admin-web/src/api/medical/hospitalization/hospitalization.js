import request from '@/api/medical/client'

/*
菜单管理相关的API请求函数
*/
const BASE_URL = '/admin/hospitalization'

export default {

    // 查询用户和分页
    gethospitalizationPageInfo(page, limit, searchObj) {
        return request({
            url: `${BASE_URL}/${page}/${limit}`,
            method: 'get',
            params: searchObj
        })
    },
    /*
    删除
    */
    removeById(id) {
        return request({
            url: `${BASE_URL}/removeById/${id}`,
            method: "delete"
        })
    },

    /*
    保存
    */
    save(patient) {
        return request({
            url: `${BASE_URL}/add`,
            method: "post",
            data: patient
        })
    },

    /*
    更新
    */
    updateById(update) {
        return request({
            url: `${BASE_URL}/update`,
            method: "post",
            data: update
        })
    },

    //根据id组删除用户
    bactchremoveId(ids) {
        return request({
            url: `${BASE_URL}/removeBatchByIds`,
            method: 'delete',
            data: ids
        })
    },

    // 根据id去得到一个用户 
    gethospitalizationById(id) {
        return request({
            url: `${BASE_URL}/findById/${id}`,
            method: 'get'
        })
    },

}