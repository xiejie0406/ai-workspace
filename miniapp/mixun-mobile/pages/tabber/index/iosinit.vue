<template>
	<view class="loadscreen">
		<u-modal title="服务协议和隐私政策" v-model="showLoadTips" 
			:show-cancel-button="true" 
			confirm-text="同意并接受"
			cancel-text="暂不同意"
			@cancel="closeApp"
			@confirm="openApp">
			<view class="ruleTips">
					<view>欢迎来到密询!</view>
					<view>我们非常重视您的隐私和个人信息保护。</view>
					<view>请你务必审慎阅读、充分理解“服务协议”和“隐私政策”各条款，包括但不限于：为了更好的向你提供服务，我们需要收集你的设备标识、操作日志等信息用于分析、优化应用性能。</view>
					<view>你可阅读
					<view class="path" @click="linkProtocol" @tap="linkProtocol">《服务协议》</view>和
					<view class="path" @click="linkPolicy" @tap="linkPolicy">《隐私政策》</view>
					了解详细信息。请确认是否同意上述协议。如果你同意，请点击下面按钮开始接受我们的服务。</view>
			</view>
		</u-modal>
	</view>
</template>

<script>
import { runtime, localResource } from '@/utils/runtime.js'

	export default {
		data() {
			return {
				protocolPath:runtime.apiBase + 'common/userAgreement.htm',
				policyPath:runtime.apiBase + 'common/privacyAgreement.htm',
				showLoadTips:true,
			}
		},
		methods: {
			linkProtocol(){
				plus.runtime.openURL(this.protocolPath)
			},
			linkPolicy(){
				plus.runtime.openURL(this.policyPath)
			},
			openApp(){
				uni.setStorageSync('agree',1)
				uni.navigateTo({
					url: "/pagesOnw/login/login"
				})
			},
			closeApp(){
				// #ifdef APP-PLUS
				plus.ios.import("UIApplication").sharedApplication().performSeletor("exit")
				// #endif
			}
		},
		onLoad() {
			
		}
	}
</script>

<style lang="scss" scoped>
	.loadscreen{
		width: 100%;height: 100vh;
		background: url('/static/image/index/splash.png') no-repeat center;
		background-size: 100%;
	}
	.ruleTips{
		padding: 20rpx 32rpx;font-size: 30rpx;box-sizing: border-box;text-align: left;
		text-indent: 2em;
		.path {
			color: #007aff;
			display: inline-block;
			text-align: center;
		}
	}
</style>
