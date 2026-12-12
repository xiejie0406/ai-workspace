<template>
	<view :class="{'dark':isDark == 1}">
		<view class="light bgBox">
			<image class="bgtop" src="/static/image/nearby/icon_01bj.png"></image>
			<image class="bgbottom" src="/static/image/nearby/icon_02bj.png"></image>
		</view>
		<view class="neabyBox">
			<view class="headNav">
				<text class="title">附近说</text>
				<view class="searchBox">
					<input :value="content" confirm-type="search" placeholder="搜索您想要的内容..." @confirm="searchContent" />
				</view>
				<view class="cameraIcon" @click="toRelease">
					<image v-if="isDark == 1" src="/static/image/black/icon_01Photo_s.png"></image>
					<image v-else src="/static/image/white/icon_01Photo_s.png"></image>
				</view>
			</view>
			<view class="tabBox">
				<view class="tabItem" :class="{'active': type == 0}" @click="type = 0">全部</view>
				<view class="tabItem" :class="{'active': type == 1}" @click="type = 1">附近发布的</view>
				<view class="tabItem" :class="{'active': type == 2}" @click="type = 2">我发布的</view>
				<view class="ruleBox" @click="showRule = true">规则</view>
			</view>
			<view class="newsTips" v-if="unreadNum > 0">
				<view class="newsBtn" @click="handleNews">{{ unreadNum }}条新消息</view>
			</view>
			<List v-if="showList" :type="type" :searchContent="content" @noRefresh="noRefresh" />
			<view class="tc w-100 h130 lh50 pl30 pr30 pt30" v-else @click="getLocal">
				仅“附近发布的”需要定位，点击重试或切换“全部”/“我发布的”
			</view>
		</view>
		<u-modal v-model="showRule" :title="`规则`" :mask-close-able="true">
			<view class="ruleTips">
				<view>“我发布的”：可以看到我所有已发布的说说，但是只有在当前位置附近范围的说说才可编辑删除，超出范围的不能删除，只可以回复评论哦</view>
				<view class="mt20">“附近发布的”：可以看到当前所在位置的附近所有说说，超出范围的不可见，包括自己发布的也不可见</view>
			</view>
		</u-modal>
		<u-modal v-model="showTips" :show-cancel-button="true" @confirm="getLocal" @cancel="showTips = false">
			<view class="ruleTips">
				<view>仅“附近发布的”需要定位，可切换“全部”或“我发布的”，是否获取当前位置？</view>
			</view>
		</u-modal>
		<u-modal v-model="showLoadTips" @confirm="showLoadTips = false">
			<view class="ruleTips">
				<view>正在加载中，请稍后...</view>
			</view>
		</u-modal>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import List from '@/components/nearby/list.vue'
	import { addStat } from '@/api/publishdata.js'
	import { unreadNearbyTalk } from '@/api/nearby.js'
	import { unreadMsgNums } from '@/api/chat.js'
	export default {
		components:{ List },
		data() {
			return {
				type: 0,//0全部，1附近发布的，2我发布的
				content: '',//搜索内容
				showRule: false,
				showTips: false,
				showLoadTips: false,
				// isAgreeAddr: 0,
				// latitude: 0,
				// longitude: 0,
				nearbyLocationReady: false,
				unreadNum: 0,
				unreadList: [],
				unreadTimer: null,
				refreshStatus: true
			}
		},
		onShow() {
			if(!this.refreshStatus){
				return false
			}
			this.$tools.setThemeStyle(this.isDark)
			// console.log('重新加载')
			// this.latitude = uni.getStorageSync('latitude') || 0;
			// this.longitude = uni.getStorageSync('longitude') || 0;
			// this.isAgreeAddr = uni.getStorageSync('isAgreeAddr');
			this.syncListAccess(true)
			this.getNewsNum()
			this.setUnreadTimer()
		},
		onHide() {
			if(!this.refreshStatus){
				return false
			}

			this.clearTimer()

		},
		onUnload() {
			if(!this.refreshStatus){
				return false
			}


		},
		onReachBottom() {
			uni.$emit('onReachBottom')
		},
		watch: { type() { this.syncListAccess() } },
		computed:{
            showList() { return this.type !== 1 || this.nearbyLocationReady },
			...mapGetters(['latitude','longitude','isAgreeAddr','addrLoading','isDark'])
		},
		methods: {
            syncListAccess(refresh = false) {
                this.showTips = false
                this.showLoadTips = false
                if (this.type !== 1) {
                    this.nearbyLocationReady = false
                    if (refresh) uni.$emit('onRefresh')
                    return
                }
                this.nearbyLocationReady = false
                if (this.isAgreeAddr) this.getLocal()
                else this.showTips = true
            },
			clearTimer(){
				clearInterval(this.unreadTimer)
				this.unreadTimer = null
			},
			setUnreadTimer(){
				let _this = this
				this.unreadTimer = setInterval(() => {
					_this.getUnreadNums()
				},1000)
			},
			getUnreadNums(){
				unreadMsgNums().then((res) => {

					let total = res.data || 0
					this.$store.dispatch('chatMsg/addUnreadMsgnums',total);
				})
			},
			handleNews(){
				uni.navigateTo({
					url: '/pages/tabber/nearby/news?ids='+this.unreadList.toString()
				})
			},
			getNewsNum(){
				unreadNearbyTalk().then((res) => {

					this.unreadNum = res.data.unreadNum
					this.unreadList = res.data.nearbyIdList
					if(this.unreadNum > 0){
						uni.setTabBarBadge({
							index: 1,
							text: String(this.unreadNum)
						})
					}else{
						uni.removeTabBarBadge({
							index: 1
						})
					}
				}).catch(() => {})
			},
            getLocal(){
                if (this.type !== 1 || this.addrLoading) return
                this.showTips = false
                this.showLoadTips = true
                this.$store.dispatch('app/updateAddrLoading', 1)
                uni.getLocation({
                    type: 'wgs84',
                    success: res => {
                        this.$store.dispatch('app/updateLatAndLog', {...res, isagree: 1})
                        this.$store.dispatch('app/updateAddrLoading', 0)
                        this.showLoadTips = false
                        if (this.type === 1) this.nearbyLocationReady = true
                    },
                    fail: () => {
                        this.$store.dispatch('app/updateAddrLoading', 0)
                        this.showLoadTips = false
                        this.nearbyLocationReady = false
                        if (this.type === 1) uni.showToast({title: '未获取定位；可查看“全部”或“我发布的”', icon: 'none'})
                    }
                })
            },
			handleStat(eventType){
				var pages = getCurrentPages() // 获取栈实例
				let currentRoute = pages[pages.length - 1].route;
				if(eventType){
					addStat({ eventType: eventType, pageFrom: currentRoute }).then((res) => {

					})
				}
			},
			searchContent({ detail } = e){
				this.content = detail.value
			},
			noRefresh(val){

				this.refreshStatus = val
			},
			toRelease(){
				this.handleStat('edit_broadcast_key')
				uni.navigateTo({
					url: '/pages/tabber/nearby/edit'
				})
			}
		}
	}
