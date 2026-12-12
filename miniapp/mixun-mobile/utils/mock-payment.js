import { apiResquest } from './requests.js'

export const confirmMockPayment = orderId => apiResquest({
  url: 'wallet/mock-confirm', method: 'POST', data: { orderId }
})
export const cancelMockPayment = orderId => apiResquest({
  url: 'wallet/mock-cancel', method: 'POST', data: { orderId }
})

export async function completeMockPayment(orderId) {
  if (!orderId) throw new Error('模拟订单缺少订单号，请重试下单')
  const answer = await new Promise(resolve => uni.showModal({
    title: '模拟支付',
    content: '仅更新测试余额或会员权益，不扣款、不转账。是否确认模拟支付？',
    confirmText: '确认模拟', cancelText: '取消订单',
    success: resolve,
    fail: () => resolve({ confirm: false })
  }))
  if (!answer.confirm) {
    await cancelMockPayment(orderId)
    uni.showToast({ title: '模拟订单已取消', icon: 'none' })
    return false
  }
  await confirmMockPayment(orderId)
  uni.$emit('mixun:wallet-updated')
  uni.showToast({ title: '模拟支付成功', icon: 'success' })
  return true
}
