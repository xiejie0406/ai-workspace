<template>
	<view>
		<u-modal v-model="showTips" :show-cancel-button="true" @confirm="getLocal" @cancel="showTips = false">
			<view class="ruleTips">
				<view>{{ tipstext }}</view>
			</view>
		</u-modal>
		<u-modal v-model="showLoadTips" @confirm="showLoadTips = false">
			<view class="ruleTips">
				<view>正在加载中，请稍后...</view>
			</view>
		</u-modal>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { checkOpenGPSServiceByAndroid } from '@/utils/openSettings.js'
	export default {
		props: ['tipstext'],
		data() {
			return {
				showTips: false,
				showLoadTips: false,
			};
		},
		computed:{
			...mapGetters(['latitude','longitude','isAgreeAddr','addrLoading'])
		},
		watch:{
			isAgreeAddr: {
				handler(newVal,oldValue){
					if(newVal){
						this.showLoadTips = false
						uni.startLocationUpdate({
							type:'wgs84',
						  success: res => {
							  uni.onLocationChange(function (res) {
								let param = Object.assign({},res)
								param.isagree = 1
								_this.$store.dispatch('app/updateLatAndLog', param);
							  });
						  },
						  fail: err => {
							  console.error('开启小程序接收位置消息失败：', err)
						  },
						  complete: msg => console.log('调用开启小程序接收位置消息 API 完成')
						});
					}
				},
				deep: true,
				immediate: true
			}
		},
		created() {
			if(this.addrLoading){
				this.showLoadTips = true
				this.showTips = false
			}else{
				this.showLoadTips = false
				this.showTips = true
			}
		},
		methods:{
			getLocal(){
				let _this = this

				this.$store.dispatch('app/updateAddrLoading', 1);
				uni.getLocation({
					type: 'wgs84',
					success: function (res) {

						let param = Object.assign({},res)
						param.isagree = 1
						_this.$store.dispatch('app/updateLatAndLog', param);
						_this.$store.dispatch('app/updateAddrLoading', 0);
						_this.showTips = false
						_this.showLoadTips = false
						// console.log('当前位置的经度：' + res.longitude);
						// console.log('当前位置的纬度：' + res.latitude);
					},
					fail: function (err) {

						_this.showTips = false
						_this.showLoadTips = true
						_this.getFail()
					}
				});
			},
			getFail(){
				let _this = this
				setTimeout(() => {
					_this.showLoadTips = false
					if(!_this.isAgreeAddr){
						uni.showModal({
							title: '提示',
							content: '需要开启定位权限才能使用附近聊，请前往设置中心开启。（如已授权使用，点下方取消按钮重新进入页面即可）',
							confirmText: '去开启',
							showCancel:true,
							success: function (res) {
								if (res.confirm) {

									_this.$store.dispatch('app/updateAddrLoading', 0);
									checkOpenGPSServiceByAndroid()
								} else{
									_this.getLocal()

								}
							}
						});
					}
				},3000)
			}
		}
	}
</script>

<style>
.ruleTips{
		padding: 20rpx 32rpx;font-size: 30rpx;box-sizing: border-box;text-align: center;
	}
</style>
