<template>
  <view class="pr30 pl30 pb30" :class="{dark:isDark == 1}">
    <scroll-view scroll-y style="height:calc(100vh - 80rpx);width:100%">
      <view class="mt30 fs30 fwb">充值积分（模拟）</view>
      <view class="mt20">仅用于演示与测试，不扣款、不转账。</view>
      <view class="rowic warp goodBox">
        <view v-for="(item,index) in rechargeList" :key="item.productId" class="goodItem" :class="rechargeListIndex===index?'active':'noActive'" @click="changeProduct(item,index)">
          <view>{{item.productName}}</view><view>{{item.productPrice/100}}元（模拟）</view>
        </view>
      </view>
      <u-button class="mt40" :loading="loading" :disabled="loading || !activeProduct.productId" @click="recharge">创建模拟订单</u-button>
			<view class="mb40">充值前请阅读<view @click="toVipPrivacy" style="color: #8f60fc;display: inline-block;">《密询会员服务协议》</view></view>
			<view class="mt60 mb60 pb60 ruleBox">
				<view class="fs24 mb16 fwb">积分规则：</view>
				<view class="fs22">V0用户签到积分可长期积累</view>
				<view class="fs22">V1以上会员每日签到领取积分在会员失效后立即失效</view>
				<view class="fs22">黄金会员不可付费跳过黑金用户设置的问答查看资料</view>
				<view class="mt20 fs22 ruleLevel">
					<u-row gutter="2">
						<u-col span="3">
							<view class="h80 fwb" style="line-height: 80rpx;"
								:style="isDark==1?'border-top:1px solid #999;border-left:1px solid #999':'border-top:1px solid #eee;border-left:1px solid #eee'"
							>特权等级</view>
						</u-col>
						<u-col span="3">
							<view class="h80 fwb pt10 pb10" style="line-height: 30rpx;"
								:style="isDark==1?'border-top:1px solid #999':'border-top:1px solid #eee'"
							>每日付费跳过用户问答次数</view>
						</u-col>
						<u-col span="3">
							<view class="h80 fwb" style="line-height: 80rpx;"
								:style="isDark==1?'border-top:1px solid #999':'border-top:1px solid #eee'"
							>签到等级</view>
						</u-col>
						<u-col span="3">
							<view class="h80 fwb pt10 pb10" style="line-height: 30rpx;"
								:style="isDark==1?'border-top:1px solid #999':'border-top:1px solid #eee'"
							>累计充值金额/30天</view>
						</u-col>
					</u-row>
					<u-row gutter="2">
						<u-col span="3">
							<view class="h80" style="line-height: 80rpx;"
								:style="isDark==1?'border-left:1px solid #999':'border-left:1px solid #eee'"
							>普通用户</view>
						</u-col>
						<u-col span="3">
							<view class="h80" style="line-height: 80rpx;">0</view>
						</u-col>
						<u-col span="3">
							<view>V0</view>
							<view>V1</view>
						</u-col>
						<u-col span="3">
							<view>0</view>
							<view>10</view>
						</u-col>
					</u-row>
					<u-row gutter="2">
						<u-col span="3">
							<view class="h280" style="line-height: 280rpx;"
								:style="isDark==1?'border-left:1px solid #999':'border-left:1px solid #eee'"
							>白银会员</view>
						</u-col>
						<u-col span="3">
							<view class="h280" style="line-height: 280rpx;">0</view>
						</u-col>
						<u-col span="3">
							<view>V2</view>
							<view>V3</view>
							<view>V4</view>
							<view>V5</view>
							<view>V6</view>
							<view>V7</view>
							<view>V8</view>
						</u-col>
						<u-col span="3">
							<view>50</view>
							<view>100</view>
							<view>280</view>
							<view>350</view>
							<view>500</view>
							<view>800</view>
							<view>1500</view>
						</u-col>
					</u-row>
					<u-row gutter="2">
						<u-col span="3">
							<view class="h200" style="line-height: 200rpx;"
								:style="isDark==1?'border-left:1px solid #999':'border-left:1px solid #eee'"
							>黄金会员</view>
						</u-col>
						<u-col span="3">
							<view class="h120" style="line-height: 120rpx;">1</view>
							<view class="h80" style="line-height: 80rpx;">3</view>
						</u-col>
						<u-col span="3">
							<view>V9</view>
							<view>V10</view>
							<view>V11</view>
							<view>V12</view>
							<view>V13</view>
						</u-col>
						<u-col span="3">
							<view>3000</view>
							<view>6000</view>
							<view>8000</view>
							<view>10000</view>
							<view>15000</view>
						</u-col>
					</u-row>
					<u-row gutter="2">
						<u-col span="3">
							<view class="h120" style="line-height: 120rpx;" 
								:style="isDark==1?'border-left:1px solid #999':'border-left:1px solid #eee'"
							>黑金会员</view>
						</u-col>
						<u-col span="3">
							<view class="h80" style="line-height: 80rpx;">6</view>
							<view>不限</view>
						</u-col>
						<u-col span="3">
							<view>V14</view>
							<view>V15</view>
							<view>V16</view>
						</u-col>
						<u-col span="3">
							<view>28800</view>
							<view>35000</view>
							<view>50000</view>
						</u-col>
					</u-row>
				</view>
			</view>
		</scroll-view>
	</view>
