<template>
	<view class="chatBox" :class="{'dark':isDark == 1}">
		<!-- 位置 -->
		<view class="positionBox">
			<view class="currentPos">
				<view class="rowa">
					<view class="fs30" @click.stop="handleCircle()" >
						附近<u-icon class="ml6" name="arrow-down" size="30"></u-icon>
					</view>
				</view>
				<view class="vals">
					{{initGroupId === groupId ? '当前' : '加入'}}位置 {{groupId}}
					<view class="ml12" @click.stop="copyMsg()" >
						<image v-if="isDark == 1" class="w24 h24" src="/static/image/chat/icon_copy1.png"></image>
						<image v-else class="w24 h24" src="/static/image/chat/icon_copy.png"></image>
					</view>
				</view>
			</view>
			<view class="searchBox">
				<input :value="searchCon" type="number" maxlength="10" confirm-type="search" placeholder="输入区位置..." inputmode="numeric" @input="searchChange" @confirm="searchContent" />
				<view class="searchBtn" @click.stop="searchConfirm(0,0)" ></view>
			</view>
			<view class="tips">
				<view class="fs24">附近500米范围  当前位置用户{{onlineNums}}</view>
				<view class="rowjeic">
					<view class="backBtn mr20" @click.stop="likeList()" >高赞消息</view>
					<view class="backBtn" @click.stop="handleBack()" >返回定位</view>
				</view>
			</view>
		</view>
		<!-- 聊天界面 -->
		<view class="chatMain" v-if="groupId">
			<!-- // 聊天类型：1私聊 2群聊 3广播 4圈子聊 -->
			<chatmsg :chatType="chatType" :msgList="msgList" :groupId="groupId" :islocaluser="islocaluser" :nomore="true" />
		</view>
		
		<!-- 圈子聊列表 -->
		<u-popup v-model="showCircleList" width="80%">
			<view class="pt80 circleBox" @touchmove.prevent>
				<circles />
			</view>
		</u-popup>
		<location v-show="showLocation" :tipstext="`当前没有定位无法使用附近聊，是否确定继续使用？`" />
		<!-- <u-modal v-model="showTips" :show-cancel-button="true" @confirm="getLocal" @cancel="showTips = false">
			<view class="ruleTips">
				<view>当前没有定位无法使用附近说，是否确定继续使用？</view>
			</view>
		</u-modal>
		<u-modal v-model="showLoadTips" @confirm="showLoadTips = false">
			<view class="ruleTips">
				<view>正在加载中，请稍后...</view>
			</view>
		</u-modal> -->
		<template v-if="openYouthModule">
		<u-modal v-model="showTeenageTips" 
			title="密询青少年模式" 
			confirm-text="我知道了" 
			cancel-text="去开启" 
			confirm-color="#8f60fc"
			:show-cancel-button="true"
			@cancel="toSetting"
			@confirm="showTeenageTips = false">
			<view class="ruleTips">
				<view>为保护青少年健康成长，密询特别推出青少年模式，该模式下部分功能无法正常使用，请监护人主动选择，并设置保护密码</view>
			</view>
		</u-modal>
		</template>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { connectSocket, sendMsg, close, heart } from '@/utils/ws.js'
	import { getGroupMsgList, getAroundOnline, getAroundBroadcast, likeGroupMsg, getPrivateMsgList,exchangeAddress,updateChatCircleType,updateNearbyType,getMsgDetail,unreadMsgNums } from '@/api/chat.js'
	import { checkOpenGPSServiceByAndroid } from '@/utils/openSettings.js'
	import circles from '@/components/chats/circles.vue'
	import chatmsg from '@/components/chats/chatmsg.vue'
	import location from '@/components/location.vue'
	export default {
		components: { circles, chatmsg, location },
		data() {
			return {
				showMenu: false,
				searchCon: '',
				content: '',//发送内容
				chatType: 3,//聊天类型：1私聊 2群聊 3广播 4圈子聊
				type: 'broadcastChat',
				msgId: '',//前端生成一个全局唯一的消息id
				uid: 0,
				initGroupId: 0,//初始组ID
				groupId: 0,
				islocaluser: 0,//0是来自远方的，1是本地的
				timeOutEvent: null,//长按定时器
				isLongPress: false,//长按状态
				msgList: [],
				showCircleList: false,
				onlineNums: 0,
				showTips: false,
				showLoadTips: false,
				showLocation: false,
				showTeenageTips: true,
				timer: null,
				unreadTimer: null,
				queryParams: {
					page: 1,
					size: 10
				}
			}
		},
		onShow() {
			if(this.isUpload){
				return false
			}
			this.$store.dispatch('chatMsg/addMsgType', this.chatType);
			this.uid = uni.getStorageSync('uid') || 0;
			this.init()
		},
		onHide() {
			if(this.isUpload){
				return false
			}
			if(this.token && this.initGroupId){
				updateNearbyType({id: this.groupId, type: 2}).then((res) => {

					close()
					this.$store.dispatch('chatMsg/clearHourCacheMsgs',{type:this.type, groupId:this.groupId});
				})
			}
			this.showCircleList = false
			this.clearTimer()
			uni.stopLocationUpdate(function (res) {

			})
		},
		onUnload() {

			this.showCircleList = false
			this.clearTimer()
			uni.stopLocationUpdate(function (res) {

			})
		},
		computed:{
			...mapGetters(['latitude','longitude','isAgreeAddr','addrLoading',"cachedChatMsgs","hideTabBar",'isUpload','isDark','isTeenageMode','token','circleGroupInfo','chatNearbyId','openYouthModule'])
		},
		watch:{
			isDark: {
				handler(newVal,oldValue){
					if(newVal){
						this.$tools.setThemeStyle(newVal)
					}
				},
				deep: true,
				immediate: true
			},
			isTeenageMode: {
				handler(newVal,oldValue){
					if(newVal){
						this.showTeenageTips = false
					}else{
						this.showTeenageTips = true
					}
				},
				deep: true,
				immediate: true
			},
			cachedChatMsgs: {
				handler(newVal,oldValue){
					if(this.groupId){
						this.msgList = newVal[this.chatType+'_'+this.groupId] || []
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
			// groupId: {
			// 	handler(newVal,oldValue){
			// 		if(newVal){
			// 			this.msgList = this.cachedChatMsgs[this.chatType+'_'+this.groupId] || []
			// 		}
			// 	},
			// 	deep: true,
			// 	immediate: true
			// },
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
			},
			isAgreeAddr: {
				handler(newVal,oldValue){
					if(newVal){
						this.init()
					}
				},
				deep: true
			}
		},
		methods: {
			toSetting(){
				uni.navigateTo({
					url: '/pagesOnw/setting/index'
				})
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
			onTabItemTap(e){
				if(e.index == 0){
					if(this.circleGroupInfo && this.circleGroupInfo.id){
						if(this.initGroupId == this.circleGroupInfo.id){
							this.showCircleList = !this.showCircleList
						}else{
							// if(this.circleGroupInfo.name == '附近聊'){
							// 	uni.switchTab({
							// 		url: '/pages/tabber/chat/index'
							// 	})
							// }else{
							// 	uni.navigateTo({
							// 		url: '/pages/tabber/chat/circleChat?id='+this.circleGroupInfo.id+'&name='+this.circleGroupInfo.name+'&description='+this.circleGroupInfo.description
							// 	})
							// }
							if(this.circleGroupInfo.name != '附近聊'){
								uni.navigateTo({
									url: '/pages/tabber/chat/circleChat?id='+this.circleGroupInfo.id+'&name='+this.circleGroupInfo.name+'&description='+this.circleGroupInfo.description
								})
							}
						}
					}else{
						this.showCircleList = !this.showCircleList
					}
				}
			},
			init(){

				let _this = this
				if(!this.token){
					// #ifdef APP-PLUS
						uni.navigateTo({
							url: "/pagesOnw/login/login"
						})
					// #endif
					// #ifndef APP-PLUS
						uni.switchTab({
							url: "/pages/tabber/My/My"
						})
					// #endif
				}
				if(!this.isAgreeAddr){
					// if(this.addrLoading){
					// 	this.showLoadTips = true
					// 	this.showTips = false
					// }else{
					// 	this.showLoadTips = false
					// 	this.showTips = true
					// }
					this.showLocation = true

				}else{
					this.showLocation = false

					if(this.chatNearbyId && this.circleGroupInfo && this.circleGroupInfo.name == '附近聊'){
						let arr = this.chatNearbyId.split('_')
						this.initGroupId = arr[0]
						this.islocaluser = Number(arr[1])
						this.$store.dispatch('chatMsg/addCircleGroupInfo', {id:this.initGroupId,name:'附近聊'});
						connectSocket({ groupId: this.initGroupId })
						this.join(this.initGroupId)
					}else if(this.circleGroupInfo && this.circleGroupInfo.id && this.circleGroupInfo.name != 'undefined' && this.circleGroupInfo.name != '附近聊'){

						uni.navigateTo({
							url: '/pages/tabber/chat/circleChat?id='+this.circleGroupInfo.id+'&name='+this.circleGroupInfo.name+'&description='+this.circleGroupInfo.description
						})
					}else{
						exchangeAddress({ a: this.latitude, b: this.longitude }).then((res) => {

							this.initGroupId = String(res.data.result)
							this.islocaluser = 1
							this.$store.dispatch('chatMsg/addCircleGroupInfo', {id:this.initGroupId,name:'附近聊'});
							connectSocket({ groupId: this.initGroupId })
							this.join(res.data.result)
						})
					}
					this.setUnreadTimer()
					
					// this.showTips = false
					// uni.startLocationUpdate({
					// 	type:'wgs84',
					//   success: res => {
					// 	  uni.onLocationChange(function (res) {
					// 		let param = Object.assign({},res)
					// 		param.isagree = 1
					// 		_this.$store.dispatch('app/updateLatAndLog', param);
						  	
					// 	  });
					//   },
					//   fail: err => {
					// 	  console.error('开启小程序接收位置消息失败：', err)
						  
					//   },
					//   complete: msg => console.log('调用开启小程序接收位置消息 API 完成')
					// });
				
				}
			},
			// getLocal(){
			// 	let _this = this
			// 	console.log('开始获取位置信息')
			// 	this.$store.dispatch('app/updateAddrLoading', 1);
			// 	uni.getLocation({
			// 		type: 'wgs84',
			// 		success: function (res) {
			// 			console.log(res)
			// 			let param = Object.assign({},res)
			// 			param.isagree = 1
			// 			_this.$store.dispatch('app/updateLatAndLog', param);
			// 			_this.$store.dispatch('app/updateAddrLoading', 0);
			// 			_this.showTips = false
			// 			_this.showLoadTips = false
			// 			// console.log('当前位置的经度：' + res.longitude);
			// 			// console.log('当前位置的纬度：' + res.latitude);
			// 		},
			// 		fail: function (err) {
			// 			console.log(err)
			// 			_this.showTips = false
			// 			_this.showLoadTips = false
			// 			uni.showModal({
			// 				title: '提示',
			// 				content: '需要开启定位权限才能使用附近聊，请前往设置中心开启。（如已授权使用，点下方取消按钮重新进入页面即可）',
			// 				confirmText: '去开启',
			// 				showCancel:true,
			// 				success: function (res) {
			// 					if (res.confirm) {
			// 						console.log('用户点击确定');
			// 						_this.$store.dispatch('app/updateAddrLoading', 0);
			// 						checkOpenGPSServiceByAndroid()
			// 					} else{
			// 						_this.getLocal()
			// 						console.log('用户点击取消');
			// 					}
			// 				}
			// 			});
			
			// 		}
			// 	});
			// },
			join(groupId){
				this.groupId = String(groupId)
				this.$store.dispatch('chatMsg/addTargetId',this.groupId);
				this.$store.dispatch('chatMsg/addNearbyId',this.groupId+'_'+this.islocaluser);
				updateNearbyType({id: this.groupId, type: 1}).then((res) => {

					heart({ groupId: this.groupId })
					this.searchCon = ''
					this.getDatas()
					this.timerCount()
					this.msgList = this.cachedChatMsgs[this.chatType+'_'+this.groupId] || []
					// setTimeout(() => {
					// 	if(this.msgList.length == 0){
					// 	}
					// },1000)
				}).catch((err) => {

					this.clearTimer()
					this.searchCon = ''
					this.groupId = 0
					this.handleBack(1)
				})
			},
			getDatas(){
				// this.queryParams.latitude = this.latitude
				// this.queryParams.longitude = this.longitude
				this.queryParams.groupId = this.groupId
				getAroundOnline(this.queryParams).then((res) => {

					this.onlineNums = res.data
				})
			},
			clearTimer(){
				clearInterval(this.timer)
				clearInterval(this.unreadTimer)
				this.timer = null
				this.unreadTimer = null
			},
			timerCount(){
				let _this = this
				this.timer = setInterval(() => {
					_this.getDatas()
				},5000)
			},
			copyMsg(){
				uni.setClipboardData({
				  data: this.groupId,
				  success: function() {

				  }
				})
			},
			
			likeList(){
				uni.navigateTo({
					url: '/pages/tabber/chat/like?id='+this.groupId
				})
			},
			handleCircle(){

				this.showCircleList = true
			},
			searchChange({ detail } = e){
				this.searchCon = detail.value
			},
			searchContent({ detail } = e){
				this.searchCon = detail.value
				//出当前圈子，再进搜索圈子
				// updateNearbyType({id: this.groupId, type: 2}).then((res) => {
				// 	console.log('出当前圈子，再进搜索圈子:'+this.searchCon)
				// 	this.$store.dispatch('chatMsg/clearCacheMsgs',{type:'broadcastChat'});
				// 	this.islocaluser = 1;
				// 	this.join(this.searchCon)
				// }).catch((err) => {
				// 	console.log(err)
				// })
				if(this.searchCon == this.initGroupId){
					this.islocaluser = 1
				}else{
					this.islocaluser = 0
				}
				this.searchConfirm(this.searchCon,this.islocaluser)

			},
			searchConfirm(newGroupid,islocaluser){
				let _this = this
				let joinGroupid = newGroupid == 0 ? this.searchCon : newGroupid
				// console.log(this.searchCon)
				updateNearbyType({id: this.groupId, type: 2}).then((res) => {

					_this.$store.dispatch('chatMsg/clearHourCacheMsgs',{type:_this.type, groupId:_this.groupId});
					_this.islocaluser = islocaluser;
					_this.join(joinGroupid)
				}).catch((err) => {
					uni.showToast({
						icon: 'none',
						title: err.msg
					})

				})
			},
			handleBack(isOut=0){//isOut是否已经出了当前圈子，0没出，1已出
				exchangeAddress({ a: this.latitude, b: this.longitude }).then((res) => {

					this.initGroupId = String(res.data.result)
					if(isOut == 1){
						this.islocaluser = 1;
						this.join(this.initGroupId)
					}else{
						this.searchConfirm(this.initGroupId,1)
					}
				})
				//出当前圈子，再进原圈
				// updateNearbyType({id: this.groupId, type: 2}).then((res) => {
				// 	console.log('出当前圈子，再进原圈:'+this.initGroupId)
				// 	this.$store.dispatch('chatMsg/clearCacheMsgs',{type:'broadcastChat'});
				// 	this.islocaluser = 0;
				// 	this.join(this.initGroupId)
				// }).catch((err) => {
				// 	console.log(err)
				// })
				
			}
			
		}
	}
</script>

<style lang="scss" scoped>
.chatBox{
	position: relative;background: #F0F0F0;
	width: 100%;height: 100vh;
	.positionBox{
		position: absolute;top: 0;left: 0;background: #fff;
		padding: 80rpx 27rpx 28rpx;width: 100%;
		display: flex;align-items: center;justify-content: space-between;
		box-shadow: 0rpx 7rpx 20rpx 1rpx rgba(144,95,188,0.1);
		.currentPos{
			color: #0C0C0C;
			.vals{
				font-size: 26rpx;display: flex;align-items: center;color: #ccc;
			}
		}
		.searchBox{
			margin-left: 40rpx;position: relative;width: 50%;
			input{
				border: 2rpx solid #C6C6C6;border-radius: 30rpx;height: 62rpx;padding: 0 62rpx 0 20rpx;box-sizing: border-box;
				background: rgba(255,255,255,0.5);font-size: 26rpx;
				// &::after{
				// 	display: block;position: absolute;right: 16rpx;top: 12rpx;content: '';
				// 	width: 36rpx;height: 36rpx;background: url('@/static/image/chat/icon_search.png') no-repeat center;
				// 	background-size: 100%;
				// }
			}
			.searchBtn{
				display: block;position: absolute;right: 16rpx;top: 12rpx;content: '';
				width: 36rpx;height: 36rpx;background: url('@/static/image/chat/icon_search.png') no-repeat center;
				background-size: 100%;
			}
		}
		.tips{
			position: absolute;bottom: -100rpx;left: 0;height: 100rpx;width: 100%;z-index: 10;
			display: flex;align-items: flex-start;justify-content: space-between;
			padding: 20rpx 32rpx;box-sizing: border-box;color: #9954FE;
			.backBtn{
				width: 140rpx;height: 42rpx;text-align: center;font-size: 24rpx;line-height: 42rpx;
				background: #9954FE;color: #fff;
				box-shadow: 0rpx 3rpx 6rpx 1rpx rgba(0,0,0,0.16);
				border-radius: 30rpx;
			}
		}
	}
	.chatMain{
		width: 100%;height: calc(100vh - 250rpx);overflow-y: scroll;
		position: absolute;top: 248rpx;left: 0;padding: 0 28rpx;box-sizing: border-box;
		
	}
	&.dark{
		background: #111;
		.positionBox{
			background: #1c1c1c;
			.currentPos{
				color: #d2d2d2;
			}
			.searchBox{
				input{
					border: 2rpx solid #333;
					background: rgba(0,0,0,0.5);color: #d2d2d2;
				}
				
			}
		}
		.circleBox{
			background: #111;
		}
	}
	
}
.ruleTips{
		padding: 20rpx 32rpx;font-size: 30rpx;box-sizing: border-box;text-align: center;
	}
</style>
