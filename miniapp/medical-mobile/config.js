// H5 开发通过 /api 代理访问当前若依；微信小程序请填写已确认的 HTTPS 服务地址。
// 不填写地址时禁止发送小程序网络请求，避免误连旧毕业设计服务器。
let serverBaseUrl = process.env.VUE_APP_MEDICAL_API_BASE_URL || ''
// #ifdef H5
serverBaseUrl = '/api'
// #endif

export default {
  serverBaseUrl,
  medicalPath: '/medical/app',
  timeout: 15000
}
