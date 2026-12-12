<template>
  <view class="mt30">
    <view class="mb16">密询账号密码登录</view>
    <input v-model="mixunId" placeholder="请输入已有密询号" autocomplete="username" class="h100 pl20 pr20" />
    <input v-model="password" password placeholder="请输入密码" autocomplete="current-password" class="h100 pl20 pr20" />
    <button :loading="loading" :disabled="loading" class="mt20" @click="submit">账号登录</button>
    <view class="mt16 fs22">使用已有业务账号，登录前请同意下方协议。</view>
  </view>
</template>
<script>
import { apiResquest } from '@/utils/requests.js'
export default {
  props: { accepted: Boolean },
  emits: ['success'],
  data: () => ({ mixunId: '', password: '', loading: false }),
  methods: {
    async submit() {
      if (this.loading) return
      if (!this.accepted) { uni.showToast({ title: '请先阅读并同意用户协议和隐私政策', icon: 'none' }); return }
      if (!this.mixunId.trim() || !this.password) { uni.showToast({ title: '请输入密询号和密码', icon: 'none' }); return }
      this.loading = true
      try {
        const response = await apiResquest({ url: 'user/loginByUserPassword', method: 'POST', data: { mixunId: this.mixunId.trim(), password: this.password } })
        if (!response.data?.token) throw new Error('登录响应缺少令牌')
        uni.setStorageSync('token', response.data.token)
        await this.$store.dispatch('user/setUserToken', response.data.token)
        await this.$store.dispatch('user/setRegFlag', response.data.regFlag)
        this.password = ''
        this.$emit('success', response.data.regFlag)
      } catch (error) {
        uni.showToast({ title: error.message || error.msg || '登录失败', icon: 'none' })
      } finally { this.loading = false }
    }
  }
}
</script>
