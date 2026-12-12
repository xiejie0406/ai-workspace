<template>
  <view class="protocol-pending">
    <view class="protocol-title">{{ title }}</view>
    <view class="protocol-notice">正文待补</view>
    <view>当前没有可供阅读和接受的正式协议正文。本页仅说明缺文状态，不表示你已同意任何条款。</view>
    <u-button class="protocol-back" @click="goBack">返回</u-button>
  </view>
</template>
<script>
export default {
  props: { title: { type: String, required: true } },
  methods: { goBack() { uni.navigateBack({ delta: 1 }) } }
}
</script>
<style scoped>
.protocol-pending { padding: 48rpx 32rpx; line-height: 1.8; color: #606266; }
.protocol-title { font-size: 36rpx; font-weight: bold; }
.protocol-notice { margin: 24rpx 0; font-weight: bold; }
.protocol-back { margin-top: 40rpx; }
</style>
