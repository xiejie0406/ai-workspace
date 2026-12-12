<template>
	<view class="neabyBox" :class="{'dark':isDark == 1}">
		<image class="bgtop" src="/static/image/nearby/icon_01bj.png"></image>
		<image class="bgbottom" src="/static/image/nearby/icon_02bj.png"></image>
		<view class="headNav">
			<view class="backIcon" @click="toBack">
				<u-icon v-if="isDark == 1" name="arrow-left" color="#fff" size="36"></u-icon>
				<image v-else src="/static/image/nearby/icon_return.png"></image>
			</view>
			<text class="title">发布附近说</text>
			<view class="btnBox" @click="release">发表</view>
		</view>
		<view class="textBox">
            <view class="publishingNotice">{{ publishingNotice }}</view>
			<u-input v-model="content" :placeholder="msg" :custom-style="isDark == 1 ? inputStyleDark : inputStyle" height="400" type="textarea" :border="false"  />
			<upload :value="img" :width="180" :height="180" :maxCount="12" :multiple="true" @input="setImgUrl"></upload>
		</view>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import upload from '@/components/upload.vue'
	import { addNearbyTalk, getPublishingPolicy } from '@/api/nearby.js'
	export default {
		components: { upload },
		data() {
			return {
				msg: '记录你此刻想要发表的...',
				content: '',
                publishingNotice: '内容审核状态读取中',
				address: '',
				showTips: false,
				clickFlag: true,
				img: '',
				count: 1,
				inputStyle:{
					color: '#181818'
				},
				inputStyleDark:{
					color: '#d2d2d2'
				},
			}
		},
		computed:{
			...mapGetters(['latitude','longitude','isAgreeAddr','addrLoading','isDark'])
		},
		onShow() {
			this.$tools.setThemeStyle(this.isDark)
            this.loadPublishingPolicy()
		},
		onLoad() {
		},
		created() {
			// this.latitude = uni.getStorageSync('latitude') || 0;
			// this.longitude = uni.getStorageSync('longitude') || 0;
			// this.isAgreeAddr = uni.getStorageSync('isAgreeAddr');
			// if(!this.isAgreeAddr){
			// 	this.showTips = true
			// }else{
			// 	this.showTips = false
			// 	this.getLocal()
			// }
		},
		methods: {
            loadPublishingPolicy() {
                return getPublishingPolicy().then(res => {
                    const notice = res && res.data && res.data.notice
                    this.publishingNotice = typeof notice === 'string' && notice.trim() ? notice : '发布策略暂不可用，请稍后重试'
                }).catch(() => { this.publishingNotice = '发布策略暂不可用，请稍后重试' })
            },

			// getLocal(callback = null){
			// 	let _this = this
			// 	uni.getLocation({
			// 		type: 'wgs84',
			// 		success: function (res) {
			// 			uni.setStorageSync('isAgreeAddr',1)
			// 			uni.setStorageSync('latitude',res.latitude)
			// 			uni.setStorageSync('longitude',res.longitude)
			// 			_this.showTips = false
			// 			// console.log('当前位置的经度：' + res.longitude);
			// 			// console.log('当前位置的纬度：' + res.latitude);
			// 			if(callback){
			// 				callback(res.latitude,res.longitude)
			// 			}
			// 		},
			// 		fail: function (err) {
			// 			console.log(err)
			// 			_this.showTips = false
			// 			uni.setStorageSync('isAgreeAddr',0)
			// 			if(callback){
			// 				callback(0,0)
			// 			}
			// 		}
			// 	});
			// },
            async release(){
                if (!this.content || !this.content.trim()) {
                    uni.showToast({title: '没有内容不能发布哦～', icon: 'none'})
                    return false
                }
                if (!this.clickFlag) {
                    uni.showToast({title: '请不要频繁点击', icon: 'none'})
                    return false
                }
                const args = {content: this.content, img: this.img}
                // 普通说说可无位置发布；不使用未授权缓存或(0,0)缺省位置。
                const known = value => value !== null && value !== undefined && String(value).trim() !== '' && Number.isFinite(Number(value))
                const lat = Number(this.latitude), lng = Number(this.longitude)
                if (this.isAgreeAddr && known(this.latitude) && known(this.longitude) && Math.abs(lat) <= 90 && Math.abs(lng) <= 180 && (lat !== 0 || lng !== 0)) {
                    args.latitude = lat
                    args.longitude = lng
                }
                this.clickFlag = false
                try {
                    const res = await addNearbyTalk(args)
                    uni.showToast({title: res?.msg || '发布成功', icon: 'none'})
                    // 保存成功后仍锁定提交，避免延迟返回期间产生第二条说说。
                    setTimeout(() => uni.switchTab({
                        url: '/pages/tabber/nearby/nearby',
                        fail: () => uni.showToast({title: '已发布，请返回说说列表查看', icon: 'none'})
                    }), 1500)
                    return true
                } catch (_) {
                    this.clickFlag = true
                    return false
                }
            },
			setImgUrl(val){
				this.img = val
			},
			toBack(){
				uni.navigateBack({
					delta:1,//返回层数，2则上上页
				})
			}
		}
	}
</script>

<style lang="scss" scoped>
.publishingNotice{font-size: 24rpx;color: #777;margin-bottom: 16rpx;}
.neabyBox{
	width: 100%;height: 100vh;overflow-y: scroll;
	.bgtop{
		position: absolute;top: 0;left: 0;width: 100%;z-index: 0;
	}
	.bgbottom{
		position: absolute;bottom: 0;left: 0;width: 100%;z-index: 0;
	}
	.headNav{
		width: 100%;height: 180rpx;padding: 70rpx 32rpx 0;position: relative;z-index: 9;
		display: flex;align-items: center;justify-content: space-between;
		.title{
			font-size: 40rpx;color: #6333A5;
			flex: 1;width: 100%;text-align: center;
		}
		.backIcon{
			width: 100rpx;height: 36rpx;
			image{
				width: 36rpx;height: 36rpx;
			}
		}
		.btnBox{
			width: 100rpx;height: 48rpx;text-align: center;font-size: 24rpx;line-height: 48rpx;
			background: #6333A5;color: #fff;
			border-radius: 24rpx;
		}
	}
	.textBox{
		width: 90%;margin: 0 auto;position: relative;z-index: 9;
		box-sizing: border-box;padding: 32rpx;
		box-shadow: 10rpx 10rpx 20rpx 0rpx rgba(99,51,165,0.25);
		background: rgba(255,255,255,0.1);
		border-radius: 32rpx;
		border: 2rpx solid #FFFFFF;
	}
	&.dark{
		background: rgba(51,51,51,1);
		.textBox{
			background: rgba(0,0,0,0.5);border: 2rpx solid #898587;color:#d2d2d2;
		}
		.headNav{
			.title{
				color: #fff;
			}
			.btnBox{
				background: #9224DE;
			}
		}
	}
}
</style>

