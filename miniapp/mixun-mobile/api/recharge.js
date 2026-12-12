import { apiResquest } from '../utils/requests.js'
import { runtime, supplierEnabled } from '../utils/runtime.js'
// 专用模拟提现接口：金额单位为正整数元，不调用真实绑定或出款。
export const mockWithdraw = data => apiResquest({ url: 'wallet/mock-withdraw', method: 'POST', data })
//商品列表
export const getProductList  = () => {
    return apiResquest({
        url: 'rechargeProduct/productList',
        method: 'POST'
    })
}
//消费记录列表
export const getConsumeList  = (data) => {
    return apiResquest({
        url: 'wallet/consume/list',
        method: 'POST',
		data: data
    })
}
//下单
export const createOrder  = (data) => {
    return apiResquest({
        url: 'wallet/recharge',
        method: 'POST',
		data: { ...data, rechargeChannel: 99 }
    })
}
// 保留真实提现契约（正整数元）；本轮模拟模式禁止进入真实出款链路。
export const withdraw  = (data) => {
    if (runtime.paymentMode === 'MOCK') {
        return Promise.reject(new Error('当前仅支持模拟提现，请使用模拟提现入口'))
    }
    return apiResquest({
        url: 'wallet/withdrawV2',
        method: 'POST',
		data: data
    })
}
//支付宝绑定账号
export const getAlipayBind  = () => {
    return apiResquest({
        url: 'security/alipayBind',
        method: 'POST'
    })
}
//支付宝提现认证
export const withdrawAlipayAuth  = (data) => {
    return apiResquest({
        url: 'security/withdrawAuth',
        method: 'POST',
		data: data
    })
}
//发送短信
export const sendSms = (data) => {
    if (!supplierEnabled('sms')) return Promise.reject(new Error('短信服务暂未启用'))
    return apiResquest({
        url: 'sms/send',
        method: 'POST',
		data: data
    })
}
//苹果支付
export const iospayValid = (data) => {
    return apiResquest({
        url: 'applePay/paySuccess',
        method: 'POST',
		data: data
    })
}
