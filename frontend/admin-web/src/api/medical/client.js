import request from '@/utils/request'

// 仅适配旧医疗业务路径；身份、错误处理及网络实例沿用若依。
export default function medicalRequest(config) {
  return request({ ...config, url: '/medical/legacy' + config.url })
}

export async function medicalUpload(options, path, field, page) {
  const data = new FormData()
  data.append(field, options.file)
  try {
    const result = await medicalRequest({ url: path, method: 'post', data, headers: { 'Content-Type': undefined } })
    return result
  } catch (error) {
    page.loading = false
    throw error
  }
}

export async function downloadDoctors() {
  const blob = await medicalRequest({ url: '/admin/doctor/getExcel1', method: 'get', responseType: 'blob', preserveBusinessError: true })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = '医生表.xlsx'
  link.click()
  URL.revokeObjectURL(url)
}
