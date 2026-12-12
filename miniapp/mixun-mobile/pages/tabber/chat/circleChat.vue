<template>
	<view class="chatBox" :class="{'dark':isDark == 1}">
		<u-navbar
			:is-back="false" title=""
			:background="isDark == 1 ? backgroundDark:backgroundLight"
			:title-color="isDark == 1 ? '#d2d2d2' : '#181818'"
			:back-icon-color="isDark == 1 ? '#d2d2d2' : '#181818'"
			:border-bottom="false"
		>
			<view class="circleTop">
				<view class="selected" @click.stop="handleCircle()" ><u-icon name="more-dot-fill" size="40"></u-icon></view>
				<view class="title">{{ groupName }}</view>
				<view class="share" @click.stop="handleShare()" ><u-icon name="share" size="40"></u-icon></view>
			</view>
		</u-navbar>
		 
		<view class="positionBox">
			<view class="tips">
				<view class="fs24">当前在线人数{{onlineNums}}</view>
				<view class="rowjeic">
					<view class="backBtn mr20" @click.stop="likeList()" >高赞消息</view>
					<!-- <view class="backBtn" @click.stop="handleSingle()" @tap.stop="handleSingle()" v-if="groupId == '1719249047496749000'">脱单瓶</view> -->
					<view class="backBtn" @click.stop="handleSingle()"  v-if="groupId == '66674'">
						<image v-if="isDark == 1" class="icon" src="/static/image/black/Slice_1.png"></image>
						<image v-else class="icon" src="/static/image/white/Slice_1.png"></image>
						脱单瓶
					</view>
				</view>
			</view>
		</view>
		<!-- 聊天界面 -->
		<view class="chatMain" v-if="groupId">
			<!-- // 聊天类型：1私聊 2群聊 3广播 4圈子聊 -->
			<view :style="{height:hideTabBar ? 'calc(100% - 60px)' : '100%'}">
				<chatmsg :chatType="chatType" :groupId="groupId" :msgList="msgList" :triggered="triggered" :nomore="nomore" @refresh="refresh" />
			</view>
		</view>
		
		<!-- 圈子聊列表 -->
		<u-popup v-model="showCircleList" width="80%">
			<view class="pt80 circleBox" @touchmove.prevent>
				<circles />
			</view>
		</u-popup>
		
		<tabbar :currentIndex="0" @tabChange="handleCircle"></tabbar>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { connectSocket, close } from '@/utils/ws.js'
	import { getAroundBroadcast, getCircleOnline, getGroupMsgList, getCircleMsgList, updateChatCircleType, getMsgDetail } from '@/api/chat.js'
	import chatmsg from '@/components/chats/chatmsg.vue'
	import circles from '@/components/chats/circles.vue'
	import tabbar from '@/components/tabbar.vue'
	import { delAvaTemp } from '@/utils/avatemp.js';
	export default {
		components: { chatmsg, circles, tabbar },
		data() {
			return {
				backgroundDark:{
					backgroundColor: '#181818'
				},
				backgroundLight:{
					backgroundColor: '#ffffff'
				},
				chatType: 4,
				type: 'circleChat',
				uid: 0,
				groupId: 0,
				groupName: '',
				description: '',
				onlineNums: 0,
				msgList: [],
				showCircleList: false,
				triggered: false,
				nomore: false,
				timer: null,
				queryParams: {
					page: 1,
					size: 10
				}
			}
		},
		onLoad(e) {


			this.groupId = e.id
			this.groupName = e.name || '圈子聊'
			this.description = e.description
			this.$store.dispatch('chatMsg/addCircleGroupInfo', e);
			this.uid = uni.getStorageSync('uid') || 0;
			this.inoutCircle(1)
			// updateChatCircleType({id: this.groupId, type: 1}).then((res) => {
			// 	console.log(res)
			// 	this.$store.dispatch('chatMsg/clearCacheMsgs', { type:this.type, groupId:this.groupId });
			// })
		},
		onShow() {
			if(this.isUpload){
				return false
			}
			this.$tools.setThemeStyle(this.isDark)
			this.uid = uni.getStorageSync('uid') || 0;
			this.$store.dispatch('chatMsg/addMsgType', this.chatType);
			// connectSocket()
			if(!this.groupId){
				if(this.chatTargetId && this.circleGroupInfo && this.chatTargetId == this.circleGroupInfo.id){
					this.groupId = this.circleGroupInfo.id
					this.groupName = this.circleGroupInfo.name || '圈子聊'
					this.description = this.circleGroupInfo.description
					this.inoutCircle(1)
					this.getHistoryList()
					this.timerCount()
				}
			}else{
				this.getHistoryList()
				this.timerCount()
			}
		},
		onHide() {
			if(this.isUpload){
				return false
			}
			this.inoutCircle(2)
			this.clearTimer()
			this.$store.dispatch('chatMsg/clearHourCacheMsgs', { type:this.type, groupId:this.groupId });
			delAvaTemp(this.groupId)
			// this.$store.dispatch('chatMsg/clearCacheMsgs', { type:this.type, groupId:this.groupId });
		},
		onUnload() {
			if(this.isUpload){
				return false
			}
			this.inoutCircle(2)
			this.clearTimer()
		},
		computed:{
			...mapGetters(['latitude','longitude','cachedChatMsgs','hideTabBar','isDark','isUpload','chatTargetId','circleGroupInfo'])
		},
		watch:{
			cachedChatMsgs: {
				handler(newVal,oldValue){
					if(this.groupId){
						this.msgList = newVal[this.chatType+'_'+this.groupId] || oldValue[this.chatType+'_'+this.groupId]
						if(this.msgList.length == 0){
							return false
						}
						this.msgList.forEach((item,index) => {
							if(item.quoteMsgId && !item.quoteMsgItem){
								getMsgDetail({msgId: item.quoteMsgId}).then((res) => {
									item.quoteMsgItem = res.data
									this.$store.dispatch('chatMsg/updateCacheMsgs', item);
								})
							}
						})
					}
				},
				deep: true,
				immediate: true
			},
			hideTabBar: {
				handler(newVal,oldValue){
					if(newVal){
						uni.showTabBar()
					}else{
						uni.hideTabBar()
					}
				},
				deep: true,
				immediate: true
			}
		},
		methods: {
			getDatas(){
				// this.queryParams.latitude = this.latitude
				// this.queryParams.longitude = this.longitude
				this.queryParams.groupId = this.groupId
				getCircleOnline(this.queryParams).then((res) => {
					// console.log(res)
					this.onlineNums = res.data
				})
			},
			refresh(val){
				this.triggered = val
				if(val){
					this.queryParams.page ++
					this.getHistoryList({maxId: this.msgList[0].id})
				}
			},
			getHistoryList(query = null){
				// this.queryParams.latitude = this.latitude
				// this.queryParams.longitude = this.longitude
				this.queryParams.groupId = this.groupId
				if(query){
					this.queryParams = Object.assign(this.queryParams,query)
				}
				let _this = this
				getCircleMsgList(this.queryParams).then((res) => {

					setTimeout(() => {
						_this.triggered = false
					},1000)
					if(_this.msgList.length == 0){
						_this.msgList = _this.cachedChatMsgs[_this.chatType+'_'+_this.groupId] || []
					}
					if(res.data && res.data.length > 0){
						res.data.map((item) => {
							_this.$store.dispatch('chatMsg/updateCacheMsgs', item);
						})
					}
					if(res.data.length < this.queryParams.size){
						_this.nomore = true
					}
				})
			},
			inoutCircle(type){
				updateChatCircleType({id: this.groupId, type: type}).then((res) => {

					if(type == 2){
						this.groupId = 0
						close()
					}else{
						this.$store.dispatch('chatMsg/addTargetId',this.groupId);
						connectSocket({ groupId: this.groupId })
					}
					this.$store.dispatch('chatMsg/clearHourCacheMsgs', { type:this.type, groupId:this.groupId });
					this.getDatas()
				})
			},
			clearTimer(){
				clearInterval(this.timer)
				this.timer = null
			},
			timerCount(){
				let _this = this
				this.timer = setInterval(() => {
					_this.getDatas()
				},5000)
			},
			likeList(){
				uni.navigateTo({
					url: '/pages/tabber/chat/like?id='+this.groupId
				})
			},
			handleCircle(){

				this.showCircleList = !this.showCircleList
			},
			handleShare(){

				uni.navigateTo({
					url: '/pagesOnw/Mydeile/invitation/invitation?id='+this.groupId+'&name='+this.groupName+'&description='+this.description
				})
			},
			handleSingle(){
				uni.navigateTo({
					url: '/pages/tabber/index/index'
				})
			}
		}
	}
