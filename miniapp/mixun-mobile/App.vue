<script>
	import { mapGetters,mapState } from 'vuex'
	import { getconfig } from 'api/login.js'
	export default {
		data(){
			return {
				isAgree: null
			}
		},
		computed:{
			...mapGetters(["latitude", "longitude","totalPrivateMsgs",'isDark','unreadMsgNums'])
		},
		watch:{
			unreadMsgNums: {
				handler(newVal,oldValue){
					let total = newVal || 0
					this.setTabbarNums(total)
					// 	uni.showToast({
					// 	    title: '监听到底部私信总数变化：'+total,
					// 	    duration: 3000,
					// 	    icon: "none"
					// 	})
					// console.log(total)
				},
				deep: true,
				immediate: true
			},
			totalPrivateMsgs: {
				handler(newVal,oldValue){
					let total = 0
					for (const i in newVal) {
					  total += newVal[i].length
					}
					// setTimeout(() => {
					// 	if(total > 0){
					// 		uni.setTabBarBadge({
					// 			index: 2,
					// 			text: String(total)
					// 		})
					// 	}else{
					// 		uni.removeTabBarBadge({
					// 			index: 2
					// 		})
					// 	}
					// },1000)
					
					console.log(total)
				},
				deep: true,
				immediate: true
			}
		},
		onShow: function() {
			this.setTabbarNums(this.unreadMsgNums)
		},
		onLaunch: function() {
			// #ifdef APP-PLUS
			  plus.screen.lockOrientation('portrait-primary')//强制竖屏
			  const platform = uni.getSystemInfoSync().osName
			  // 判断是不是ios，并且是否同意了隐私政策
			  let agree = uni.getStorageSync('agree')
			  this.isAgree = agree
			  if (platform === 'android' || agree) {
				// #ifdef APP-PLUS
					plus.navigator.closeSplashscreen() // 关闭启动页
					this.getSysInfo()
				// #endif
			  } else {
				// ios单独进行隐私政策验证
				uni.navigateTo({
				  url: "/pages/index/iosinit",
				  success() {
					// #ifdef APP-PLUS
					plus.navigator.closeSplashscreen() // 关闭启动页，解决先跳转首页再显示隐私政策的问题
					// #endif
				  }
				})
			  }
			// #endif
		},
		methods:{
			setTabbarNums(total){
				if(total > 0){
					uni.setTabBarBadge({
						index: 2,
						text: String(total)
					})
				}else{
					uni.removeTabBarBadge({
						index: 2
					})
				}
			},
			getApi(){
				getconfig({group:''}).then((res) => {
					console.log(res)
				})
			},
			getSysInfo(){
                // 仅保留平台与版本信息；广告设备标识不再采集或上报。
                uni.getSystemInfo({
                    success: ({osName, appWgtVersion}) => {
                        const args = { os: osName === 'android' ? 1 : 2,
                            deviceType: osName === 'android' ? 1 : 2, ver: appWgtVersion }
                        uni.setStorageSync('comparams', JSON.stringify(args))
                        this.getApi()
                    }
                })
            }
		}
	}
</script>

<style lang="scss">
	@import "uview-ui/index.scss";
	@import "common/common.scss"
</style>