</script>

<style lang="scss" scoped>
	
.neabyBox{
	width: 100%;min-height: calc(100vh);
	// overflow-y: scroll;
	
	.headNav{
		// width: 100%;height: 160rpx;padding: 80rpx 32rpx 0;position: relative;z-index: 9;
		// display: flex;align-items: center;justify-content: space-between;
		.title{
			font-size: 40rpx;color: #6333A5;
		}
		// .searchBox{
		// 	flex: 1;width: 100%;margin-left: 32rpx;margin-right: 32rpx;
		// 	input{
		// 		font-size: 26rpx;position: relative;
		// 		border-radius: 30rpx;height: 62rpx;padding: 0 16rpx 0 62rpx;box-sizing: border-box;
		// 		background: rgba(255,255,255,0.5);border: 2rpx solid rgba(255,255,255,0.8);
		// 		&::after{
		// 			display: block;position: absolute;left: 12rpx;top: 12rpx;content: '';
		// 			width: 36rpx;height: 36rpx;background: url('@/static/image/index/search_icon.png') no-repeat center;
		// 			background-size: 100%;
		// 		}
		// 	}
		// }
		.cameraIcon{
			width: 60rpx;height: 60rpx;
			image{
				width: 60rpx;height: 60rpx;
			}
		}
	}
	.newsTips{
		width: 100%;text-align: center;font-size: 30rpx;display: block;
		height: 60rpx;margin-top: 20rpx;z-index: 10;position: relative;
		.newsBtn{
			padding: 6rpx 28rpx;color: #8f60fc;border: 1px solid #8f60fc;border-radius: 30rpx;
			margin: 0 auto;display: inline-block;
		}
	}
	.tabBox{
		height: 84rpx;border-radius: 32rpx;position: relative;z-index: 9;
		border: 2rpx solid #FFFFFF;margin-top: 20rpx;
		display: flex;align-items: center;justify-content: flex-start;
		box-shadow: 10rpx 10rpx 20rpx 0rpx rgba(99,51,165,0.25);
		background: rgba(255,255,255,0.1);
		.tabItem{
			height: 28rpx;color: rgba(34,34,34,0.5);font-size: 28rpx;
			padding: 0 32rpx;line-height: 28rpx;transition: 0.3s;
			&.active{
				color: #6333A5;font-size: 32rpx;
			}
		}
		.tabItem + .tabItem{
			border-left: 2rpx solid rgba(34,34,34,0.5);
		}
		.ruleBox{
			position: absolute;right: 20rpx;top: 50%;transform: translate(0,-50%);
			font-size: 26rpx;
		}
	}
	.listBox{
		width: 100%;height: calc(100vh - 264rpx);overflow-y: scroll;
	}
	
}
.ruleTips{
		padding: 20rpx 32rpx;font-size: 30rpx;box-sizing: border-box;text-align: center;
	}
.dark{
	background: rgba(51,51,51,1);
	.headNav{
		.title{
			color: #9224DE;
		}
		.searchBox{
			input{
				background: rgba(0,0,0,0.5);border: 2rpx solid #898587;color:#d2d2d2;
			}
		}
	}
	.tabBox{
		background: rgba(51,51,51,0.9);border: 2rpx solid #898587;
		.tabItem{
			color: #666;
			&.active{
				color: #fff;
			}
		}
		.tabItem + .tabItem{
			border-left: 2rpx solid #666;
		}
	}
}
</style>
