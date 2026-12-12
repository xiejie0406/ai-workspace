<template>
	<view class="chatMsgs" id="viewMains" @click="clearPopover"  @longpress="longPressEmpty()" :class="{'showEmoji': showEmoji == true, 'dark': isDark == 1}">
		<scroll-view style="height: 100%;" 
			scroll-y="true"
			scroll-with-animation="true"
			refresher-enabled
			:refresher-background="isDark == 1 ? '#111' : '#F0F0F0'"
			:refresher-threshold="100"
			:refresher-triggered="triggeredStatus"
			:scroll-top="scrollTop"
			 @refresherrefresh="onRefresh"
			 @refresherrestore="onRestore" 
			 @refresherabort="onAbort">
		<view class="chatList" id="chatMains">
			<view class="chatItem mt10" v-if="chatType == 3 && regflag == 1">
				<view class="avatar">
					<image src="@/static/image/index/login_icon.jpg"></image>
					<!-- <view class="headname">官方</view> -->
				</view>
				<view class="msgMainBox">
					<view class="name">
						官方通知
						<i class="isvip"></i>
					</view>
					<view class="msgBox">
						<view class="msgMain">
							<view class="msg ad">
								欢迎使用密询，这里是附近聊圈子，可以与定位周边的人聊天。您也可以通过左上角“<u-icon name="arrow-down" color="#fff" size="28"></u-icon>”找到更多感兴趣的圈子加入聊天！
							</view>
						</view>
					</view>
				</view>
			</view>
			<view class="chatItem mt10" v-for="(item,index) in messageItems" :key="index" :class="item.userinfo && item.userinfo.uid == uid && chatType == 1 ? 'right' : ''">
				
				<template v-if="item.userinfo">
				<view class="avatar">
					<image v-if="groupId && avaTempUrl(groupId,item.userinfo.uid,item.userinfo.icon)" :src="avaTempUrl(groupId,item.userinfo.uid,item.userinfo.icon)"></image>
					<image v-else-if="item.userinfo && item.userinfo.icon" :src="item.userinfo.icon"></image>
					<view v-else class="headname">{{item.userinfo.nickname || ''}}</view>
				</view>
				<view class="msgMainBox">
					<view class="name">
						{{item.userinfo.nickname}}
						<span class="time" v-if="chatType == 1">{{formatShowTime(item.msgTime)}}</span>
						<span class="distance" v-if="item.distance">{{item.distance}}</span>
						<!-- islocaluser == 0显示 -->
						<i class="islocalIcon" v-if="item.islocaluser == 0" @click.stop="toastMsg(item)" ></i>
					</view>
					<view class="msgBox">
						<view class="msgMain" :id="'contentView_'+index">
							<view class="msg emojifont" v-if="item.msgType == 1"
								@click.stop="clickMsg(item)"
								
								v-text="formatChatMsg(item.msgContent)" style="white-space:pre-wrap"
							></view>
							<!-- <view class="msg emojifont" v-if="item.msgType == 1"
								@longpress.stop="longPress(item)"
								@touchmove="gtouchmove(item)"
								@touchend="gtouchend(item)"
								v-html="formatEmojiMsg(item.msgContent)"
							></view> -->
							<!-- <view class="msg" v-else-if="item.msgType == 2"
								@longpress.stop="longPress(item)"
								@touchmove="gtouchmove(item)"
								@touchend="gtouchend(item)"
							><image class="msgImg" mode="widthFix" :src="item.msgContent"></image></view> -->
							<view class="msg" v-else-if="item.msgType == 2"
								@click.stop="clickMsg(item)"
								
							><image class="msgImg" mode="widthFix" :src="formatTempPic(item)"></image></view>
							<view class="btns" v-show="item.showPopover">
								<view class="btnItem" v-if="item.msgType == 1" @click.stop="copyMsg(item)" >
									<image src="/static/image/chat/icon_copy1.png"></image>
									<text>复制</text>
								</view>
								<view class="btnItem" v-if="item.msgType == 2" @click.stop="viewMsg(item)" >
									<image src="/static/image/chat/icon_copy1.png"></image>
									<text>查看</text>
								</view>
								<view class="btnItem" @click.stop="likeMsg(item)" >
									<image src="/static/image/chat/icon_like.png"></image>
									<text>点赞</text>
								</view>
								<view class="btnItem" v-if="chatType != 1" @click.stop="privateMsg(item)" >
									<image src="/static/image/chat/icon_privatechat.png"></image>
									<text>私聊</text>
								</view>
								<view class="btnItem" @click.stop="replyMsg(item)" >
									<image src="/static/image/chat/icon_privatechat.png"></image>
									<text>回复</text>
								</view>
								<view class="btnItem" v-if="item.userinfo.uid != uid" @click.stop="shieldMsg(item)" >
									<image src="/static/image/chat/icon_shield.png"></image>
									<text>屏蔽</text>
								</view>
								<view class="btnItem" v-if="item.userinfo.uid != uid" @click.stop="reportMsg(item)" >
									<image src="/static/image/chat/icon_report.png"></image>
									<text>举报</text>
								</view>
							</view>
							<view class="likeBox" v-if="item.chatType != 1" @click.stop="likeMsg(item)" >
								<image src="/static/image/chat/icon_heart.png"></image>
								<view class="nums" v-if="item.likeNum">{{item.likeNum}}</view>
							</view>
							<view class="failIcon" v-if="item.isFail">
								<u-icon name="info-circle-fill" color="#fa3534" size="36"></u-icon>
							</view>
						</view>
						
					</view>
					<view class="replyBox emojifont" v-if="item.quoteMsgId && item.quoteMsgItem">
						{{item.quoteMsgItem.userinfo.nickname}}：
						<template v-if="item.quoteMsgItem.msgType == 2">
							<image class="msgImg" mode="widthFix" :src="formatTempPic(item.quoteMsgItem)"></image>
						</template>
						<template v-else-if="item.quoteMsgItem.msgType == 1">
							{{formatMsg(item.quoteMsgItem.msgContent)}}
						</template>
					</view>
				</view>
				</template>
			</view>
		</view>
		</scroll-view>
		<!-- 操作栏 -->
		<!-- <view class="optionBox">
			<view class="menuList">
				<template v-if="showMenu">
					<view class="menuItem" @click.native.stop="goHome()" @tap.stop="goHome()">
						<image src="/static/image/white/icon_home_n.png"></image>
					</view>
					<view class="menuItem" @click.native.stop="goHome()" @tap.stop="goHome()">
						<image src="/static/image/white/icon_nearby_n.png"></image>
					</view>
					<view class="menuItem" @click.native.stop="goHome()" @tap.stop="goHome()">
						<image src="/static/image/white/icon_looked_n.png"></image>
					</view>
					<view class="menuItem" @click.native.stop="goHome()" @tap.stop="goHome()">
						<image src="/static/image/white/icon_i_n.png"></image>
					</view>
					<view class="menuItem" @click.native.stop="goHome()" @tap.stop="goHome()">
						<image src="/static/image/white/icon_publish_n.png"></image>
					</view>
					<view class="menuBtn" @click.native.stop="showMenu = false" @tap.stop="showMenu = false">
						<image src="/static/image/chat/icon_close.png"></image>
					</view>
				</template>
				<view v-else class="menuBtn" @click.native.stop="showMenu = true" @tap.stop="showMenu = true">
					<image src="/static/image/chat/icon_menu.png"></image>
				</view>
			</view>
		</view> -->
		<!-- 发送 -->
		<view class="sendBox" :class="{'showEmoji': showEmoji == true}" :style="{bottom:hideTabBar&&chatType==4 ? 'calc(40rpx + 60px)' : '40rpx'}">
			<view class="replyBox" v-if="quoteMsgId">
				{{quoteMsgItem.userinfo.nickname}}：
				<template v-if="quoteMsgItem.msgType == 2">
					<image class="msgImg" mode="widthFix" :src="formatTempPic(quoteMsgItem)"></image>
				</template>
				<template v-else>{{formatMsg(quoteMsgItem.msgContent)}}</template>
				<view class="closebtn" @click.stop="clearQuoteMsg" >
					<u-icon name="close-circle" size="30"></u-icon>
				</view>
			</view>
			<!-- <view class="iconBox" @click.stop="handleEmoji" @tap.stop="handleEmoji">
				<image src="/static/image/chat/icon_chat.png"></image>
			</view> -->
			<view class="iconBox" @click.stop="handleFile" >
				<u-icon name="plus-circle" color="#9954FE" size="50"></u-icon>
			</view>
			<view class="sendMsgBox">
				<!-- <view class="msginput emojifont" v-html="formatEmojiMsg(content)" @click.stop="showKeyBoard" @tap.stop="showKeyBoard"></view> -->
				<!-- <editor id="editor" class="msginput emojifont" placeholder="输入内容.." @ready="onEditorReady" @input="contentChange"></editor> -->
				<input ref="msginput" class="emojifont" :value="content" confirm-type="send" placeholder="输入内容.." @input="contentChange" @confirm="sendContent" />
			</view>
			<view class="iconSendBox" @click.stop="sendTextMsg" >
				<image src="/static/image/chat/icon_send.png"></image>
			</view>
			<view class="emojiBox" v-if="showEmoji">
				<emojifontPopup ref="emojifont-popup"></emojifontPopup>
			</view>
		</view>
	</view>
