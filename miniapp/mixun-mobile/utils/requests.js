import { config,getParams } from './config.js'

 
export const apiResquest = (prams) => { //prams 为我们需要调用的接口API的参数 下面会贴具体代码
	let args = getParams()
	
    // 判断请求类型
    let headerData = {
        'content-type': 'application/json',
		'x-app-common': JSON.stringify(args)
    }
	if(prams.header){
		headerData = Object.assign(headerData,prams.header)
	}
    if(uni.getStorageSync('token')){
		headerData['X-App-Token'] = uni.getStorageSync('token')
        headerData.Authorization = 'Bearer ' + uni.getStorageSync('token')
	}
	
    return new Promise((resolve, reject) => {
		let baseUrl = prams.baseUrl || config.baseUrl
        let url = baseUrl + prams.url; //请求的网络地址和局地的api地址组合
        // uni.showLoading({
        //     title: '加载中',
        //     mask: true
        // })
		
        return uni.request({
            url: url,
            data: prams.data,
            method: prams.method,
            header: headerData,
            success: (res) => {
				uni.hideLoading()
                if (![config.successCode, 200].includes(res.data.code)) {
                    uni.showToast({
                        title: res.data.msg || res.data.error,
                        duration: 2000,
                        icon: "none"
                    })
					if(res.data.code === config.unauthorized){
						uni.removeStorageSync('token')
						// #ifdef APP-PLUS
							uni.navigateTo({
								url: "/pagesOnw/login/login"
							})
						// #endif
						// #ifndef APP-PLUS
							uni.switchTab({
								url: "/pages/tabber/My/My"
							})
						// #endif
					}
					reject(res.data);
                }else{
					resolve(res.data);
				}
            },
            fail: (err) => {
                reject(err);


				setTimeout(() => {
					uni.hideLoading()
				},2000)
            },
            complete: () => {
				setTimeout(() => {
					uni.hideLoading()
				},2000)
            }
        });
    })
}
