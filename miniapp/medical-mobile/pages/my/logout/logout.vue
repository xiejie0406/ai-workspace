<template>
	<view>
		<view>
			<u-cell-group>
				<u-cell-item icon="rmb-circle" title="账号与安全"></u-cell-item>
			</u-cell-group>
		</view>

		<view class="u-m-t-20">
			<u-cell-group>
				<u-cell-item icon="star" title="青少年模式"></u-cell-item>
				<u-cell-item icon="photo" title="关怀模式"></u-cell-item>
			</u-cell-group>
		</view>

		<view class="u-m-t-30">
			<view style="margin-bottom: 8px;">
				<text style="margin-left: 10px;">隐私</text>
			</view>

			<u-cell-group>
				<u-cell-item icon="star" title="朋友权限"></u-cell-item>
				<u-cell-item icon="photo" title="个人信息与权限"></u-cell-item>
				<u-cell-item icon="coupon" title="个人信息收集清单"></u-cell-item>
				<u-cell-item icon="heart" title="第三方信息共享清单"></u-cell-item>
			</u-cell-group>
		</view>

		<view v-if="loginStatus" style="margin-top: 20px;">
			<u-button @click="logout" plain type="success">退出登录</u-button>
		</view>


	</view>
</template>

<script>
import { TOKEN_KEY, clearSession } from '@/common/request.js'
export default {
  data() { return { loginStatus: false } },
  onShow() { this.loginStatus = Boolean(uni.getStorageSync(TOKEN_KEY)) },
  methods: {
    logout() {
      uni.showModal({ content: '是否要退出登录', success: async result => {
        if (!result.confirm) return
        try { await this.$u.api.userLogout() } catch (error) { /* 离线时仍清除本机身份。 */ }
        clearSession()
        this.loginStatus = false
        uni.reLaunch({ url: '/pages/login/login' })
      } })
    }
  }
}
</script>

<style lang="scss">
	page {
		background-color: #ededed;
	}
</style>