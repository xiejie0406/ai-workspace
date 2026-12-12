import { runtime } from '@/utils/runtime.js'

// const baseUrl = runtime.apiBase
// const baseUrl = runtime.apiBase
const baseUrl = runtime.apiBase

function request (otertion) {
	return new Promise ((resolve,rejsect)=>{
		uni.request({
			url:baseUrl + otertion.url,
			method:otertion.method,
			data:otertion.data,
			header:{
				'token': uni.getStorageSync('token'),
                'X-App-Token': uni.getStorageSync('token'),
                Authorization: 'Bearer ' + (uni.getStorageSync('token') || '')
			},
			success(res) {
				resolve(res)
			},
			fail(res) {
				rejsect(res)
			}
		})
	})
}
export default request
