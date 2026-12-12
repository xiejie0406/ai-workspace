<template>
  <view class="payment-pending">
    <text>支付服务尚未接入</text>
    <view>当前费用未发起支付，也未变更支付状态。请返回费用列表查看记录。</view>
    <button @tap="back">返回费用列表</button>
  </view>
</template>
<script>
export default {
  methods: {
    back() { uni.redirectTo({ url: '/pages/my/medicalexpense/medicalexpense' }) }
  }
}
</script>
<style scoped>
.payment-pending { padding: 48rpx; line-height: 2; color: #606266; }
.payment-pending text { font-size: 36rpx; font-weight: bold; }
.payment-pending button { margin-top: 40rpx; }
</style>
