import request from '@/api/medical/client'

// 定义公共的api 
const BASE_URL = '/echarts';

export default {

    getDoctor() {
        return request({
            url: `${BASE_URL}/getDoctor`,
            method: 'get'
        })
    },
    getNucleic() {
        return request({
            url: `${BASE_URL}/getNucleic`,
            method: 'get'
        })
    },
    getAppointment() {
        return request({
            url: `${BASE_URL}/getAppointment`,
            method: 'get'
        })
    },
    

}