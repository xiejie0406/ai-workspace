import { apiResquest } from '../utils/requests.js'
import { supplierEnabled, supplierDisabledError } from '../utils/runtime.js'
import { aesEncrypt,aesDecrypt } from '@/utils/jsencrypt.js';

export function login (data) {
	if (!supplierEnabled('wechat')) return Promise.reject(supplierDisabledError())
	return apiResquest({
		url:'user/wxlogin',
		method:'post',
		data: data,
	})
}
export function wxApplogin (data) {
	if (!supplierEnabled('wechat')) return Promise.reject(supplierDisabledError())
	return apiResquest({
		url:'user/loginByWx',
		method:'post',
		data: data,
	})
}
export function jvApplogin (data) {
	if (!supplierEnabled('jiguang')) return Promise.reject(supplierDisabledError())
	return apiResquest({
		url:'user/jvlogin',
		method:'post',
		data: data,
	})
}
export function tellogin(query){
	if (!supplierEnabled('sms')) return Promise.reject(supplierDisabledError())
	return apiResquest({
		url: 'user/login',
		method: 'POST',
		data: query
	})
}
//抖音登录
export function tklogin (data) {
	if (!supplierEnabled('tiktok')) return Promise.reject(supplierDisabledError())
	let a = aesEncrypt(JSON.stringify({ miniAppId:'' }))
	let b = aesDecrypt(a)


	return apiResquest({
		url:'user/tiktokLogin',
		method:'post',
		header: {
			'x-app-common': aesEncrypt(JSON.stringify({ miniAppId:'' }))
		},
		data: data,
	})
}
export function initUser(data){
	if (!supplierEnabled('wechat')) return Promise.reject(supplierDisabledError())
	return apiResquest({
		url:'user/wxUserInfo/modify',
		method:'post',
		data: data,
	})
}
//发短信
export function sendSms(query){
	if (!supplierEnabled('sms')) return Promise.reject(supplierDisabledError())
    return apiResquest({
        url: 'sms/send',
        method: 'POST',
		data: query
    })
}
//退出登录
export function logout(){
    return apiResquest({
        url: 'user/logout',
        method: 'POST'
    })
}
//注销账户
export function logoff(){
    return apiResquest({
        url: 'user/account/cancel',
        method: 'POST'
    })
}
//字典配置
export function getconfig(data){
    return apiResquest({
        url: 'app/config',
        method: 'POST',
		data: data
    })
}
