<template>
	<view class="normalBox" :class="{'dark':isDark == 1}">
		<u-cell-group :border="false">
			<!-- <u-cell-item title="设置密码"></u-cell-item> -->
			<u-cell-item title="实名认证" @click="realAuth"
				hover-class="none"
				:border-bottom="false"
				:bg-color="isDark == 1 ? '#181818':'#fff'"
				:title-style="{color: isDark == 1 ? '#fff':'#000'}"
			></u-cell-item>
			<!-- <u-cell-item title="绑定邮箱"></u-cell-item> -->
		</u-cell-group>
		<view class="logoutBtn mt20" @click="toLogoff">注销账户</view>
		<u-modal ref="uModaltips"
			:async-close="true" 
			:show-cancel-button="true"
			v-model="show" 
			:content="content" 
			@confirm="confirm"
		></u-modal>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { logoff } from '@/api/login.js'
	export default {
		data() {
			return {
				show:false,
				title:'提示',
				content:'是否确认注销账户？'
			}
		},
		computed:{
			...mapGetters(['initialized','isDark'])
		},
		onShow() {
			this.$tools.setThemeStyle(this.isDark)
		},
		methods: {
			realAuth(){
				if(this.initialized){
					uni.navigateTo({
						url: '/pagesOnw/setting/authresult'
					})
				}else{
					uni.navigateTo({
						url: '/pagesOnw/setting/realauth'
					})
				}
				
				// uni.showToast({
				// 	title: '实名认证开发中～',
				// 	icon: 'none',
				// 	duration: 1000
				// })
			},
			toLogoff(){
				this.show = true
			},
			confirm(){
				logoff().then((res) => {
					this.show = false

					uni.removeStorageSync('token')
					uni.navigateTo({
						url: '/pagesOnw/login/login'
					})
				})
			}
		}
	}
</script>

<style lang="scss" scoped>
	.normalBox{
		background: #efefef;width: 100%;height: 100vh;
		.logoutBtn{
			width: 100%;height: 80rpx;line-height: 80rpx;text-align: center;
			background: #fff;
		}
		&.dark{
			background: #111111;
			.logoutBtn{
				background: #181818;color: #fff;
			}
		}
	}
</style>
