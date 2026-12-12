import { medicalRequest } from './request.js'

// 保留原 uni-app/uView 调用方式，统一经过医疗请求边界，禁止使用旧 token 头。
const install = Vue => {
  Vue.prototype.$u.get = (url, data) => medicalRequest(url, 'GET', data)
  Vue.prototype.$u.post = (url, data) => medicalRequest(url, 'POST', data)
  Vue.prototype.$u.put = (url, data) => medicalRequest(url, 'PUT', data)
  Vue.prototype.$u.delete = (url, data) => medicalRequest(url, 'DELETE', data)
}

export default { install }
