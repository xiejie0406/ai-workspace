import config from '@/config.js'

export const TOKEN_KEY = 'medicalToken'
export const USER_KEY = 'medicalUser'

export function clearSession() {
  uni.removeStorageSync(TOKEN_KEY)
  uni.removeStorageSync(USER_KEY)
  uni.removeStorageSync('patientIds')
}

// 医疗客户端复用若依 Bearer 身份；业务数据由 /medical/app 在服务端校验显式绑定与归属。
export default function request({ url, method = 'GET', data = {}, auth = true }) {
  return new Promise((resolve, reject) => {
    if (!config.serverBaseUrl) {
      const error = new Error('请先在 config.js 配置当前若依服务地址')
      uni.showToast({ title: error.message, icon: 'none' })
      reject(error)
      return
    }
    if (typeof url !== 'string' || !url.startsWith('/') || url.startsWith('//')) {
      reject(new Error('医疗接口必须使用站内路径'))
      return
    }
    const header = { 'content-type': 'application/json;charset=UTF-8' }
    const token = uni.getStorageSync(TOKEN_KEY)
    if (auth && token) header.Authorization = 'Bearer ' + token
    uni.request({
      url: config.serverBaseUrl.replace(/\/$/, '') + url,
      method,
      data,
      header,
      timeout: config.timeout,
      success(response) {
        const body = response.data
        const httpStatus = response.statusCode
        if (httpStatus >= 200 && httpStatus < 300 && body && Number(body.code) === 200) {
          resolve(body)
          return
        }
        const code = body && body.code ? Number(body.code) : httpStatus
        const message = (body && (body.msg || body.message)) || '医疗服务请求失败'
        if (code === 401 || httpStatus === 401) clearSession()
        uni.showToast({ title: message, icon: 'none', duration: 3000 })
        const error = new Error(message)
        error.code = code
        reject(error)
      },
      fail() {
        const error = new Error('无法连接当前若依服务，请检查地址和网络')
        uni.showToast({ title: error.message, icon: 'none' })
        reject(error)
      }
    })
  })
}

export function medicalRequest(url, method = 'GET', data = {}) {
  return request({ url: config.medicalPath + url, method, data })
}

export function uploadMedicalImage(filePath) {
  return new Promise((resolve, reject) => {
    if (!config.serverBaseUrl || !filePath) {
      const error = new Error('请先配置当前若依服务地址并选择图片')
      uni.showToast({ title: error.message, icon: 'none' })
      reject(error)
      return
    }
    uni.uploadFile({
      url: config.serverBaseUrl.replace(/\/$/, '') + config.medicalPath + '/uploads/image',
      filePath,
      name: 'file',
      header: { Authorization: 'Bearer ' + (uni.getStorageSync(TOKEN_KEY) || '') },
      timeout: config.timeout,
      success(response) {
        let body
        try { body = typeof response.data === 'string' ? JSON.parse(response.data) : response.data }
        catch (error) { body = null }
        if (response.statusCode >= 200 && response.statusCode < 300 && body && Number(body.code) === 200 && typeof body.data === 'string') {
          resolve(body)
          return
        }
        const code = body && body.code ? Number(body.code) : response.statusCode
        const message = (body && (body.msg || body.message)) || '图片上传失败，未保存附件地址'
        if (code === 401 || response.statusCode === 401) clearSession()
        uni.showToast({ title: message, icon: 'none' })
        reject(new Error(message))
      },
      fail() {
        const error = new Error('图片上传失败，请检查网络后重试')
        uni.showToast({ title: error.message, icon: 'none' })
        reject(error)
      }
    })
  })
}

export function unavailable(message) {
  uni.showToast({ title: message, icon: 'none', duration: 3000 })
  return Promise.reject(new Error(message))
}
