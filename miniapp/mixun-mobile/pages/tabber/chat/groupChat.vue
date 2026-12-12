<template>
	<view class="chatBox">
		<u-navbar
			:title="groupName"
			:autoBack="true"
		>
		</u-navbar>
		<!-- 聊天界面 -->
		<view class="chatMain" v-if="groupId">
			<!-- // 聊天类型：1私聊 2群聊 3广播 4圈子聊 -->
			<chatmsg :chatType="chatType" :groupId="groupId" :msgList="msgList" :triggered="triggered" :nomore="nomore" @refresh="refresh" />
		</view>
		
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { connectSocket, close } from '@/utils/ws.js'
	import { getAroundBroadcast, getGroupMsgList, getCircleMsgList, updateChatCircleType, getMsgDetail } from '@/api/chat.js'
	import chatmsg from '@/components/chats/chatmsg.vue'
	export default {
		components: { chatmsg },
		data() {
			return {
				chatType: 4,
				type: 'circleChat',
				uid: 0,
				groupId: 0,
				groupName: '',
				msgList: [],
				triggered: false,
				nomore: false,
				queryParams: {
					page: 1,
					size: 10
				}
			}
		},
		onLoad(e) {

			this.groupId = e.id
			this.groupName = e.name || '圈子聊'
			this.uid = uni.getStorageSync('uid') || 0;
			this.inoutCircle(1)
			// updateChatCircleType({id: this.groupId, type: 1}).then((res) => {
			// 	console.log(res)
			// 	this.$store.dispatch('chatMsg/clearCacheMsgs', { type:this.type, groupId:this.groupId });
			// })
		},
		onShow() {
			this.uid = uni.getStorageSync('uid') || 0;
			this.$store.dispatch('chatMsg/addMsgType', this.chatType);
			// connectSocket()
			this.getHistoryList()
		},
		onHide() {
			this.inoutCircle(2)
			// this.$store.dispatch('chatMsg/clearCacheMsgs', { type:this.type, groupId:this.groupId });
		},
		computed:{
			...mapGetters(['latitude','longitude','cachedChatMsgs'])
		},
		watch:{
			cachedChatMsgs: {
				handler(newVal,oldValue){
					if(this.groupId){
						this.msgList = newVal[this.groupId] || []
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
		},
		methods: {
			refresh(val){
				this.triggered = val
				if(val){
					this.queryParams.page ++
					this.getHistoryList({maxId: this.msgList[0].id})
				}
			},
			getHistoryList(query = null){
				this.queryParams.latitude = this.latitude
				this.queryParams.longitude = this.longitude
				this.queryParams.groupId = this.groupId
				if(query){
					this.queryParams = Object.assign(this.queryParams,query)
				}
				let _this = this
				getCircleMsgList(this.queryParams).then((res) => {

					setTimeout(() => {
						_this.triggered = false
					},1000)
					res.data.map((item) => {
						this.$store.dispatch('chatMsg/updateCacheMsgs', item);
					})
					if(res.data.length < this.queryParams.size){
						this.nomore = true
					}
					// this.msgList = this.cachedChatMsgs[this.groupId] || []
				})
			},
			inoutCircle(type){
				updateChatCircleType({id: this.groupId, type: type}).then((res) => {

					if(type == 2){
						close()
					}else{
						connectSocket({ groupId: this.groupId })
					}
					this.$store.dispatch('chatMsg/clearCacheMsgs', { type:this.type, groupId:this.groupId });
				})
			},
			likeList(){
				uni.navigateTo({
					url: '/pages/tabber/chat/like'
				})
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
	
}
</style>
