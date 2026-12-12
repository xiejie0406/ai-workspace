import { runtime } from '@/utils/runtime.js'
//封装请求文件
export const api = runtime.apiBase

export function post(url, params, loading) {
	if (loading) {
		uni.showLoading({
			title: loading,
		})
	}
	if (!params) {
		params = {}
	}
	let token = uni.getStorageSync('token') || '';
	// params.uid = token
	let path = url
	if (!path.startsWith('http')) {
		path = api + url
	}
	return new Promise((resolve, reject) => {
		uni.request({
			url: path,
			method: "POST",
			data: params,
			header: {
				// 'Content-Type': 'application/x-www-form-urlencoded',
				'Content-Type': 'application/json;charset=utf-8',
				token: token,
                'X-App-Token': token,
                Authorization: 'Bearer ' + token
			},
			success: (res) => {
				if (loading) {
					uni.hideLoading()
				}
				
				if (res.statusCode == 200) {
					switch (res.data.status) {
						case '401':
						case '-2':
							var routes = getCurrentPages()
							var curRoute = routes[routes.length - 1].route
							if (curRoute != 'pages/login/loginPage') {
								uni.navigateTo({
									url: '/pages/login/loginPage',
									fail: (loginErr) => {

									}
								})
							}
							break
						case '500':
							reject("网络错误：" + res.data.status)
							break
						default:
							resolve(res.data)
							break
					}
				} else if (res.statusCode == 401) {
					var routes = getCurrentPages()
					var curRoute = routes[routes.length - 1].route
					if (curRoute != 'pages/login/loginPage') {
						uni.navigateTo({
							url: '/pages/login/loginPage',
							fail: (loginErr) => {

							}
						})
					}
				} else {
					reject("网络错误：" + res.statusCode)
				}
			},
			fail: (err) => {
				if (loading) {
					uni.hideLoading()
				}
				reject(err.data.msg)
			},
			complete() {
				 
			}
		})
	})
}

export function get(url, params, loading) {
	if (loading) {
		uni.showLoading({
			'title': loading
		})
	}
	if (!params) {
		params = {}
	}
	let token = uni.getStorageSync('token') ? uni.getStorageSync('token') : '';
	params.user_token = token

	let path = url
	if (!path.startsWith('http')) {
		path = api + url
	}

	return new Promise((resolve, reject) => {
		let requestBody = {
			url: path,
			method: "GET",
			data: params,
			header: {
				'Content-Type': 'application/json;charset=utf-8',
				'token': token,
                'X-App-Token': token,
                Authorization: 'Bearer ' + token
			},
			success: (res) => {
				if (loading) {
					uni.hideLoading()
				}
				if (res.statusCode == 200) {
					switch (res.data.status) {
						case '401':
						case '-2':
							var routes = getCurrentPages()
							var curRoute = routes[routes.length - 1].route
							if (curRoute != 'pages/login/loginPage') {
								uni.navigateTo({
									url: '/pages/login/loginPage',
									fail: (loginErr) => {

									}
								})
							}
							break
						case '500':
							reject("网络错误：" + res.data.status)
							break
						default:
							resolve(res.data)
							break
					}
				} else if (res.statusCode == 401) {
					var routes = getCurrentPages()
					var curRoute = routes[routes.length - 1].route
					if (curRoute != 'pages/login/loginPage') {
						uni.navigateTo({
							url: '/pages/login/loginPage',
							fail: (loginErr) => {

							}
						})
					}
				} else {
					reject("网络错误：" + res.statusCode)
				}
			},
			fail: (err) => {
				if (loading) {
					uni.hideLoading();
				}
				reject(err)
			},
			complete() {
				if (loading) {
					uni.hideLoading();
				}
			}
		}
		uni.request(requestBody)
	})
}


// let net = {







// }
export default {
	post,
	get,
	api
}
