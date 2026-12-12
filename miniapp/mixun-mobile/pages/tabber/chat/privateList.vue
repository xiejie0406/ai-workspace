<template>
	<view class="circleList" :class="{'dark':isDark == 1}">
		<u-navbar :is-back="false" title="私信" 
		:background="{ background: isDark == 1 ? '#181818':'#fff' }" 
		:title-color="isDark == 1 ? '#fff':'#000'"
		:border-bottom="false"
		></u-navbar>
		<scroll-view style="height: 100%;width:100%;" :scroll-y="true" @scrolltolower="scrollBottom">
			<uni-swipe-action>
				<uni-swipe-action-item v-for="(item, index) in list" :key="index" :right-options="options" @click="swipeClick($event, index)" @change="swipeChange($event, index)">
					<view class="circleItem2" @click="goPrivate(item)">
						<view class="avatar" v-if="item.userinfo.icon">
							<image :src="item.userinfo.icon"></image>
						</view>
						<view class="contents2">
							<view class="name havebtn">
								<view class="u-line-2">{{ item.remarkName || item.userinfo.nickname }}</view>
								<view class="time">{{formatShowTime(item.updateTime)}}</view>
							</view>
							<view class="newmsg">
								<view class="u-line-1 emojifont">{{formatMsg(item.lastMsg)}}</view>
								<u-badge type="error" :count="item.unreadNum" :offset="[0,0]"></u-badge>
							</view>
						</view>
					</view>
				</uni-swipe-action-item>
			</uni-swipe-action>
			<!-- <u-swipe-action :show="item.show" :index="index" 
				v-for="(item, index) in list" :key="index" 
				@click="click" @content-click="goPrivate(item)" @open="open"
				:options="options"
				:bg-color="isDark == 1 ? '#181818':'#fff'"
			>
				<view class="circleItem2">
					<view class="avatar" v-if="item.userinfo.icon">
						<image :src="item.userinfo.icon"></image>
					</view>
					<view class="contents2">
						<view class="name havebtn">
							<view class="u-line-2">{{ item.remarkName || item.userinfo.nickname }}</view>
							<view class="time">{{formatShowTime(item.updateTime)}}</view>
						</view>
						<view class="newmsg">
							<view class="u-line-1 emojifont">{{formatMsg(item.lastMsg)}}</view>
							<u-badge type="error" :count="item.unreadNum" :offset="[0,0]"></u-badge>
						</view>
					</view>
				</view>
			</u-swipe-action> -->
			<u-loadmore :status="status" :icon-type="iconType" :load-text="loadText" :margin-top="30" :margin-bottom="30" />
		</scroll-view>
		<u-modal v-model="showDelete" :content="delContent" :show-cancel-button="true" @confirm="handleDelete" @cancel="handleCancel"></u-modal>
		<u-modal v-model="showRemark" :title="`修改备注名`" :show-cancel-button="true" @confirm="handleRemark" @cancel="handleCancel">
			<view class="slot-content" style="padding: 40rpx;box-sizing: border-box;">
				<u-input v-model="remarkName" type="text" :border="true" placeholder="请输入备注名称"  />
			</view>
		</u-modal>
	</view>
	<!-- <view class="tc emptyBox" :class="{'dark':isDark == 1}" v-else>
		- 暂无信息 -
	</view> -->
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { connectSocket } from '@/utils/ws.js'
	import { getPrivateList, delPrivateUser, remarkPrivateUser } from '@/api/chat.js'
	import { aesEncrypt,aesDecrypt } from '@/utils/chatencrypt.js';
	export default {
		data() {
			return {
				uid: 0,
				shadowStyle: {
					paddingTop: "0rpx",
					paddingBottom: "10rpx",
					marginTop: "20rpx"
				},
				list: [],
				status: 'loadmore',
				iconType: 'flower',
				loadText: {
					loadmore: '上拉或点击加载更多',
					loading: '努力加载中',
					nomore: '实在没有了'
				},
				options: [
					{
						text: '备注',
						style: {
							backgroundColor: '#9954FE'
						}
					},
					{
						text: '删除',
						style: {
							backgroundColor: '#dd524d'
						}
					}
				],
				showRemark: false,
				showDelete: false,
				delContent: '是否确认删除该好友聊天记录？',
				activeIndex: null,
				remarkName: '',
				unreadTimer: null,
				queryParams: {
					page: 1,
					size: 10
				}
			};
		},
		computed:{
			...mapGetters(["cachedChatMsgs","totalPrivateMsgs","isDark","unreadMsgNums"])
		},
		watch:{
			unreadMsgNums: {
				handler(newVal,oldValue){
					this.queryParams.page = 1
					this.getList()
					// uni.showToast({
					//     title: '监听到底部私信总数变化，刷新私信列表======',
					//     duration: 3000,
					//     icon: "none"
					// })
				},
				deep: true
			},
			// totalPrivateMsgs: {
			// 	handler(newVal,oldValue){
			// 		console.log(newVal)
			// 		this.queryParams.page = 1
			// 		this.getList()
			// 	},
			// 	deep: true
			// },
			isDark: {
				handler(newVal,oldValue){
					this.$tools.setThemeStyle(newVal)
				},
				deep: true,
				immediate: true
			}
		},
		onShow() {
			this.uid = uni.getStorageSync('uid') || 0;
			this.getList()

			connectSocket()
			this.$tools.setThemeStyle(this.isDark)
			
		},
		onHide(){
			this.clearTimer()
		},
		methods:{
			clearTimer(){
				clearInterval(this.unreadTimer)
				this.unreadTimer = null
			},
			setUnreadTimer(){
				let _this = this
				if(this.unreadTimer){
					return false
				}
				this.unreadTimer = setInterval(() => {
					_this.getUnreadNums()
				},1000)
			},
			getUnreadNums(){
				return this.$store.dispatch('chatMsg/refreshUnreadMsgnums').catch(() => {})
			},
			formatMsg(str){
				if(str && str.indexOf('data:image') > -1){
					return '[图片]'
				}else if(str && str != ''){
					return aesDecrypt(str)
				}else{
					return ' '
				}
			},
			formatShowTime(str){
				let todayDate = new Date().setHours(0,0,0,0)
				let timeDate = new Date(str).setHours(0,0,0,0)
				if(todayDate == timeDate){
					return this.$tools.parseTime(str,'{h}:{i}')
				}else{
					return this.$tools.parseTime(str,'{y}/{m}/{d} {h}:{i}')
				}
			},
			setNewMsg(arr){
				for (const i in arr) {
				  this.list.filter(item => item.relatedUid == i).map((item) => {
					  let index = arr[i].length - 1
					  item.lastMsg = arr[i][index].msgContent
				  })
				}
			},
			scrollBottom(){
				if(this.status == 'nomore') return ;
				this.status = 'loading';
				this.queryParams.page ++;
				this.getList()

			},
			getList(){
				let _this = this
				getPrivateList(this.queryParams).then((res) => {
					if(this.queryParams.page === 1){
						this.list = res.data
					}else{
						this.list = this.list.concat(res.data)
					}
					this.list.map((val, idx) => {
						this.list[idx].show = false;
					})

					setTimeout(() => {
						_this.setUnreadTimer()
					},1000)
					this.setNewMsg(this.cachedChatMsgs)
					if(res.data.length < this.queryParams.size) this.status = 'nomore';
					else this.status = 'loading';
				}).catch((err) => {

				})
			},
			swipeChange(e, index) {


				this.activeIndex = index
			},
			swipeClick(e, index) {
				let {
					content
				} = e;

				if (content.text === '删除') {
					this.showDelete = true
				}else if (content.text === '备注') {
					this.showRemark = true
				}
				// uni.showToast({
				// 	title: `点击了${e.content.text}按钮`,
				// 	icon: 'none'
				// });
			},
			click(index, index1){
				this.activeIndex = index
				if(index1 == 1) {
					this.showDelete = true
					// this.handleDelete(this.list[index])
				}else{
					this.showRemark = true
				}
			},
			open(index) {
				this.list[index].show = true;
				this.list.map((val, idx) => {
					if(index != idx) this.list[idx].show = false;
				})
			},
			handleCancel(){
				this.activeIndex = null
				this.showDelete = false
				this.showRemark = false
				this.remarkName = ''
				this.list.map((val, idx) => {
					this.list[idx].show = false;
				})
			},
			handleRemark(){
				let row = this.list[this.activeIndex] || {}
				if(!row.relatedUid){

					return false
				}
				if(!this.remarkName){
					uni.showToast({
						title: '备注名不能为空',
						icon: 'none'
					})
					return false
				}
				remarkPrivateUser({ relatedUid: row.relatedUid, remarkName: this.remarkName }).then((res) => {
					uni.showToast({
						title: '备注成功',
						icon: 'none'
					})
					this.getList()
				}).catch((err) => {

				})
			},
			handleDelete(){
				let row = this.list[this.activeIndex] || {}
				if(!row.relatedUid){

					return false
				}
				delPrivateUser({ relatedUid: row.relatedUid }).then((res) => {
					uni.showToast({
						title: '删除成功',
						icon: 'none'
					})
					this.getList()
				}).catch((err) => {

				})
			},
			goPrivate(row){
				let name = row.remarkName || row.userinfo.nickname
				uni.navigateTo({
					url: '/pages/tabber/chat/privateChat?id='+row.relatedUid+'&name='+name+'&unreadNum='+row.unreadNum
				})
			}
		}
	}
