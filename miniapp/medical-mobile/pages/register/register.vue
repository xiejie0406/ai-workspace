<template>
  <view class="register-container">
    <view class="main-title">注册若依账号</view>
    <view class="sub-title">是否允许注册由当前平台配置决定；注册后仍需关联医疗档案。</view>
    <view class="input-group"><input v-model="username" placeholder="请输入用户名" maxlength="30" /></view>
    <view class="input-group"><input v-model="password" placeholder="请输入密码" password maxlength="64" /></view>
    <view class="input-group"><input v-model="confirmPassword" placeholder="请再次输入密码" password maxlength="64" /></view>
    <view v-if="captchaEnabled" class="input-group captcha-row">
      <input v-model="code" placeholder="请输入图形验证码" maxlength="8" />
      <image :src="captchaImage" mode="aspectFit" @tap="loadCaptcha"></image>
    </view>
    <button :loading="submitting" :disabled="submitting || loadingCaptcha" @tap="register">注册</button>
    <navigator url="/pages/login/login">返回登录</navigator>
  </view>
</template>
<script>
export default {
  data() {
    return { username: '', password: '', confirmPassword: '', code: '', uuid: '',
      captchaEnabled: true, captchaImage: '', loadingCaptcha: false, submitting: false }
  },
  onLoad() { this.loadCaptcha() },
  methods: {
    async loadCaptcha() {
      this.loadingCaptcha = true
      try {
        const result = await this.$u.api.getCaptcha()
        this.captchaEnabled = result.captchaEnabled !== false
        this.captchaImage = result.img ? 'data:image/gif;base64,' + result.img : ''
        this.uuid = result.uuid || ''
        this.code = ''
      } catch (error) {
        this.captchaImage = ''
      } finally { this.loadingCaptcha = false }
    },
    async register() {
      if (this.submitting) return
      if (!this.username.trim() || !this.password || this.password !== this.confirmPassword ||
          (this.captchaEnabled && !this.code)) {
        uni.showToast({ title: '请填写完整信息，确认两次密码一致', icon: 'none' })
        return
      }
      this.submitting = true
      try {
        await this.$u.api.userRegister({ username: this.username.trim(), password: this.password,
          confirmPassword: this.confirmPassword, code: this.code, uuid: this.uuid })
        this.password = ''
        this.confirmPassword = ''
        uni.showModal({ title: '注册成功', content: '请联系管理员关联医疗档案后登录。', showCancel: false,
          success: () => uni.redirectTo({ url: '/pages/login/login' }) })
      } catch (error) {
        await this.loadCaptcha()
      } finally { this.submitting = false }
    }
  }
}
</script>
<style scoped>
.register-container { width: 650rpx; margin: 0 auto; padding-top: 100rpx; }
.main-title { font-size: 48rpx; font-weight: bold; color: #303133; }
.sub-title { font-size: 26rpx; color: #909399; line-height: 1.8; margin: 25rpx 0 50rpx; }
.input-group { display: flex; align-items: center; min-height: 100rpx; margin: 24rpx 0; border-bottom: 1rpx solid #e5e5e5; }
.input-group input { flex: 1; min-width: 0; font-size: 30rpx; }
.captcha-row image { width: 200rpx; height: 80rpx; }
button { margin: 50rpx 0 30rpx; background: #5677fc; color: white; border-radius: 50rpx; }
navigator { color: #5677fc; }
</style>