</template>

<script>
import { isLegacyAdEntry } from '@/utils/advertisement.js'
	import { mapGetters,mapState } from 'vuex'
	import { connectSocket, sendMsg } from '@/utils/ws.js'
	import { imgPreview } from "@/utils/compressImg.js";
	import { getGroupMsgList, getAroundOnline, getAroundBroadcast, likeGroupMsg, getPrivateMsgList,
	 updateShield } from '@/api/chat.js'
	import { pathToBase64 } from 'image-tools'
	import { aesEncrypt,aesDecrypt } from '@/utils/chatencrypt.js';
	import { saveAvatarTemp, getAllAvaList,delAvaTemp } from '@/utils/avatemp.js';
	import { chatImageSource } from '@/utils/pictemp.js';
	import emojifontPopup from '@/uni_modules/emojifont-popup/components/emojifont-popup/emojifont-popup.vue';
	export default {
		props: {
		  // 聊天类型：1私聊 2群聊 3广播 4圈子聊
		  chatType: {
		    type: Number,
		    default: 2,
		  },
		  islocaluser: {
		    type: Number,
		    default: 0,
		  },
		  toUid: {
		    type: String,
		    default: '',
		  },
		  groupId: {
		    type: String,
		    default: '',
		  },
		  triggered: {
		    type: Boolean,
		    default: false,
		  },
		  nomore: {
		    type: Boolean,
		    default: false,
		  },
		  msgList: {
		    type: Array,
		    default: () => []
		  }
		},
		components:{
			emojifontPopup
		},
		data() {
			return {
				showMenu: false,
				content: '',//发送内容
				msgId: '',//前端生成一个全局唯一的消息id
				uid: 0,
				quoteMsgId: '',//引用消息ID
				quoteMsgItem: {},//引用消息内容
				timeOutEvent: null,//长按定时器
				isLongPress: false,//长按状态
				scrollTop: 0,
				scrollStatus: true,
				triggeredStatus: false,
				emojiList: [],
				showEmoji: false,
				testimg: '/static/emoji/artist_3d_default.png',
				quality: 0.7,
				inputFocus: false,
				editorCtx: null,
				sendLoading: false,
				
				
				
				
				
				
				tempAvas:[],
				avaTempListUrl: [],
				queryParams: {
					page: 1,
					size: 10
				}
			};
		},
		created() {
			this.uid = uni.getStorageSync('uid') || 0;
			// this.emojiList = this.$emojiData
			// console.log(this.emojiList)
		},
		computed:{
            messageItems() { return (this.msgList || []).filter(item => item && !isLegacyAdEntry(item)) },
			...mapGetters(['latitude','longitude','hideTabBar','isDark','regflag','name','avatar']),
			
			avaTempUrl(){
				return function(gid,uid,aurl){
					let _this = this;
					let str = `/${gid}/ava_${uid}.`;
					let url = '';
					for(let i = 0;i<_this.avaTempListUrl.length;i++){
						if(_this.avaTempListUrl[i].indexOf(str) > 0){
							url = _this.avaTempListUrl[i]
						}
					}
					if(!url){
						getAllAvaList(gid).then((res) => {
							_this.avaTempListUrl = res.length > 0 ? res : [];
							for(let i = 0;i<_this.avaTempListUrl.length;i++){
								if(_this.avaTempListUrl[i].indexOf(str) > 0){
									url = _this.avaTempListUrl[i]
								}
							}
							if(!url && aurl){
								if(!this.tempAvas.includes(aurl)){
									this.tempAvas.push(aurl)
									saveAvatarTemp(aurl,gid,uid)

								}else{
									// console.log('正在缓存====')
								}
							}
							return url
						})
					}else{
						return url
					}
				}
			}
		},
		watch:{
			msgList: {
				handler(newVal,oldValue){
					if(newVal){
						this.handleScroll()
					}
				},
				deep: true,
				immediate: true
			},
			triggered: {
				handler(newVal,oldValue){
					this.triggeredStatus = newVal
					this.scrollStatus = !newVal
				},
				deep: true,
				immediate: true
			}
		},
		methods:{
			
			
			//广告图片查看
			
			//隐藏广告
			
			
			// actionType动作类型，1、展示 2点击 3下载 4购买
			
			
			//视频播放
			
			
			
			
			
			formatMsg(str){
				if(!str){
					return ''
				}
				return aesDecrypt(str)
			},
			showKeyBoard(){
				let _this = this
				this.inputFocus = false;
				this.$nextTick(() => {
					_this.inputFocus = true;
				})
				// this.$refs.msginput.click()

			},
			onEditorReady(){
				// #ifdef APP-PLUS || H5 ||MP-WEIXIN
				uni.createSelectorQuery().select('#editor').context((res) => {
				  this.editorCtx = res.context
				}).exec()
				// #endif
			},
			rpxTopx(px){
				let deviceWidth = uni.getWindowInfo().windowWidth
				let rpx = ( 750 / deviceWidth ) * Number(px)
				return Math.floor(rpx)
			},
			handleScroll(){
				if(this.scrollStatus){
					this.$nextTick(()=>{
						const query = uni.createSelectorQuery().in(this);
						query.select('#viewMains').boundingClientRect()
						query.select('#chatMains').boundingClientRect()
						query.exec(data => {
						  if(data[1].height > data[0].height){
							  this.scrollTop = this.rpxTopx(data[1].height - data[0].height)
						  }
						});
					})
				}
			},
			onRefresh(){
				if(!this.nomore){
					this.$emit('refresh',true)
				}else{
					this.triggeredStatus = true
					let _this = this
					setTimeout(() => {
						this.triggeredStatus = false
					},1000)
					uni.showToast({
						title: '没有更多了～',
						icon: 'none'
					})
				}

			},
			onRestore(){
				this.triggeredStatus = 'restore'
			},
			onAbort(){
				console.error('onAbort')
			},
			contentChange({ detail } = e){
				if(this.sendLoading){
					return false
				}
				this.content = detail.value
				// this.content = detail.text
			},
			sendContent({ detail } = e){
				if(this.sendLoading){
					return false
				}
				this.content = detail.value
				// this.content = detail.text
				this.sendTextMsg()
			},
			sendTextMsg(){
				if(!this.content){
					uni.showToast({
						title: '发送内容不能为空',
						icon: 'none'
					})
					return false
				}
				let args = {
					type: this.getSendType(this.chatType),
					uid:this.uid,
					msgId:this.getRandomNum(),
					msgType:1,// msgType：消息类型：1-文字消息
					optype:1,// optype：操作类型：1-发送
					chatType:this.chatType,
					msgContent:aesEncrypt(this.content),
					longitude:this.longitude,
					latitude:this.latitude
				}
				if(this.toUid){//私聊
					args.toUid = this.toUid
				}
				if(this.groupId){//圈子聊
					args.groupId = this.groupId
				}
				if(this.quoteMsgId){//回复
					args.quoteMsgId = this.quoteMsgId
					args.reply = this.quoteMsgItem.fromUid
				}
				if(this.chatType == 3){//附近聊（是否当前位置0是，1不是）
					args.islocaluser = this.islocaluser
				}

				this.sendLoading = true
				sendMsg(args).then((res) => {
					this.content = ''
					uni.showToast({
						title: '发送成功',
						icon: 'none'
					})
					this.clearQuoteMsg()
					this.sendLoading = false
				}).catch(() => {
					let failMsg = { isFail: true, userinfo: {
						uid: this.uid,
						nickname: this.name,
						icon: this.avatar
					}, ...args }
					this.msgList.push(failMsg)
					uni.showToast({
						title: '发送失败',
						icon: 'none'
					})
					this.content = ''
					this.clearQuoteMsg()
					this.sendLoading = false
				})
			},
			sendImageMsg(img){
				if(!img){
					uni.showToast({
						title: '发送内容不能为空',
						icon: 'none'
					})
					return false
				}
				let args = {
					type: this.getSendType(this.chatType),
					uid:this.uid,
					msgId:this.getRandomNum(),
					msgType:2,// msgType：消息类型：1-文字消息
					optype:1,// optype：操作类型：1-发送
					chatType:this.chatType,
					msgContent:img,
					longitude:this.longitude,
					latitude:this.latitude
				}
				if(this.toUid){//私聊
					args.toUid = this.toUid
				}
				if(this.groupId){//圈子聊
					args.groupId = this.groupId
				}
				if(this.quoteMsgId){//回复
					args.quoteMsgId = this.quoteMsgId
					args.reply = this.quoteMsgItem.fromUid
				}
				if(this.chatType == 3){//附近聊（是否当前位置0是，1不是）
					args.islocaluser = this.islocaluser
				}
				this.sendLoading = true

				sendMsg(args).then((res) => {
					uni.showToast({
						title: '发送成功',
						icon: 'none'
					})
					this.clearQuoteMsg()
					this.sendLoading = false
				}).catch(() => {
					let failMsg = { isFail: true, userinfo: {
						uid: this.uid,
						nickname: this.name,
						icon: this.avatar
					}, ...args }
					this.msgList.push(failMsg)
					uni.showToast({
						title: '发送失败',
						icon: 'none'
					})
					this.clearQuoteMsg()
					this.sendLoading = false
				})
			},
			getSendType(val){
				//1私聊privateChat 2群聊groupChat  3广播broadcastChat  4圈子聊circleChat
				let type = ''
				switch(val){
					case 1:
						type = 'privateChat'
						break;
					case 2:
						type = 'groupChat'
						break;
					case 3:
						type = 'broadcastChat'
						break;
					case 4:
						type = 'circleChat'
						break;
					default:
						type = ''
						break;
				}
				return type
			},
			getRandomNum(){
				let date = new Date()
				let time = date.getTime()
				let num = Math.ceil(Math.random()*1000)
				return time + '_' + num + '_' + this.uid
			},
			formatTempPic(row){
				let gid = ''
				if(row.groupId){
					gid = this.chatType+'_'+this.groupId
				}else{
					gid = this.toUid
				}
				return chatImageSource(row.msgContent,gid,row.msgId)
			},
			longPressEmpty(){
				let val = 0
				if(!this.hideTabBar){
					val = 1
				}


				this.$store.dispatch('app/updateHideTabbar', val);

			},
			//长按事件（起始）
			longPress(row){
				if(this.isLongPress){
					this.resetBtns(row)
				}
			},
			gtouchmove(row){
				this.isLongPress = false
				if(row.msgType == 2){
					this.viewMsg(row)
				}
			},
			gtouchend(item){
				this.isLongPress = true
				
			},
			clickMsg(row){
				this.resetBtns(row)
				if(row.msgType == 2){
					this.viewMsg(row)
				}
			},
			resetBtns(row){
				let obj = Object.assign({},row)
				obj.showPopover = !row.showPopover
				this.$store.dispatch('chatMsg/updateCacheMsgs', obj);
			},
			clearPopover(){

				let _this = this
				this.msgList.filter((item) => {
					return item.showPopover
				}).map((item) => {
					item.showPopover = false
					_this.$store.dispatch('chatMsg/updateCacheMsgs', item);
				})
			},
			toastMsg(row){
				if(row.islocaluser == 0){
					uni.showToast({
						title: '来自远方的用户',
						icon: 'none',
						duration: 2000
					});
				}
			},
			copyMsg(row){
				let _this = this
				uni.setClipboardData({
				  data: aesDecrypt(row.msgContent),
				  success: function() {
					  _this.resetBtns(row)
				  }
				})
			},
			viewMsg(row){
				let _this = this
				this.$store.dispatch('app/updateIsUpload',1);

				uni.previewImage({
					current: 0,
					urls: [_this.formatTempPic(row)],
					complete() {
						_this.resetBtns(row)
					}
				})
			},
			likeMsg(row){
				let _this = this
				likeGroupMsg({ msgId: row.msgId }).then((res) => {
					uni.showToast({
						title: '点赞成功',
						icon: 'none'
					});
					let obj = Object.assign({},row);
					obj.likeNum++;
					_this.$store.dispatch('chatMsg/updateCacheMsgs', obj);
					if(row.showPopover){
						_this.resetBtns(row);
					}
					// row.showPopover = false
				}).catch(()=>{
					this.resetBtns(row)
				})

			},
			privateMsg(row){
				this.resetBtns(row)
				if(row.userinfo.uid == this.uid){
					uni.showToast({
						title: '不能和自己私聊哦～',
						icon: 'none'
					})
					return false
				}
				uni.navigateTo({
					url: '/pages/tabber/chat/privateChat?id='+row.userinfo.uid+'&name='+row.userinfo.nickname
				})
			},
			replyMsg(row){
				this.resetBtns(row)
				this.quoteMsgItem = Object.assign({},row)
				this.quoteMsgId = row.msgId
			},
			shieldMsg(row){
				if(!row.fromUid){

					return false
				}
				updateShield({ relatedUid: row.fromUid }).then((res) => {
					uni.showToast({
						title: '屏蔽成功',
						icon: 'none'
					})
					this.resetBtns(row)
					// row.showPopover = false
				}).catch(()=>{
					this.resetBtns(row)
				})

			},
			reportMsg(row){

				uni.navigateTo({
					url: '/pages/tabber/chat/report?uid='+row.userinfo.uid+'&name='+row.userinfo.nickname
				})
			},
			clearQuoteMsg(){
				this.showEmoji = false
				this.quoteMsgItem = {}
				this.quoteMsgId = ''
			},
			goHome(){

				uni.navigateTo({
					url: '/pages/tabber/chat/privateChat'
				})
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
			async handleEmoji(){
				this.showEmoji = !this.showEmoji
				if(this.showEmoji){
					await this.$nextTick()
					this.$refs['emojifont-popup'].open({
						confirm:(content)=>{
							this.content += '['+content+']'
							this.editorCtx.setContents({
								html: this.content
							})
						}
					})
				}
			},
			formatChatMsg(str){
				return aesDecrypt(str)
				// if(str.indexOf('[') > -1 && str.indexOf(']') > -1){
				// 	return str.replace(/\[/g,'<span style="font-size:24px">').replace(/\]/g,'</span>')
				// }else{
				// 	return str
				// }
			},
			handleFile(){
				let _this = this
				this.$store.dispatch('app/updateIsUpload',1);

				uni.chooseImage({
					success(img) {

						let arr = img.tempFiles
						arr.forEach((item) => {
							
							// if (item.size / 1000 / 1000 > 1){
								_this.compressImg(item.path)
							// }
							
						})
						// let arr = img.tempFilePaths
						// arr.forEach((item) => {
						// 	pathToBase64(item).then(base64 => {
						// 		_this.sendImageMsg(base64)
						// 		console.log(base64)
						// 	})
						// })
						setTimeout(() => {
							_this.$store.dispatch('app/updateIsUpload',0);
						},1000*arr.length)
					}
				})
			},
			compressImg(src){
				  let _this = this
				  uni.compressImage({
					  src: src,
					  quality: 10,
					  success: res => {
						  	pathToBase64(res.tempFilePath).then(base64 => {

						  		_this.sendImageMsg(base64)
						  	})
					  }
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
	.adControlsBox{
		padding: 32rpx;position: absolute;left: 0;top: 0;border-radius: 20rpx;
		width: 500rpx;background: #fff;z-index: 111;
		box-shadow: 10rpx 10rpx 20rpx 0rpx rgba(98,51,165,0.25);
		.grayTxt{
			color: #999;font-size: 24rpx;margin-top: 12rpx;
		}
		.blackTxt{
			color: #333;font-size: 28rpx;
		}
		.adbtns{
			display: flex;align-items: center;justify-content: space-between;flex-wrap: wrap;
			.btnItem{
				width: 48%;height: 60rpx;line-height: 60rpx;text-align: center;
				background: #eee;border-radius: 10rpx;color: #333;margin: 10rpx 0;
				font-size: 26rpx;
				&.active{
					background: #8f60fc;color: #eee;
				}
			}
		}
	}
	.chatMsgs{
		width: 100%;height: calc(100% - 160rpx);overflow-y: scroll;
		&.showEmoji{
			height: calc(100% - 460rpx);
		}
		&::after{
			content: '';display: block;width: 100%;height: 120rpx;position: absolute;top: 0;left: 0;
			background: linear-gradient(to bottom,#F0F0F0,transparent);
		}
		&.dark::after{
			background: linear-gradient(to bottom,#111,transparent);
		}
	}
	.chatList{
		width: 100%;padding: 0 8rpx 5rpx;box-sizing: border-box;
		
		.chatItem{
			width: 100%;display: flex;align-items: flex-start;margin-top: 37rpx;
			
			.avatar{
				width: 82rpx;height: 82rpx;flex-shrink: 0;border: 2rpx solid #fff;
				border-radius: 100%;margin-right: 14rpx;overflow: hidden;
				image{
					width: 100%;height: 100%;
				}
				.headname{
					background: #DDDDDD;color: #999;font-size: 28rpx;line-height: 34rpx;
					text-align: center;padding: 12rpx;box-sizing: border-box;min-height: 82rpx;
				}
			}
			.msgMainBox{
				flex: 1;
				.name{
					font-size: 20rpx;color: #999999;
					.time,.distance,.downloadBox{
						display: inline-block;margin-left: 8rpx;
					}
					.downloadBox{
						width: 90rpx;height: 30rpx;line-height: 30rpx;text-align: center;margin-bottom: 4rpx;
						font-size: 20rpx;background: rgba(143,96,252,0.6);color: #fff;border-radius: 8rpx;
						@for $i from 0 through 100 {
						    &.bg#{$i} {
								&::after{
									position: absolute;width: percentage($i / 100);height: 100%;
									left: 0;top: 0;content: '';background: rgba(143,96,252,1);
									border-radius: 8rpx;z-index: 0;
								}
						    }
						}
						.downloadTxt{
							width: 100%;height: 30rpx;line-height: 30rpx;text-align: center;
							z-index: 1;color: #fff;position: relative;
						}
					}
					.islocalIcon{
						margin-left: 8rpx;display: inline-block;
						width: 24rpx;height: 24rpx;
						background: url('@/static/image/chat/icon_distance.png') no-repeat;
						background-size: 100%;
					}
					.isvip{
						margin-left: 8rpx;display: inline-block;
						width: 24rpx;height: 24rpx;
						background: url('@/static/emoji/beating_heart_3d.png') no-repeat;
						background-size: 100%;
					}
				}
				.replyBox{
					background: #DDDDDD;color: #5E5E5E;display: inline-block;margin-top: 10rpx;
					padding: 10rpx 16rpx;border-radius: 10rpx;box-sizing: border-box;
					font-size: 24rpx;line-height: 30rpx;
					.msgImg{
						max-width: 100rpx;
					}
				}
			}
			&.right{
				flex-direction: row-reverse;
				.avatar{
					margin-right: 0;margin-left: 14rpx;
				}
				.msgMainBox{
					.name{
						text-align: right;
						flex-direction: row-reverse;display: flex;
						.time,.islocalIcon,.distance{
							margin-right: 8rpx;
							margin-left: 0;
						}
					}
					.replyBox{
						float: right;
					}
					.msgBox{
						
						
						.msgMain{
							flex-direction: row-reverse;display: flex;
							.msg{
								float: right;
								background: #9954FE;color: #fff;
							}
							.likeBox{
								margin-right: 10rpx;
								margin-left: 0;
							}
							.failIcon{
								margin-right: 10rpx;
								margin-left: 0;
							}
							.btns{
								position: absolute;right: 0;top: -76rpx;left: auto;
								justify-content: flex-end;
								&::after{
									content: '';display: block;position: absolute;
									right: 15%;bottom: -26rpx;left: auto;
								}
							}
						}
					}
				}
			}
			.msgBox{
				.msgMain{
					position: relative;
					display: flex;align-items: flex-end;
					justify-content: flex-start;
					.adConBox{
						// background: red;
						.hideBtn,.fullBtn{
							width: 100%;text-align: center;margin-bottom: 20rpx;
							padding: 10rpx 0;
							// background: white;
						}
					}
					.btns{
						position: absolute;left: 0;top: -76rpx;z-index: 111;
						display: flex;align-items: center;justify-content: flex-start;
						background: rgba(0,0,0,0.8);color: #fff;border-radius: 45rpx;
						height: 90rpx;padding: 12rpx 20rpx;
						.btnItem{
							padding: 0 16rpx;height: 100%;width: 80rpx;box-sizing: border-box;
							display: flex;flex-wrap: wrap;align-items:center;justify-content: center;
							image{
								width: 32rpx;height: 32rpx;
							}
							text{
								font-size:20rpx;
							}
						}
						&::after{
							content: '';display: block;position: absolute;
							left: 10%;bottom: -26rpx;
							width: 0;height: 0;border: 14rpx solid transparent;
							border-top-color: rgba(0,0,0,0.8);
						}
					}
					.msg{
						border-radius: 26rpx;background: #fff;padding: 18rpx 21rpx;
						box-shadow: 0rpx 3rpx 6rpx 1rpx rgba(0,0,0,0.16);
						color: #0C0C0C;width: fit-content;
						&.ad{
							background: #9954FE;color: #fff;
						}
						.msgImg{
							max-width: 200rpx;
						}
						.adImg,.adVideo{
							max-width: 400rpx;
						}
						.adVideo{
							width: 400rpx;height: 400rpx;overflow: hidden;display: flex;justify-content: flex-start;
						}
					}
					.likeBox{
						background: #D19FFF;color: #4C4C4C;border-radius: 15rpx;
						height: 35rpx;font-size: 20rpx;padding: 0 10rpx;
						display: flex;align-items: center;margin-left: 10rpx;
						flex-shrink: 0;
						box-shadow: 0rpx 3rpx 6rpx 1rpx rgba(0,0,0,0.16);
						image{
							width: 20rpx;height: 20rpx;
						}
						.nums{
							margin-left: 8rpx;
						}
					}
					.failIcon{
						margin-left: 10rpx;
					}
				}
				
			}
		}
	}
	.dark{
		.chatList{
			.avatar{
				border: 2rpx solid #181818;
				.headname{
					background: #1c1c1c;color: #666;
				}
			}
			.msgMainBox{
				.name{
					font-size: 20rpx;color: #666;
				}
				.replyBox{
					background: #282828;color: #666;
				}
			}
			.msgBox{
				.msgMain{
					.msg{
						background: #2c2c2c;
						box-shadow: 0rpx 3rpx 6rpx 1rpx rgba(0,0,0,0.16);
						color: #d2d2d2;
					}
				}
			}
			
		}
	}
	.optionBox{
		position: absolute;right: 32rpx;bottom: 162rpx;
		background: #fff;width: 116rpx;border-radius: 58rpx;
		box-shadow: 0rpx 4rpx 12rpx 1rpx rgba(0,0,0,0.16);transition: 0.3s;
		.menuList{
			width: 100%;display: flex;align-items: center;justify-content: flex-start;
			flex-wrap: wrap;padding: 16rpx 0;box-sizing: border-box;transition: 0.6s;
			.menuItem,.menuBtn{
				width: 100%;height: 90rpx;padding: 0 16rpx;box-sizing: border-box;
				display: flex;align-items: center;justify-content: center;
				image{width: 68rpx;height: 68rpx;}
			}
			.menuBtn{
				image{width: 56rpx;height: 56rpx;}
			}
		}
	}
	.sendBox{
		position: absolute;bottom: 40rpx;left: 50%;background: #fff;
		width: calc(100% - 62rpx);height: 90rpx;transform: translate(-50%,0);
		box-shadow: 0rpx 8rpx 17rpx 1rpx rgba(0,0,0,0.16);
		border-radius: 45rpx;z-index: 10;
		display: flex;align-items: center;justify-content: space-between;
		.iconBox{
			width: 50rpx;height: 50rpx;margin-left: 20rpx;flex-shrink: 0;
			image{width: 100%;height: 100%;}
		}
		.sendMsgBox{
			flex: 1;margin: 0 30rpx;
			.msginput{
				width: 100%;min-height: 70rpx!important;max-height: 70rpx!important;
				background: red;
				:deep(p) {
					font-style: normal!important;
				}
				:deep(.f52) {
					font-size: 52rpx!important;
				}
			}
		}
		.iconSendBox{
			flex-shrink: 0;width: 70rpx;height: 70rpx;margin-right: 30rpx;
			background: #9954FE;border-radius: 35rpx;
			display: flex;align-items: center;justify-content: center;
			image{width: 36rpx;height: 36rpx;}
		}
		.replyBox{
			position: absolute;bottom: 100rpx;left: 0;background: #DDDDDD;color: #5E5E5E;
			padding: 10rpx 48rpx 10rpx 16rpx;border-radius: 10rpx;width: 100%;box-sizing: border-box;
			font-size: 24rpx;line-height: 30rpx;
			display: flex;align-items: flex-start;
			.closebtn{
				position: absolute;right: 16rpx;top: 50%;transform: translate(0,-50%);
			}
			.msgImg{
				max-width: 100rpx;
			}
		}
		.emojiBox{
			position: absolute;bottom: -320rpx;left: 0;background: #DDDDDD;
			padding: 16rpx;border-radius: 10rpx;width: 100%;box-sizing: border-box;
			font-size: 24rpx;line-height: 30rpx;
			display: flex;align-items: flex-start;flex-wrap: wrap;justify-content: center;
			height: 300rpx;overflow-y: scroll;
			.emojiItem{
				width: 90rpx;height: 90rpx;padding: 12rpx;box-sizing: border-box;
				image{
					width: 100%;height: 100%;
				}
			}
		}
		&.showEmoji{
			bottom: 340rpx;
			
		}
	}
	.dark{
		.sendBox{
			background: #282828;
		}
		.replyBox{
			background: #282828;color: #666;
		}
		.sendMsgBox{
			color: #d2d2d2;
		}
		.emojiBox{
			background: #282828;
		}
	}
</style>
