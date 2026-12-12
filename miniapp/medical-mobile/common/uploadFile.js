import { uploadMedicalImage } from './request.js'

// 保留原调用入口，采用患者专属私有附件接口，不再访问旧文件服务器。
export default function uploadFile(file) {
  return uploadMedicalImage(typeof file === 'string' ? file : file.path || file.url)
}
