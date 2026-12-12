import { apiResquest } from '../utils/requests.js'
import { supplierEnabled } from '../utils/runtime.js'
//提交答题
export const addAnswer  = (data) => {
    return apiResquest({
        url: 'qa/answer',
        method: 'POST',
		data: data
    })
}
//我的问答列表
export const getMyQuestionList  = (data) => {
    return apiResquest({
        url: 'qa/list',
        method: 'POST',
		data: data
    })
}
//对方问答列表
export const getOtherQuestionList  = (data) => {
    return apiResquest({
        url: 'qa/listOther',
        method: 'POST',
		data: data
    })
}
//问答添加
export const addQuestion  = (data) => {
    if (Number(data?.status) === 1 && !supplierEnabled('contentModeration')) {
        return Promise.reject(new Error('内容审核暂未启用，可保存草稿'))
    }
    return apiResquest({
        url: 'qa/save',
        method: 'POST',
		data: data
    })
}
