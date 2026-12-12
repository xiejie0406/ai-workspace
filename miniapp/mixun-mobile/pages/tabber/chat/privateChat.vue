<template>
	<view class="chatBox" :class="{'dark':isDark == 1}">
		<u-navbar :title="nickname"
			:autoBack="true"
			:background="isDark == 1 ? backgroundDark:backgroundLight"
			:title-color="isDark == 1 ? '#d2d2d2' : '#181818'"
			:back-icon-color="isDark == 1 ? '#d2d2d2' : '#181818'"
			:border-bottom="false"
		>
			<template #right><view  style="margin-right: 40rpx;" @click="handleCancel" >
				<u-icon name="edit-pen" :color="isDark == 1 ? '#d2d2d2' : '#181818'" size="28"></u-icon>
			</view></template>
		</u-navbar>
		<!-- 聊天界面 -->
		<view class="chatMain" v-if="toUid">
			<!-- // 聊天类型：1私聊 2群聊 3广播 4圈子聊 -->
			<chatmsg :chatType="chatType" :toUid="toUid" :msgList="msgList" :triggered="triggered" :nomore="nomore" @refresh="refresh" />
		</view>
		<u-modal v-model="showRemark" :title="`修改备注名`" :show-cancel-button="true" @confirm="handleRemark" @cancel="handleCancel">
			<view class="slot-content" style="padding: 40rpx;box-sizing: border-box;">
				<u-input v-model="remarkName" type="text" :border="true" placeholder="请输入备注名称"  />
			</view>
		</u-modal>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { connectSocket, close } from '@/utils/ws.js'
	import { getAroundBroadcast, getPrivateMsgList, getMsgDetail, remarkPrivateUser,readMsg } from '@/api/chat.js'
	import chatmsg from '@/components/chats/chatmsg.vue'
	export default {
		components: { chatmsg },
		data() {
			return {
				backgroundDark:{
					backgroundColor: '#181818'
				},
				backgroundLight:{
					backgroundColor: '#ffffff'
				},
				type: 'privateChat',
				chatType: 1,
				nickname: '',
				uid: 0,
				toUid: 0,
				msgList: [],
				triggered: false,
				nomore: false,
				showRemark: false,
				remarkName: '',
				queryParams: {
					page: 1,
					size: 10
				}
			}
		},
		onLoad(e) {

			this.toUid = e.id
			this.nickname = e.name
		},
		onShow() {
			if(this.isUpload){
				return false
			}
			this.$tools.setThemeStyle(this.isDark)
			this.$store.dispatch('chatMsg/addMsgType', this.chatType);
			// connectSocket()
			this.uid = uni.getStorageSync('uid') || 0;
			this.$store.dispatch('chatMsg/clearPrivateMsgsTotal', { type:this.type, uid: this.uid, toUid:this.toUid });
			this.getHistoryList()
		},
		onHide() {
			if(this.isUpload){
				return false
			}
			if(this.msgList.length > 0){
				let newIndex = this.msgList.length - 1;
				let newId = this.msgList[newIndex].id

				this.setReadMsg(newId)
			}
			// close()
			// this.$store.dispatch('chatMsg/clearCacheMsgs', { type:this.type, uid: this.uid, toUid:this.toUid });
		},
		onUnload() {
			if(this.isUpload){
				return false
			}
			if(this.msgList.length > 0){
				let newIndex = this.msgList.length - 1;
				let newId = this.msgList[newIndex].id

				this.setReadMsg(newId)
			}
		},
		computed:{
			...mapGetters(['latitude','longitude','cachedChatMsgs','hideTabBar','isUpload','isDark',"unreadMsgNums"])
		},
		watch:{
			cachedChatMsgs: {
				handler(newVal,oldValue){
					if(this.toUid){
						this.msgList = newVal[this.toUid] || oldValue[this.toUid]
						this.msgList.forEach((item,index) => {
							if(item.quoteMsgId && !item.quoteMsgItem){
								getMsgDetail({msgId: item.quoteMsgId}).then((res) => {
									item.quoteMsgItem = res.data
									this.$store.dispatch('chatMsg/updateCacheMsgs', item);
								})
							}
						})
						this.$store.dispatch('chatMsg/clearPrivateMsgsTotal', { type:this.type, uid: this.uid, toUid:this.toUid });
						if(this.msgList.length > 0){
							let newIndex = this.msgList.length - 1;
							let newId = this.msgList[newIndex].id

							this.setReadMsg(newId)
						}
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
			setReadMsg(id){
				return readMsg({id:id, fromUid:this.toUid}).then(() => this.$store.dispatch('chatMsg/refreshUnreadMsgnums')).catch(() => {})
			},
			refresh(val){
				this.triggered = val
				if(val){
					this.queryParams.page ++
					this.getHistoryList({maxId: this.msgList[0].id})
				}
			},
			getHistoryList(){
				this.queryParams.latitude = this.latitude
				this.queryParams.longitude = this.longitude
				this.queryParams.fromUid = this.toUid
				let _this = this
				getPrivateMsgList(this.queryParams).then((res) => {

					setTimeout(() => {
						_this.triggered = false
					},1000)
					if(_this.msgList.length == 0){
						_this.msgList = _this.cachedChatMsgs[_this.toUid] || []
					}
					if(res.data && res.data.length > 0){
						res.data.map((item) => {
							_this.$store.dispatch('chatMsg/updateCacheMsgs', item);
						})
						let newIndex = res.data.length - 1;
						let newId = res.data[newIndex].id
						_this.setReadMsg(newId)
					}
					if(res.data.length < _this.queryParams.size){
						_this.nomore = true
					}
				})
			},
			
			likeList(){
				uni.navigateTo({
					url: '/pages/tabber/chat/like'
				})
			},
			handleRemark(){
				if(!this.remarkName){
					uni.showToast({
						title: '备注名不能为空',
						icon: 'none'
					})
					return false
				}
				remarkPrivateUser({ relatedUid: this.toUid, remarkName: this.remarkName }).then((res) => {
					uni.showToast({
						title: '备注成功',
						icon: 'none'
					})
					this.nickname = this.remarkName
				}).catch((err) => {

				})
			},
			handleCancel(){
				this.showRemark = !this.showRemark
				this.remarkName = ''
			},
		}
	}
</script>

<style lang="scss" scoped>
.chatBox{
	position: relative;background: #F0F0F0;
	width: 100%;height: 100vh;
	
	.chatMain{
		width: 100%;height: calc(100vh - 128rpx);overflow-y: scroll;
		position: absolute;top: 128rpx;left: 0;padding: 0 28rpx;box-sizing: border-box;
		
	}
	&.dark{
		background: #111;
	}
}
</style>