</script>
<style lang="scss" scoped>
	/* #ifndef APP-NVUE */
	 @font-face {
	   font-family: 'emojifont';
	   src: url('@/static/emojifont/emojifont.ttf') format('truetype');
	}
	/* #endif */
// :deep(.u-swipe-action) {
// 			width: 100%!important;background: red;
// 		}
	.uni-scroll-view-content{
		width: 100%!important;background: red;
	}
.circleList{
		width: 100%;min-height: 100vh;
		.circleItem2{
			display: flex;align-items: flex-start;justify-content: flex-start;
			padding: 0 32rpx;box-sizing: border-box;width: 100%!important;
			.avatar{
				margin-top: 20rpx;flex-shrink: 0;
				width: 82rpx;height: 82rpx;border-radius: 20rpx;margin-right: 28rpx;overflow: hidden;
				image{
					width: 100%;height: 100%;
				}
			}
			.contents2{
				// min-width: calc(100vw - 184rpx);
				flex: 1;
				border-bottom: 1px solid rgba(112, 112, 112, 0.2);padding: 20rpx 0;
				.name{
					font-weight: 400;color: #333;font-size: 32rpx;
					&.havebtn{
						display: flex;align-items: center;justify-content: space-between;
					}
					.time{
						font-size: 24rpx;line-height: 42rpx;color: #ccc;
					}
					.joinBtn{
						width: 140rpx;height: 42rpx;text-align: center;font-size: 24rpx;line-height: 42rpx;
						background: #9954FE;color: #fff;flex-shrink: 0;
						box-shadow: 0rpx 3rpx 6rpx 1rpx rgba(0,0,0,0.16);
						border-radius: 30rpx;
					}
				}
				.newmsg{
					color: #9c9c9c;font-size: 28rpx;line-height: 30rpx;margin-top: 8rpx;min-height: 30rpx;
					position: relative;width: 100%;padding-right: 36rpx;box-sizing: border-box;
				}
				
			}
		}
		&.dark{
			background: #111;
			.circleItem2{
				.contents2{
					border-bottom: 1px solid #181818;
					.name{
						color: #d2d2d2;
						.time{
							color: #333;
						}
					}
					.newmsg{
						color: #666;
					}
				}
				
			}
		}
	}
	.emptyBox{
		height: 100vh;
		&.dark{
			background: #111;color: #666;padding-top: 100rpx;box-sizing: border-box;
		}
	}
</style>
