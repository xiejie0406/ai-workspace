<template>
	<view :class="{'dark':isDark == 1}">
	<view class="conList" v-if="visibleList.length > 0">
		<scroll-view style="height: 100%;" :scroll-y="true" @scrolltolower="scrollBottom">
		<view class="conItem" v-for="(item,index) in visibleList" :key="index" @click="clearMsg">
			
			<template v-if="item.userinfo">
			<view class="headBox">
				<view class="avatar">
					<image :src="item.userinfo.icon || $resource('prod/common/avatar.png')"></image>
				</view>
				<view class="userInfo">
					<view class="name">
						{{ item.userinfo.nickname }}
						<i class="grade" v-if="formatLevel(item.userinfo.memberLevel) > 0" :class="'iconGrade'+formatLevel(item.userinfo.memberLevel)"></i>
						<view class="sex" :class="item.userinfo.sex == 1 ? 'men' : 'women'"><i></i></view>
					</view>
					<view class="time">发布于：{{ item.updateTime }}</view>
					<view class="time" v-if="hasDistance(item)">在{{ formatSpace(item.latitude,item.longitude) }}位置</view>
				</view>
				<view class="optionBox" v-if="type==2" @click="handleDelete(item)">
					<u-icon name="trash" size="28" :color="isDark == 1 ? '#fff':'#181818'"></u-icon>
				</view>
			</view>
			<view class="msgBox">
				<!-- <view class="title">我的天</view> -->
				<view class="msgContent" :class="{'more':item.isMore}" v-html="formatBr(item.content)"></view>
				<view class="imgList" v-if="item.img">
					<template v-for="(i,j) in formatImgs(item.img)" :key="j">
