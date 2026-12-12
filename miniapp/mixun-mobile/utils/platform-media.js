// 微信/H5 的图片缓存；App 继续沿用原 plus.io 实现，不删除原平台能力。
const memory = new Map()
const safe = value => String(value).replace(/[^\w-]/g, '_')
function key(group, id) { return `${safe(group)}_${safe(id)}` }
function filePath(group, id) {
  // #ifdef MP-WEIXIN
  return `${wx.env.USER_DATA_PATH}/mixun_chat_${key(group, id)}.png`
  // #endif
  // #ifndef MP-WEIXIN
  return ''
  // #endif
}
export function cachedPicture(group, id) {
  const name = key(group, id)
  const path = filePath(group, id)
  if (path) {
    try { uni.getFileSystemManager().accessSync(path); return path } catch (_) { return '' }
  }
  return memory.get(name) || ''
}
export function cachePicture(data, group, id) {
  const path = filePath(group, id)
  if (path) {
    try {
      uni.getFileSystemManager().writeFileSync(path, data.replace(/^data:[^;]+;base64,/, ''), 'base64')
      return path
    } catch (_) { return data }
  }
  memory.set(key(group, id), data)
  return data
}
export function removePicture(group, id) {
  memory.delete(key(group, id))
  const path = filePath(group, id)
  if (path) { try { uni.getFileSystemManager().unlinkSync(path) } catch (_) { /* 已删除 */ } }
}
export function saveAvatar(url, group, user) {
  return new Promise((resolve, reject) => uni.downloadFile({
    url,
    success(result) {
      if (result.statusCode !== 200) { reject(new Error('头像缓存失败')); return }
      const name = `mixun:avatars:${safe(group)}`
      const all = uni.getStorageSync(name) || []
      const entry = { uid: user, url: result.tempFilePath }
      uni.setStorageSync(name, [...all.filter(item => item.uid !== user), entry])
      resolve(result.tempFilePath)
    }, fail: reject
  }))
}