</script>

<style lang="scss" scoped>
.chatBox{
	position: relative;background: #F0F0F0;
	width: 100%;height: 100vh;
	.circleTop{
		display: flex;align-items: center;justify-content: space-between;width: 100%;
		padding: 0 32rpx;box-sizing: border-box;
	}
	.positionBox{
		position: absolute;left: 0;
		top: calc(44px + 30px);
		// top: calc(44px + constant(safe-area-inset-top) + var(--status-bar-height));
		// top: calc(44px + env(safe-area-inset-top) + var(--status-bar-height));
		top: calc(44px + var(--status-bar-height));
		background: transparent;
		padding: 0 27rpx;height: 80rpx;
		width: 100%;
		display: flex;align-items: center;justify-content: space-between;
		box-shadow: 0rpx 7rpx 20rpx 1rpx rgba(144,95,188,0.1);
		.tips{
			// position: absolute;top: 0;left: 0;
			height: 100%;width: 100%;z-index: 10;
			display: flex;align-items: flex-start;justify-content: space-between;
			padding: 20rpx 0;box-sizing: border-box;color: #9954FE;
			.backBtn{
				width: 140rpx;height: 42rpx;font-size: 24rpx;
				background: #9954FE;color: #fff;
				box-shadow: 0rpx 3rpx 6rpx 1rpx rgba(0,0,0,0.16);
				border-radius: 30rpx;
				display: inline-flex;align-items: center;justify-content: center;
				.icon{
					width: 32rpx;height: 32rpx;margin-right: 4rpx;
				}
			}
		}
	}
	.chatMain{
		width: 100%;overflow-y: scroll;
		height: calc(100vh - 80rpx - 74px);
		height: calc(100vh - 80rpx - 44px - var(--status-bar-height));
		top: calc(74px + 80rpx);
		top: calc(44px + 80rpx + var(--status-bar-height));
		position: absolute;left: 0;padding: 0 28rpx;box-sizing: border-box;
		
	}
	&.dark{
		background: #111;
		.circleTop{
			color: #d2d2d2;
		}
		.positionBox{
			.tips{
				.backBtn{
					background: rgba(153,63,226,0.3);color: #d2d2d2;
				}
			}
		}
		.circleBox{
			background: #111;
		}
	}
}
</style>