<image mode="aspectFill" :src="i" @click="previewImage(item.img,j)"></image>
					</template>
				</view>
				<view class="iconList" v-if="item.address">
					<view class="iconItem addr">
						<view class="iconImg">
							<image src="/static/image/nearby/icon_positioning.png"></image>
						</view>
						{{ item.address }}
					</view>
				</view>
				<view class="iconList">
					<view class="iconItem">
						<view class="iconImg small">
							<image src="/static/image/nearby/icon_read.png"></image>
						</view>
						{{ item.pv || '' }}
					</view>
					<view class="iconItem" @click.stop="pickShare(item)">
						<view class="iconImg">
							<image v-if="isDark == 1" src="/static/image/black/icon_forward_n.png"></image>
							<image v-else src="/static/image/white/icon_forward_n.png"></image>
						</view>
						{{ item.shareNum || '' }}
					</view>
					<view class="iconItem" @click.stop="pickComment(item)">
						<view class="iconImg">
							<image v-if="isDark == 1" src="/static/image/black/icon_comments_n.png"></image>
							<image v-else src="/static/image/white/icon_comments_n.png"></image>
						</view>
						{{ item.commentNum || '' }}
					</view>
					<view class="iconItem" @click.stop="pickLike(item)">
						<view class="iconImg" v-if="isDark == 1">
							<image v-if="item.isLike == false" src="/static/image/black/icon_Like_n.png"></image>
							<image v-else src="/static/image/black/icon_01Like_s.png"></image>
						</view>
						<view class="iconImg" v-else>
							<image v-if="item.isLike == false" src="/static/image/white/icon_Like_n.png"></image>
							<image v-else src="/static/image/white/icon_01Like_s.png"></image>
						</view>
						{{ item.likeNum || '' }}
					</view>
				</view>
				<view class="commentList" v-if="item.commentNum > 0 && item.isExpand">
					<u-divider bg-color="transparent" half-width="50%" margin-bottom="20">用户评论</u-divider>
					<template v-for="(e,i) in item.commentList" :key="e.id || i"><view class="headBox" v-if="e.commentId == 0">
						<view class="avatar">
							<image :src="e.userinfo.icon || $resource('prod/common/avatar.png')"></image>
						</view>
						<view class="userInfo">
							<view class="name">
							{{ e.userinfo.nickname }}
							<view class="sex" :class="item.userinfo.sex == 1 ? 'men' : 'women'"><i></i></view>
							</view>
							<view class="comments">{{e.commentContent}}</view>
							<view class="more">
								<view class="time">{{e.createTime}}</view>
								<view class="iconList">
									<view class="iconItem" @click.stop="pickShare(e)">
										<view class="iconImg small">
											<image :class="{'darks':isDark == 1}" src="/static/image/nearby/icon_02forward.png"></image>
										</view>
										{{ e.shareNum || '' }}
									</view>
									<view class="iconItem" @click.stop="pickComment(e,e.id)">
										<view class="iconImg small">
											<image :class="{'darks':isDark == 1}" src="/static/image/nearby/icon_02message.png"></image>
										</view>
										{{ e.commentNum || '' }}
									</view>
									<view class="iconItem" @click.stop="pickCommentLike(e,item.id)">
										<view class="iconImg small">
											<image :class="{'darks':isDark == 1}" v-if="e.isLike == false" src="/static/image/nearby/icon_02Like_n.png"></image>
											<image v-else src="/static/image/nearby/icon_02Like_s.png"></image>
										</view>
										{{ e.likeNum || '' }}
									</view>
									<view class="iconItem" v-if="uid && uid==e.uid" @click.stop="pickDelete(e,item.id)">
										<view class="iconImg small">
											<u-icon name="trash" size="32" color="#888"></u-icon>
										</view>
									</view>
								</view>
							</view>
							<template v-if="e.replyList && e.replyList.length > 0">
								<replyItem :talkid="item.id" :replyList="e.replyList" :uid="uid" 
									@pickShare="pickShare"
									@pickComment="(e,id)=>pickComment(e,id)"
									@pickCommentLike="(e,id)=>pickCommentLike(e,id)"
									@pickDelete="(e,id)=>pickDelete(e,id)"
								 />
							</template>
						</view>
					</view></template>
				</view>
				<!-- <view class="expandBox" :class="{'expand':item.isExpand}" v-if="item.commentNum > 0" @click.stop="getCommentList(item)"> -->
				<view class="expandBox" :class="{'expand':item.isExpand}" v-if="item.content && formatIsMore(item.content)" @click.stop="getFullMsg(item)">
					<image v-if="item.isMore" src="/static/image/nearby/icon_unfold.png"></image>
					<image v-else src="/static/image/nearby/icon_collapse.png"></image>
				</view>
			</view>
			</template>
			
		</view>
		<u-loadmore :status="status" :icon-type="iconType" :load-text="loadText" :color="isDark == 1 ? '#ccc' : '#606266'" :margin-top="30" :margin-bottom="30" />
		</scroll-view>
		<view class="commentBox" v-if="showComment">
            <view class="publishingNotice">{{ publishingNotice }}</view>
			<u-input type="text" v-model="commentMsg" 
				focus
				:placeholder="msg" 
				:customStyle="isDark == 1 ? inputStyleDark : inputStyle" 
				:clearable="false" 
				:border="false"
				 @input="commentChange"  
			 />
			<view v-if="showSend" class="btnBox" @click.stop="releaseComment">发送</view>
		</view>
		
		<u-modal v-model="showTips" :show-cancel-button="true" @confirm="confirmDelete" @cancel="cancelDelete">
			<view class="ruleTips">
				<view class="fs30 mb20 tc">是否确定删除此条说说？</view>
			</view>
		</u-modal>
		
		
	</view>
	<view class="emptyBox" v-else>
		<u-loading :show="loading" size="36"></u-loading>
		<view v-if="!loading">暂未有发布内容</view>
	</view>
	<u-mask :show="showLoading">
		<view class="emptyBox full">
			<u-loading :show="showLoading" size="40"></u-loading>
		</view>
	</u-mask>
	</view>
</template>

