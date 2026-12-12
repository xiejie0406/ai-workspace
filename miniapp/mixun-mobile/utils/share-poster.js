// 微信端用原生 canvas 完成邀请海报；App/H5 保留原 renderjs 流程。
const imageInfo = src => new Promise((resolve, reject) => uni.getImageInfo({ src, success: resolve, fail: reject }))
export async function createWechatPoster(page) {
  const [background, code] = await Promise.all([imageInfo(page.shareBgImg), imageInfo(page.qrcodeImg)])
  const context = uni.createCanvasContext('mixun-invite-canvas', page)
  context.drawImage(background.path, 0, 0, 600, 900)
  context.setFillStyle('#ffffff')
  context.setFontSize(25)
  context.fillText(String(page.userInfo.nickname || '好友') + ' 邀请你', 45, 130)
  context.fillText('加入 ' + String(page.groupName || '') + ' 圈子', 45, 180)
  context.setFontSize(20)
  context.fillText(String(page.description || '').slice(0, 25), 45, 230)
  context.drawImage(code.path, 175, 370, 250, 250)
  await new Promise(resolve => context.draw(false, resolve))
  return new Promise((resolve, reject) => uni.canvasToTempFilePath({
    canvasId: 'mixun-invite-canvas', width: 600, height: 900, destWidth: 600, destHeight: 900,
    success: result => resolve(result.tempFilePath), fail: reject
  }, page))
}
