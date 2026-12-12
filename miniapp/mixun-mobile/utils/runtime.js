// 本地迁移默认值。部署时由同一组构建变量提供，源码不携带原服务地址和账号。
const env = import.meta.env || {}
export const runtime = Object.freeze({
  apiBase: (env.VITE_MIXUN_API_BASE || 'http://127.0.0.1:8096/mixun/api/').replace(/\/?$/, '/'),
  uploadUrl: env.VITE_MIXUN_UPLOAD_URL || 'http://127.0.0.1:8096/mixun/api/common/upload',
  socketUrl: env.VITE_MIXUN_SOCKET_URL || 'ws://127.0.0.1:8096/mixun/ws',
  resourceBase: env.VITE_MIXUN_RESOURCE_BASE || 'http://127.0.0.1:8096/mixun/resources',
  miniAppId: env.VITE_MIXUN_MINI_APP_ID || '',
  geoBase: env.VITE_MIXUN_GEO_BASE || '',
  paymentMode: 'MOCK',
  // 用户批准暂缓供应商接入；保留代码，不默认授权、发送短信或初始化原生 SDK。
  suppliers: Object.freeze({ sms: false, wechat: false, jiguang: false, tiktok: false, contentModeration: false })
})

export function supplierEnabled(name) { return runtime.suppliers[name] === true }
export function supplierDisabledError() {
  return Object.assign(new Error('该登录方式暂未启用，请使用账号密码登录'), { code: 'SUPPLIER_DISABLED' })
}
export function showSupplierDisabled() {
  uni.showToast({ title: supplierDisabledError().message, icon: 'none' })
}

// 旧代码中的外部地址改为本地同源资源入口，防止默认连接原项目。
export function localResource(path) {
  return `${runtime.resourceBase}/${String(path).replace(/^\/+/, '')}`
}