<script>
import { formatNearbyComments } from '@/utils/nearby-comments.js'
import { canShowDistance } from '@/utils/location-display.js'
import { isLegacyAdEntry } from '@/utils/advertisement.js'
import { runtime, localResource } from '@/utils/runtime.js'

	import { mapGetters,mapState } from 'vuex'
	import replyItem from './replyitem.vue'
	import { getPublishingPolicy, getNearbyList, getMyTalkList, shareNearbyTalk, getNearbyTalkDetail, commentNearbyTalk, delNearbyTalk,shareNearbyComment,delComment } from '@/api/nearby.js'
	export default {
		components: { replyItem },
		props: ['type','searchContent'],
		data() {
			return {
				showLoading: false,
				loading: false,
                listRequestId: 0,
				showFlag: true,
				
				
				
				status: 'loadmore',
				iconType: 'flower',
				loadText: {
					loadmore: '上拉或点击加载更多',
					loading: '努力加载中',
					nomore: '实在没有了'
				},
				inputStyle: {
					background: 'rgba(0,0,0,0.02)',
					flex: 1,
					width: '100%',
					borderRadius: '30rpx',
					margin: '0 16rpx',
					padding: '0 20rpx'
				},
				inputStyleDark: {
					color: '#ccc',
					background: '#333',
					flex: 1,
					width: '100%',
					borderRadius: '30rpx',
					margin: '0 16rpx',
					padding: '0 20rpx'
				},
				uid: 0,
				list: [],
				
				total: 0,
				msg: '友善评论，文明发言',
				commentMsg: '',
				commentId: '',//引用id
				talkId: '',//说说id
				showComment: false,
                publishingNotice: '内容审核状态读取中',
				showSend: false,
				address: '',
				latitude: 0,
				longitude: 0,
				isAgreeAddr: 0,//是否同意授权获取地址
				showTips: false,
				deleteId: null,
				clickFlag: true,
				queryParams: {
					page: 1,
					size: 10
				}
			}
		},
		computed:{
            visibleList() { return (this.list || []).filter(item => item && !isLegacyAdEntry(item)) },
			...mapGetters(['isDark'])
		},
		watch:{
			type(val){
				// this.queryParams = {
				// 	page: 1,
				// 	size: 10
				// }
				// this.getList(val)
				this.showFlag = true
				this.init()
			},
			searchContent(val){
				this.queryParams = {
					page: 1,
					size: 10,
					content: val,
				}

                this.list = []
                this.showLoading = true
				this.getList(this.type)
			}
		},
		created() {
			this.uid = uni.getStorageSync('uid') || 0;
			this.init()
		},
        mounted() {
            this.reachBottomHandler = () => this.getMore()
            this.refreshHandler = () => this.init()
            uni.$on('onReachBottom', this.reachBottomHandler)
            uni.$on('onRefresh', this.refreshHandler)
        },
        beforeUnmount() {
            this.listRequestId++
            uni.$off('onReachBottom', this.reachBottomHandler)
            uni.$off('onRefresh', this.refreshHandler)
        },
		methods: {
            hasDistance(item) {
                return canShowDistance(this.isAgreeAddr, this.latitude, this.longitude, item.latitude, item.longitude)
            },
            loadPublishingPolicy() {
                return getPublishingPolicy().then(res => {
                    const notice = res && res.data && res.data.notice
                    this.publishingNotice = typeof notice === 'string' && notice.trim() ? notice : '发布策略暂不可用，请稍后重试'
                }).catch(() => { this.publishingNotice = '发布策略暂不可用，请稍后重试' })
            },

			init(){
				if(!this.showFlag){
					return false
				}
				this.showLoading = true;
				this.loading = true;
				this.list = [];
				this.queryParams.page = 1;
                if (typeof this.searchContent === 'string' && this.searchContent !== '') this.queryParams.content = this.searchContent
                else delete this.queryParams.content
				
				this.isAgreeAddr = uni.getStorageSync('isAgreeAddr') || 0;
                this.latitude = this.isAgreeAddr ? uni.getStorageSync('latitude') : null;
                this.longitude = this.isAgreeAddr ? uni.getStorageSync('longitude') : null;
				this.getList(this.type)
			},
			
			
			
			// actionType动作类型，1、展示 2点击 3下载 4购买
			
			
			//视频播放
			
			
			
			
			
			scrollBottom(){

				this.getMore()
			},
			getMore() {
                if (this.loading) return
				if(this.status == 'nomore') return ;
				this.status = 'loading';
				this.queryParams.page ++;
				this.getList(this.type)
			},
			formatImgs(val){
				if(val){
					return val.split(',') || [val]
				}
			},
			formatBr(str){
			  if(str != null){
			    str = str.replace(/\n/g,'<br/>');
			  }
			  return str;
			},
			formatIsMore(str){
				if(!str){
					return false
				}
				let arr = str.split('\n')
				let count = arr.length - 1
				let len = str.length
				if(len > 200 || count > 4){
					return true
				}else{
					return false
				}
			},
			// 0-1普通，2-8白银，9-13黄金，14-16黑金
			formatLevel(val){
				if(val < 2){
					return 0
				}else if(val < 9){
					return 1
				}else if(val < 14){
					return 2
				}else{
					return 3
				}
			},
			previewImage(val,index){
				this.showFlag = false;
				uni.previewImage({
					current: index,     // 当前显示图片的索引值
					urls: this.formatImgs(val),    // 需要预览的图片列表，photoList要求必须是数组
					loop:true,          // 是否可循环预览
				})
			},
            getList(type){
                const requestId = ++this.listRequestId
                if (type == 1 && !this.isAgreeAddr) {
                    this.loading = false
                    this.showLoading = false
                    return
                }
                if (type != 1) {
                    delete this.queryParams.latitude
                    delete this.queryParams.longitude
                } else {
                    this.queryParams.latitude = this.latitude
                    this.queryParams.longitude = this.longitude
                }
                // 固定当前查询，旧初始/搜索/翻页请求不得覆盖新条件及加载状态。
                const request = {...this.queryParams}
                const current = () => requestId === this.listRequestId && Number(type) === Number(this.type)
                    && request.page === this.queryParams.page && (request.content || '') === (this.searchContent || '')
                this.loading = true
                const load = type == 0 || type == 1 ? getNearbyList : getMyTalkList
                return load(request).then(res => {
                    if (!current()) return
                    const {data, total} = res
                    this.list = request.page == 1 ? data : this.list.concat(data)
                    if (type == 0 || type == 1) {
                        for (const item of this.list) item.isMore = this.formatIsMore(item.content)
                    }
                    this.total = total
                    this.status = data.length > 0 ? 'loadmore' : 'nomore'
                }).catch(() => {
                    if (current()) this.status = 'nomore'
                }).finally(() => {
                    if (!current()) return
                    this.loading = false
                    setTimeout(() => { if (current()) this.showLoading = false }, 400)
                })
            },
			getFullMsg(item){
				let isMore = !item.isMore
				this.list.forEach((e,index) => {
					if(e.id == item.id){
						let obj = Object.assign({},e)
						obj.isMore = isMore
						this.$set(this.list,index,obj)
					}
				})
			},
			getCommentList(item){
				if(!item.isExpand){
					let id = item.talkId || item.id
					this.getDetail(id,true)
				}else{
					this.list.forEach((e,index) => {
						if(e.id == item.id){
							let obj = Object.assign({},e)
							obj.isExpand = false
							obj.commentList = []
							this.$set(this.list,index,obj)
						}
					})
				}
			},
			getDetail(id,isExpand=false){
				this.showLoading = true
				getNearbyTalkDetail({ id: id, latitude: this.latitude, longitude: this.longitude }).then((res) => {
					this.list.forEach((item,index) => {
						if(item.id == id){
							let obj = Object.assign(item,res.data.nearbyTalk)
							obj.isLike = res.data.isLike
							obj.isExpand = isExpand
							// obj.commentList = res.data.nearbyTalkComments
							obj.commentList = this.formatCommentList(res.data.nearbyTalkComments)
							this.$set(this.list,index,obj)
						}
					})
					this.showLoading = false
				}).catch(() => {
					this.showLoading = false
				})
			},
            formatCommentList(arr){
                return formatNearbyComments(arr)
            },
			formatSpace(lat1,lng1) {
				let lat2 = this.latitude
				let lng2 = this.longitude
				  var radLat1 = lat1 * Math.PI / 180.0;
				  var radLat2 = lat2 * Math.PI / 180.0;
				  var a = radLat1 - radLat2;
				  var b = lng1 * Math.PI / 180.0 - lng2 * Math.PI / 180.0;
				  var s = 2 * Math.asin(Math.sqrt(Math.pow(Math.sin(a / 2), 2) +
						 Math.cos(radLat1) * Math.cos(radLat2) * Math.pow(Math.sin(b / 2), 2)));
				  s = s * 6378.137;
				  s = Math.round(s * 10000) / 10;
				  if(s > 1000){
					  let str = Math.round(s/1000) + '千米'
					  return str
				  }else{
					  return s + '米'
				  }
			},
			// 1点赞 2分享 3取消点赞
			pickLike(item){//点赞or取消点赞
				let type = item.isLike == false ? 1 : 3;
				this.handleLikeShare(item.id,type);
			},
			pickCommentLike(item,cid){//点赞or取消点赞
				let type = item.isLike == false ? 1 : 3;
				shareNearbyComment({ commentId: item.id, type: type }).then((res) => {
					this.getDetail(cid,true)
				})
			},
			pickDelete(item,cid){

				let _this = this
				uni.showModal({
					title: '提示',
					content: '是否确认删除此条评论？',
					confirmText: '删除',
					showCancel:true,
					success: function (res) {
						if (res.confirm) {

							delComment({ id: item.id }).then((res) => {
								_this.getDetail(cid,true)
							})
						} else{

						}
					}
				});
			},
			pickShare(item){//分享
				let _this = this;
				let type = 2;
				let obj = Object.assign({},item)
				obj.content = item.content || item.commentContent
				let shareObj = encodeURIComponent(JSON.stringify(obj))
				let shareStr = new Buffer(shareObj).toString('base64')
				uni.share({
					provider: "weixin",
					scene: "WXSceneSession",
					type: 0,
					href: localResource('#/pages/share/index?c=')+shareStr,    // 分享跳转的链接
					title: "密询分享",    // 分享标题
					summary: item.content || item.commentContent,    // 分享内容文字
					imageUrl: item.userinfo.icon,    //分享封面图片
					success: function(res) {
						// 此处是调起微信分享成功的回调
						_this.handleLikeShare(item.id,type);
					},
					fail: function(err) {
						// 此处是调起微信分享失败的回调
					}
				})
			},
			handleLikeShare(id,type){
				shareNearbyTalk({ talkId: id, type: type, latitude: this.latitude, longitude: this.longitude }).then((res) => {

					this.getDetail(id)
				})
			},
			handleDelete(item){
                if (!this.isAgreeAddr) {
                    uni.showToast({title: '删除说说需要定位以核实原有距离限制', icon: 'none'})
                    return
                }
				this.deleteId = item.id
				this.showTips = true
			},
			confirmDelete(){
				delNearbyTalk({ id: this.deleteId, latitude: this.latitude, longitude: this.longitude }).then((res) => {

					uni.showToast({
						title: res.msg,
						icon: 'none'
					})
					this.cancelDelete()
				})
			},
			cancelDelete(){
				this.deleteId = null
				this.showTips = false
			},
			pickComment(item,cid=0){
                this.loadPublishingPolicy()
				this.talkId = item.talkId || item.id
				this.commentId = cid
				this.showComment = !this.showComment
				if(item.talkId && this.showComment){
					this.msg = '回复 @ ' + item.userinfo.nickname
				}else{
					this.msg = '评论 @ ' + item.userinfo.nickname + '：友善评论，文明发言'
				}
				this.getCommentList(item)
				// uni.hideTabBar()
			},
			commentChange(val){
				if(val){
					this.showSend = true
				}else{
					this.showSend = false
				}
			},
			releaseComment(){
				let _this = this
				if(!this.commentMsg){
					uni.showToast({
						title: '发送内容不能为空',
						icon: 'none'
					})
					return false
				}
				if(!this.clickFlag){
					uni.showToast({
						title: '请不要频繁点击',
						icon: 'none'
					})
					return false
				}
				this.clickFlag = false
				commentNearbyTalk({
					talkId: this.talkId, 
					commentId: this.commentId, 
					commentContent: this.commentMsg,
					latitude: this.latitude, 
					longitude: this.longitude
				}).then((res) => {
					_this.getDetail(_this.talkId)
					_this.clearMsg()
					setTimeout(() => {
						_this.clickFlag = true
					},2000)
				}).catch(() => {
					setTimeout(() => {
						_this.clickFlag = true
					},2000)
				})

			},
			clearMsg(){
				this.showComment = false
				this.showSend = false
				this.commentMsg = ''
				this.talkId = 0
				this.commentId = 0
				uni.showTabBar()
			}
		}
	}
