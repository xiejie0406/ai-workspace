<template>
	<view class="setBox" :class="{'dark':isDark == 1}">
		<u-cell-group :border="false">
			<u-cell-item title="屏蔽黑名单" @click="toShieldList"
				hover-class="none"
				:bg-color="isDark == 1 ? '#181818':'#fff'"
				:title-style="{color: isDark == 1 ? '#fff':'#000'}"
			></u-cell-item>
			<u-cell-item title="账号安全" @click="toAccount" 
				hover-class="none"
				:bg-color="isDark == 1 ? '#181818':'#fff'"
				:title-style="{color: isDark == 1 ? '#fff':'#000'}"
			></u-cell-item>
			<u-cell-item title="关于" @click="toAbout" 
				hover-class="none"
				:bg-color="isDark == 1 ? '#181818':'#fff'"
				:title-style="{color: isDark == 1 ? '#fff':'#000'}"
			></u-cell-item>
			<u-cell-item title="青少年模式" v-if="openYouthModule" @click="setTeenageMode"
				hover-class="none"
				:arrow="false"
				:bg-color="isDark == 1 ? '#181818':'#fff'"
				:title-style="{color: isDark == 1 ? '#fff':'#000'}"
			>
				<template #right-icon><u-switch  v-model="isTeenager" active-color="#8f60fc"></u-switch></template>
			</u-cell-item>
			<u-cell-item title="主题风格" @click="setThemeStyleColor" 
				hover-class="none"
				:arrow="false"
				:border-bottom="false"
				:bg-color="isDark == 1 ? '#181818':'#fff'"
				:title-style="{color: isDark == 1 ? '#fff':'#000'}"
			>
				<template #right-icon><u-switch  v-model="checked" @change="setThemeStyleColor" active-color="#8f60fc"></u-switch></template>
			</u-cell-item>
		</u-cell-group>
		<view class="logoutBtn mt20" @click="toLogout">退出登录</view>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { logout } from '@/api/login.js'
	export default {
		data() {
			return {
				checked: false,
				isTeenager: false
			}
		},
		computed:{
			...mapGetters(['isDark','isTeenageMode','openYouthModule'])
		},
		watch:{
			isDark: {
				handler(newVal,oldValue){
					this.$tools.setThemeStyle(newVal)
					if(newVal){
						this.checked = true
					}else{
						this.checked = false
					}
				},
				deep: true,
				immediate: true
			},
			isTeenageMode: {
				handler(newVal,oldValue){
					if(newVal){
						this.isTeenager = true
					}else{
						this.isTeenager = false
					}
				},
				deep: true,
				immediate: true
			},
		},
		onShow() {
		},
		methods: {
			setThemeStyleColor(){
				this.checked = !this.checked
				this.$store.dispatch('app/updateIsDark',this.checked ? 1 : 0);
			},
			setTeenageMode(){
				uni.navigateTo({
					url: '/pagesOnw/setting/teenagecode?isTeenage='+this.isTeenageMode
				})
			},
			toAccount(){
				uni.navigateTo({
					url: '/pagesOnw/setting/account'
				})
			},
			toAbout(){
				uni.navigateTo({
					url: '/pagesOnw/setting/about'
				})
			},
			toShieldList(){
				uni.navigateTo({
					url: '/pagesOnw/setting/shieldlist'
				})
			},
			toLogout(){
				logout().then((res) => {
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
	.setBox{
		background: #efefef;width: 100%;height: 100vh;
		.logoutBtn{
			width: 100%;height: 80rpx;line-height: 80rpx;text-align: center;
			background: #fff;position: fixed;left: 0;bottom: 40rpx;
		}
		&.dark{
			background: #111111;
			.logoutBtn{
				background: #181818;color: #fff;
			}
			:deep(.u-border-bottom) {
				&::after{
					border-color: #111111;
				}
			}
		}
	}
</style>
