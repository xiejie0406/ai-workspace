<template>
	<view class="mainBox" :class="{'dark':isDark == 1}">
		<view class="mt80 rowjc">
			<view class="iconBg">
				<u-icon name="checkbox-mark" color="#19be6b" size="80"></u-icon>
			</view>
		</view>
		<view class="tc fs36 mt40 tips">实名认证成功</view>
		<view class="tc desc mt16">实名信息认证后不可修改</view>
		<view class="infoBox mt40">
			<view class="lineItem">
				<view class="label">真实姓名：</view>
				<view class="vals">{{ formatShow(realUserinfo.realName) }}</view>
			</view>
			<view class="lineItem">
				<view class="label">证件类型：</view>
				<view class="vals">身份证</view>
			</view>
			<view class="lineItem">
				<view class="label">证件号码：</view>
				<view class="vals">{{ formatShow(realUserinfo.idCardNo) }}</view>
			</view>
		</view>
		<view class="mt100 pb40">
			<u-button class="groupBtn w-100" 
				:custom-style="isDark == 1 ? customStyleDark : customStyleLight" 
				:hair-line="false" 
				hover-class="none"
				@click="close"
			>关 闭</u-button>
		</view>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { realNameInfo } from '@/api/publishdata.js'
	export default {
		data(){
			return {
				customStyleDark: {
					boxShadow: 'inset 0rpx 5rpx 11rpx 2rpx #C19CCA',
					backgroundColor: '#8E5DB0',
					color: '#fff'
				},
				customStyleLight: {
					boxShadow: 'inset 0rpx 5rpx 11rpx 2rpx #FCE4E7',
					backgroundColor: '#FBCF63',
					color: '#333'
				},
				realUserinfo: {}
			}
		},
		computed:{
			...mapGetters(['isDark'])
		},
		onLoad(e) {
			
		},
		onShow() {
			this.$tools.setThemeStyle(this.isDark)
			realNameInfo().then((res) => {
				this.realUserinfo = res.data
			}).catch((err) => {

			})
		},
		methods: {
			close() {
				uni.switchTab({
					url: "/pages/tabber/My/My"
				})
			},
			formatShow(str, prelen = 1, lastlen = 1){
				if(!str){
					return ''
				}
				let len = str.length - prelen - lastlen;
				let start = '';
				for(let i = 0;i<len;i++){
					start += '*'
				}
				return str.substring(0,prelen) + start + str.substring(str.length - lastlen);
			}
			
		},
		onReady() {
		}
	}
</script>

<style lang="scss" scoped>
	.mainBox{
		padding: 24rpx 32rpx;box-sizing: border-box;width: 100%;min-height: 100vh;
		.desc{
			color: #909399;
		}
		.iconBg{
			background: #f4f4f5;border-radius: 50%;width: 150rpx;height: 150rpx;
			display: flex;align-items: center;justify-content: center;
		}
		.infoBox{
			padding: 20rpx 40rpx;box-sizing: border-box;
			background: #f4f4f5;border-radius: 10rpx;
			.lineItem{
				display: flex;align-items: center;justify-content: flex-start;
				margin: 10rpx 0;
				.label{
					color: #909399;margin-right: 30rpx;
				}
			}
		}
		:deep(.u-btn--bold-border) {
			border: none;
			border-radius: 10rpx;
		}
		&.dark{
			background: #111111;
			.tips{
				color: #d2d2d2;
			}
			.desc{
				color: #666;
			}
			.iconBg{
				background: #181818;
			}
			.infoBox{
				background: #181818;
				.lineItem{
					.label{
						color: #d2d2d2;
					}
					.vals{
						color: #909399;
					}
				}
			}
			
		}
	}
</style>
