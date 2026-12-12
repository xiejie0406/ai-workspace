<template>
  <view class="t-login">
    <view class="t-b">欢迎回来！</view>
    <view class="t-b2">智慧医疗 · 使用若依账号登录</view>
    <form class="cl" @submit="login">
      <view class="t-a">
        <u-icon name="account" color="#5677fc" size="38"></u-icon>
        <view class="line"></view>
        <input v-model="username" name="username" placeholder="请输入若依用户名" maxlength="30" />
      </view>
      <view class="t-a">
        <u-icon name="lock" color="#5677fc" size="38"></u-icon>
        <view class="line"></view>
        <input v-model="password" name="password" password placeholder="请输入密码" maxlength="64" />
      </view>
      <view v-if="captchaEnabled" class="t-a captcha-row">
        <input v-model="code" placeholder="请输入图形验证码" maxlength="8" />
        <image :src="captchaImage" mode="aspectFit" @tap="loadCaptcha"></image>
      </view>
      <button form-type="submit" :loading="submitting" :disabled="submitting || loadingCaptcha">登 录</button>
      <navigator url="/pages/register/register" class="auth-link">前往注册</navigator>
      <view class="auth-note">账号需关联医疗档案后才能访问个人医疗数据。短信及微信登录尚未接入。</view>
    </form>
  </view>
</template>

<script>
import { TOKEN_KEY, USER_KEY, clearSession } from '@/common/request.js'

export default {
  data() {
    return {
      username: '', password: '', code: '', uuid: '', captchaImage: '',
      captchaEnabled: true, loadingCaptcha: false, submitting: false
    }
  },
  mounted() {
    this.loadCaptcha()
  },
  methods: {
    async loadCaptcha() {
      this.loadingCaptcha = true
      try {
        const result = await this.$u.api.getCaptcha()
        this.captchaEnabled = result.captchaEnabled !== false
        this.uuid = result.uuid || ''
        this.captchaImage = result.img ? 'data:image/gif;base64,' + result.img : ''
        this.code = ''
      } catch (error) {
        this.captchaImage = ''
      } finally {
        this.loadingCaptcha = false
      }
    },
    async login() {
      if (this.submitting) return
      if (!this.username.trim() || !this.password || (this.captchaEnabled && !this.code)) {
        uni.showToast({ title: '请完整填写账号、密码及验证码', icon: 'none' })
        return
      }
      this.submitting = true
      clearSession()
      try {
        const result = await this.$u.api.userLogin({
          username: this.username.trim(), password: this.password, code: this.code, uuid: this.uuid
        })
        if (!result.token) throw new Error('登录接口未返回有效令牌')
        uni.setStorageSync(TOKEN_KEY, result.token)
        const profile = await this.$u.api.getInfo()
        uni.setStorageSync(USER_KEY, profile.data)
        this.password = ''
        uni.reLaunch({ url: '/pages/index/index' })
      } catch (error) {
        clearSession()
        uni.showToast({ title: error.message || '登录失败，请重试', icon: 'none', duration: 3000 })
        await this.loadCaptcha()
      } finally {
        this.submitting = false
      }
    }
  }
}
</script>

<style scoped>
.t-login { width: 650rpx; margin: 0 auto; padding-top: 110rpx; }
.t-b { font-size: 54rpx; font-weight: bold; color: #303133; }
.t-b2 { font-size: 28rpx; color: #909399; margin-top: 24rpx; margin-bottom: 70rpx; }
.t-a { display: flex; align-items: center; min-height: 100rpx; margin-bottom: 32rpx; border-bottom: 1rpx solid #e5e5e5; }
.t-a input { flex: 1; min-width: 0; font-size: 30rpx; }
.line { height: 34rpx; width: 1rpx; background: #ddd; margin: 0 24rpx; }
.captcha-row image { width: 200rpx; height: 80rpx; }
button { background: #5677fc; color: #fff; border-radius: 50rpx; margin-top: 50rpx; }
.auth-link { color: #5677fc; margin: 35rpx 0; }
.auth-note { color: #909399; font-size: 24rpx; line-height: 1.8; }
</style>
