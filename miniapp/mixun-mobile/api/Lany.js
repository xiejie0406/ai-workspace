import request from '../utils/request.js'
// import tools from '@/common/tools.js'
export function AuthorizedLogin (data) {
	return request({
		url:'/api/userinfo/login',
		method:'POST',
		data: data,
		
	})
}

 export function Getunionid(data){
	 return request({
	 	url:'/api/userinfo/getunionid',
	 	method:'post',
	 	data: data,
	 })
 }

// 获取手机号
export function GetMobileNumber (data) {
	return request({
		url:'/api/userinfo/getPhone',
		method:'post',
		data: data,
	})
}