</script>

<style lang="scss" scoped>
	.adControlsBox{
		padding: 32rpx;position: absolute;right: 0;top: 50rpx;border-radius: 20rpx;
		width: 500rpx;background: #fff;z-index: 111;
		box-shadow: 10rpx 10rpx 20rpx 0rpx rgba(98,51,165,0.25);
		.grayTxt{
			color: #999;font-size: 24rpx;margin-top: 12rpx;
		}
		.blackTxt{
			color: #333;font-size: 28rpx;
		}
		.btns{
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
	.ruleTips{
			padding: 20rpx 32rpx;font-size: 26rpx;box-sizing: border-box;
		}
	.emptyBox{
		width: 100%;height: 70%;min-height: 60vh;
		display: flex;align-items: center;justify-content: center;
		&.full{
			height: 100%;min-height: 100vh;
		}
	}
	.publishingNotice{width: 100%;font-size: 24rpx;color: #777;margin-bottom: 12rpx;}
	.commentBox{
		display: flex;flex-wrap: wrap;width: 100%;background: #fff;align-items: center;
		position: fixed;bottom: 0;left: 0;z-index: 10;
		padding: 16rpx 16rpx 46rpx 16rpx;box-sizing: border-box;
		.btnBox{
			width: 100rpx;height: 48rpx;text-align: center;font-size: 28rpx;line-height: 48rpx;
			background: #6333A5;color: #fff;flex-shrink: 0;
			border-radius: 24rpx;margin-right: 16rpx;
		}
	}
	.conList{
		width: 94%;margin: 0 auto;position: relative;z-index: 9;
		height: calc(100vh - 262rpx);overflow-y: scroll;
		.conItem{
			width: 100%;margin-top: 20rpx;padding: 36rpx;margin-bottom: 10rpx;
			background: rgba(255,255,255,0.1);
			box-shadow: 10rpx 10rpx 20rpx 0rpx rgba(98,51,165,0.25);
			border-radius: 32rpx;
			border: 2rpx solid #FFFFFF;
			.headBox{
				width: 100%;padding-bottom: 16px;position: relative;
				border-bottom: 2rpx solid rgba(34,34,34,0.05);
				display: flex;align-items: center;justify-content: flex-start;
				.optionBox,.adoptionBox,.downloadBox{
					position: absolute;top: 0;right: 0;
				}
				.adoptionBox{
					width: 80rpx;height: 36rpx;line-height: 36rpx;text-align: center;
					font-size: 20rpx;color: #666;background: #eee;border-radius: 8rpx;
				}
				.downloadBox{
					top: 50rpx;
					width: 100rpx;height: 40rpx;line-height: 40rpx;text-align: center;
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
						width: 100%;height: 40rpx;line-height: 40rpx;text-align: center;
						z-index: 1;color: #fff;position: relative;
					}
				}
				.avatar{
					width: 96rpx;height: 96rpx;
					border-radius: 100%;overflow: hidden;
					image{
						width: 100%;height: 100%;
					}
				}
				.userInfo{
					margin-left: 24rpx;flex: 1;
					.name{
						color: #6333A5;height: 40rpx;
						font-size: 30rpx;
						line-height: 33rpx;
						.grade{
							width: 34rpx;height: 30rpx;display: inline-block;margin-left: 12rpx;
							&.iconGrade1{
								background: url('@/static/image/card/icon_grade1.png') no-repeat bottom;
								background-size: 100%;
							}
							&.iconGrade2{
								background: url('@/static/image/card/icon_grade2.png') no-repeat bottom;
								background-size: 100%;
							}
							&.iconGrade3{
								background: url('@/static/image/card/icon_grade3.png') no-repeat bottom;
								background-size: 100%;
							}
						}
						.sex{
							font-size: 24rpx;line-height: 24rpx;display: inline-flex;
							align-items: center;justify-content: center;
							width: 52rpx;height: 32rpx;margin-left: 16rpx;
							i{
								width: 22rpx;height: 22rpx;display: inline-block;
								// margin-right: 6rpx;
							}
							&.men{
								color: #218DFF;
								background: url('@/static/image/card/age_men_bg.png') no-repeat center;
								background-size: 100%;
								i{
									background: url('@/static/image/card/icon_men.png') no-repeat center;
									background-size: 100%;
								}
							}
							&.women{
								color: #FF4C83;
								background: url('@/static/image/card/age_women_bg.png') no-repeat center;
								background-size: 100%;
								i{
									background: url('@/static/image/card/icon_women.png') no-repeat center;
									background-size: 100%;
								}
							}
						}
					}
					.time{
						color: rgba(34,34,34,0.5);font-weight: 400;
						font-size: 24rpx;height: 28rpx;
						line-height: 23rpx;margin-top: 10rpx;
					}
				}
			}
			.msgBox{
				width: 100%;position: relative;
				&.adConBox{
					.imgBox{
						width: 100%;
						text-align: center;
					}
				}
				.title{
					margin: 16rpx 0 14rpx;
					font-size: 24rpx;font-weight: 600;
					line-height: 28rpx;color: #000;
				}
				.msgContent{
					margin: 24rpx 0;
					font-size: 28rpx;font-weight: 400;
					color: #222;line-height: 38rpx;
					&.more{
						max-height: 114rpx;overflow: hidden;
					}
				}
				.imgList{
					width: 100%;
					display: flex;align-items: center;justify-content: flex-start;
					flex-wrap: wrap;
					image{
						width: 32%;
						height: 200rpx;
						border-radius: 16rpx;
						margin-right: 2%;
						margin-bottom: 10rpx;
						&:nth-child(3n){
							margin-right: 0;
						}
					}
				}
				.commentList{
					// border-top: 2rpx solid rgba(34,34,34,0.05);
					margin-top: 36rpx;
					.headBox{
						border-bottom: none;padding-top: 16rpx;
						align-items: flex-start;padding-bottom: 0;
						&:last-child{
							padding-bottom: 36rpx;
						}
						.avatar{
							width: 80rpx;height: 80rpx;
							margin-top: 16rpx;
						}
						.userInfo{
							margin-left: 24rpx;flex: 1;
							.name{
								font-weight: 400;color: #000;
							}
							.comments{
								color: rgba(34,34,34,0.8);font-weight: 400;
								font-size: 26rpx;
								line-height: 30rpx;margin-top: 10rpx;
							}
							.more{
								display: flex;align-items: center;justify-content: space-between;
								.time{
									width: 50%;
								}
								.iconList{
									width: 50%;
								}
							}
							.replys{
								background: rgba(0,0,0,0.03);margin-top: 16rpx;
								padding: 10rpx 16rpx;box-sizing: border-box;
								.lines{
									display: flex;justify-content: flex-start;
									font-size: 26rpx;line-height: 30rpx;
									.replyName{
										color: #50A9FF;
									}
									.replyMsg{color: rgba(34,34,34,0.8);}
								}
								.moreReply{
									color: #50A9FF;margin-top: 4rpx;
								}
							}
						}
					}
					.headBox + .headBox{
						.userInfo{
							border-top: 2rpx solid rgba(34,34,34,0.05);
							padding-top: 20rpx;
						}
					}
					
				}
				.expandBox{
					position: absolute;left: 50%;bottom: 20rpx;
					width: 100rpx;height: 100rpx;
					transform: translate(-50%,0);
					image{width: 100%;height: 100%;}
					&.expand{
						bottom: -40rpx;
					}
				}
				.addr{
					color: rgba(34,34,34,0.5);font-weight: 400;font-size: 24rpx;
				}
				.iconList{
					display: flex;align-items: center;justify-content: space-between;
					font-size: 28rpx;height: 40rpx;margin-top: 16rpx;color: #222222;
					.iconItem{
						display: flex;align-items: center;justify-content: flex-start;
						color: rgba(34,34,34,0.5);font-weight: 400;
						font-size: 24rpx;
						.iconImg{
							width: 42rpx;height: 42rpx;margin-right: 10rpx;
							&.small{
								width: 32rpx;height: 32rpx;line-height: 36rpx;
							}
							image{
								width: 100%;height: 100%;
							}
						}
					}
				}
			}
		}
	}
	.dark{
		.commentBox{
			background: #181818;
			.btnBox{
				background: #9224DE;color: #fff;
			}
		}
		.conList{
			.conItem{
				background: rgba(51,51,51,0.9);border: 2rpx solid #898587;
				.headBox{
					border-bottom: 2rpx solid #4C4948;
					.name{
						color: #fff;
					}
					.time{
						color: #999;
					}
					.adoptionBox{
						color: #d2d2d2;background: rgba(255,255,255,0.3);
					}
				}
				.msgBox{
					.msgContent{
						color: #fff;
					}
					.iconItem{
						color: #fff!important;
						.iconImg{
							image.darks{
								filter: brightness(600%);
							}
						}
					}
					.commentList{
						.name{
							color: #d2d2d2!important;
						}
						.comments{
							color: #d2d2d2!important;
						}
					}
				}
				
			}
		}
	}
</style>
