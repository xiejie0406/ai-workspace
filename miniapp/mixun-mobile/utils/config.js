import { runtime } from './runtime.js'
const config = { baseUrl: runtime.apiBase, successCode: 0, successUploadCode: 200, unauthorized: 401, openYouthModule: 0 }
const getParams = () => {
  let params = {}
  try { params = JSON.parse(uni.getStorageSync('comparams') || '{}') } catch (_) { /* 旧缓存不可读时使用安全缺省 */ }
  // 清除原广告链缓存标识，不触碰账号、会话和业务缓存。
  for (const key of ['imei', 'imsi', 'oaid', 'mac', 'deviceId', 'brand', 'model']) delete params[key]
  for (const key of ['imei', 'mac', 'getDevice']) uni.removeStorageSync(key)
  uni.setStorageSync('comparams', JSON.stringify(params))
  params.platType = 1
  params.miniAppId = runtime.miniAppId
  // #ifdef APP-PLUS
  params.platType = 4
  // #endif
  return params
}
export { config, getParams }