</template>
<script>
import { mapGetters } from 'vuex'
import { getProductList, createOrder } from '@/api/recharge.js'
import { completeMockPayment } from '@/utils/mock-payment.js'
export default {
  data: () => ({ rechargeList: [], rechargeListIndex: 0, activeProduct: {}, loading: false }),
  computed: { ...mapGetters(['isDark']) },
  created() { this.getProducts() },
  methods: {
    async getProducts() {
      try {
        const response = await getProductList()
        this.rechargeList = response.data.productInfos || response.data.rows || (Array.isArray(response.data) ? response.data : [])
        this.activeProduct = this.rechargeList[0] || {}
      } catch (_) { /* 请求层显示真实失败，不能伪造商品 */ }
    },
    changeProduct(item, index) { this.rechargeListIndex = index; this.activeProduct = item },
    toVipPrivacy() { uni.navigateTo({ url: '/pagesOnw/home/vipservice' }) },
    async recharge() {
      if (this.loading || !this.activeProduct.productId) return
      this.loading = true
      try {
        const response = await createOrder({ paySource: 'userCenter', rechargeChannel: 99, rechargeOsType: 1, rechargeProductId: String(this.activeProduct.productId) })
        await completeMockPayment(response.data.orderId)
      } catch (error) {
        uni.showToast({ title: error.message || error.msg || '模拟支付未完成', icon: 'none' })
      } finally { this.loading = false }
    }
  }
}
</script>
<style lang="scss" scoped>
	.goodBox{
		display: flex;align-items: center;justify-content: space-between;
		.goodItem{
			width: 32%;margin: 8rpx 0;
			padding: 10rpx 0;box-sizing: border-box;
			text-align: center;border-radius: 16rpx;
		}
	}
	.btnBg{
		// background-image: linear-gradient(to bottom right, #a682e2, #28104c);
		box-shadow: inset 0rpx 5rpx 11rpx 2rpx #C19CCA;
		background-color: #8E5DB0;
		font-weight: 500;
	}
	.active {
		// background-image: linear-gradient(to bottom right, #a682e2, #28104c);
		box-shadow: inset 0rpx 5rpx 11rpx 2rpx #C19CCA;
		background-color: #8E5DB0;
		color: #fff;font-weight: 500;
	}
	
	.noActive {
		background-color: rgba(97, 50, 166, 0.05);
		color: #a682e2;
	}
	
	.select {
		// background-image: linear-gradient(to bottom right, #a682e2, #28104c);
		background-color: #8E5DB0;
	}
	
	.notSelected {
		border: 1rpx solid rgba(97, 50, 166, 0.5);
	}
	.ruleBox{
		color: #666;
	}
	.ruleLevel{
		view{
			text-align: center;line-height: 40rpx;
			border-bottom: 1px solid;border-right: 1px solid;
			border-color: #eee;
		}
	}
	.dark{
		background: #111;
		.title{
			color: #d2d2d2;
		}
		.borderB-F7F6FA{
			border-color: #181818;
		}
		.ruleBox{
			color: #999;
			.ruleLevel{
				view{
					border-color: #999;
				}
			}
		}
	}
</style>
