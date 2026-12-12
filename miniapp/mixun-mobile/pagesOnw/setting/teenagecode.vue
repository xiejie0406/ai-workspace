<template>
	<view class="normalBox" :class="{'dark':isDark == 1}">
		<view class="fs48 ml40 fwb title">请输入密码</view>
		<view class="fs24 mt8 ml40 c999">青少年模式的开启、退出，都需要输入独立密码</view>
		<view class="mt60">
			<u-message-input :dot-fill="true" 
			active-color="#8f60fc" 
			:inactive-color="isDark == 1 ? '#fff':'#181818'"
			@finish="finish"></u-message-input>
		</view>
		<view class="btbox tc">忘记密码？<view @click="resetCode" style="color: #8f60fc;display: inline-block;">申请重置</view></view>
		<!-- <view class="logoutBtn mt20" @click="resetCode">申请重置</view> -->
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	export default {
		data() {
			return {
				isTeenage:null,
			}
		},
		computed:{
			...mapGetters(['teenageCode','isDark'])
		},
		onLoad(e){
			this.isTeenage = e.isTeenage

		},
		onShow() {
			this.$tools.setThemeStyle(this.isDark)
		},
		methods: {
			finish(e) {
				if(this.isTeenage == 1){//已开启，设置密码关闭
					if(this.teenageCode && this.teenageCode == e){
						this.$store.dispatch('app/updateIsTeenageMode',0);
						uni.showToast({
							title: '退出成功',
							icon: 'none'
						})
						uni.navigateTo({
							url: '/pagesOnw/setting/index'
						})
					}else{
						uni.showToast({
							title: '密码错误',
							icon: 'none'
						})
					}
				}else{//未开，设置密码开启青少年模式
					if(!this.teenageCode){
						this.$store.dispatch('app/updateIsTeenageMode',1);
						this.$store.dispatch('app/updateTeenageCode',e);
						uni.showToast({
							title: '开启成功',
							icon: 'none'
						})
						uni.navigateTo({
							url: '/pagesOnw/setting/index'
						})
					}else if(this.teenageCode && this.teenageCode == e){
						this.$store.dispatch('app/updateIsTeenageMode',1);
						uni.showToast({
							title: '开启成功',
							icon: 'none'
						})
						uni.navigateTo({
							url: '/pagesOnw/setting/index'
						})
					}else{
						uni.showToast({
							title: '密码错误',
							icon: 'none'
						})
					}
					
				}

			},
			resetCode(){
				uni.showToast({
					title: '未写逻辑，只置空缓存密码',
					icon: 'none'
				})
				this.$store.dispatch('app/updateTeenageCode','');
			}
		}
	}
</script>

<style lang="scss" scoped>
	.normalBox{
		background: #fff;width: 100%;height: 100vh;position: relative;
		padding-top: 60rpx;
		.btbox{
			position: absolute;width: 100%;height: 100rpx;line-height: 100rpx;
			left: 0;bottom: 60rpx;
		}
		&.dark{
			background: #111111;
			.btbox,.title{
				color: #fff;
			}
		}
	}
</style>
