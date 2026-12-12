<template>
	<view>
		<view class="light bgBox">
			<image class="bgtop" src="/static/image/nearby/icon_01bj.png"></image>
			<image class="bgbottom" src="/static/image/nearby/icon_02bj.png"></image>
		</view>
	<view class="conList">
        <view class="detailStatus" v-if="!currentItem.userinfo && (detailState === 'idle' || detailState === 'loading')">
            <view>正在加载说说...</view>
        </view>
        <view class="detailStatus" v-else-if="detailState === 'denied' || detailState === 'error' || detailState === 'empty'">
            <view>{{ detailMessage }}</view>
            <view class="statusActions">
                <u-button type="primary" size="medium" @click="backToNearby">返回说说</u-button>
                <u-button v-if="detailState !== 'denied'" size="medium" :loading="showLoading" @click="retryDetail">重试</u-button>
            </view>
        </view>
		<view class="conItem" v-if='currentItem.userinfo' @click="clearMsg">
			<view class="headBox">
				<view class="avatar">
					<image :src="currentItem.userinfo.icon || $resource('prod/common/avatar.png')"></image>
				</view>
				<view class="userInfo">
					<view class="name">
						{{ currentItem.userinfo.nickname }}
						<i class="grade" v-if="formatLevel(currentItem.userinfo.memberLevel) > 0" :class="'iconGrade'+formatLevel(currentItem.userinfo.memberLevel)"></i>
						<view class="sex" :class="currentItem.userinfo.sex == 1 ? 'men' : 'women'"><i></i></view>
					</view>
					<view class="time">发布于：{{ currentItem.updateTime }}</view>
					<view class="time" v-if="hasDistance(currentItem)">在{{ formatSpace(currentItem.latitude,currentItem.longitude) }}米位置</view>
				</view>
			</view>
			<view class="msgBox">
				<view class="msgContent">{{ currentItem.content }}</view>
				<view class="imgList" v-if="currentItem.img">
					<template v-for="(i,j) in formatImgs(currentItem.img)" :key="j">
<image mode="aspectFill" :src="i" @click="previewImage(currentItem.img,j)"></image>
					</template>
				</view>
				<view class="iconList" v-if="currentItem.address">
					<view class="iconItem addr">
						<view class="iconImg">
							<image src="/static/image/nearby/icon_positioning.png"></image>
						</view>
						{{ currentItem.address }}
					</view>
				</view>
				<view class="iconList">
					<view class="iconItem">
						<view class="iconImg small">
							<image src="/static/image/nearby/icon_read.png"></image>
						</view>
						{{ currentItem.pv || '' }}
					</view>
					<view class="iconItem" @click.stop="pickShare(currentItem)">
						<view class="iconImg">
							<image src="/static/image/white/icon_forward_n.png"></image>
						</view>
						{{ currentItem.shareNum || '' }}
					</view>
					<view class="iconItem" @click.stop="pickComment(currentItem)">
						<view class="iconImg">
							<image src="/static/image/white/icon_comments_n.png"></image>
						</view>
						{{ currentItem.commentNum || '' }}
					</view>
					<view class="iconItem" @click.stop="pickLike(currentItem)">
						<view class="iconImg">
							<image v-if="currentItem.isLike == false" src="/static/image/white/icon_Like_n.png"></image>
							<image v-else src="/static/image/white/icon_01Like_s.png"></image>
						</view>
						{{ currentItem.likeNum || '' }}
					</view>
				</view>
				<view class="commentList" v-if="currentItem.commentNum > 0 && currentItem.isExpand">
					<!-- <view class="commentTitle">用户评论</view> -->
					<u-divider bg-color="transparent" half-width="50%" margin-bottom="20">用户评论</u-divider>
					<template v-for="(e,i) in currentItem.commentList" :key="e.id || i"><view class="headBox" v-if="e.commentId == 0">
						<view class="avatar">
							<image :src="e.userinfo.icon || $resource('prod/common/avatar.png')"></image>
						</view>
						<view class="userInfo">
							<view class="name">
							{{ e.userinfo.nickname }}
							<view class="sex" :class="currentItem.userinfo.sex == 1 ? 'men' : 'women'"><i></i></view>
							</view>
							<view class="comments">{{e.commentContent}}</view>
							<view class="more">
								<view class="time">{{e.createTime}}</view>
								<view class="iconList">
									<view class="iconItem" @click.stop="pickShare(e)">
										<view class="iconImg small">
											<image src="/static/image/nearby/icon_02forward.png"></image>
										</view>
										{{ e.shareNum || '' }}
									</view>
									<view class="iconItem" @click.stop="pickComment(e,e.id)">
										<view class="iconImg small">
											<image src="/static/image/nearby/icon_02message.png"></image>
										</view>
										{{ e.commentNum || '' }}
									</view>
									<view class="iconItem" @click.stop="pickCommentLike(e,currentItem.id)">
										<view class="iconImg small">
											<image v-if="e.isLike == false" src="/static/image/nearby/icon_02Like_n.png"></image>
											<image v-else src="/static/image/nearby/icon_02Like_s.png"></image>
										</view>
										{{ e.likeNum || '' }}
									</view>
                                    <view class="iconItem" v-if="uid && uid==e.uid" @click.stop="pickDelete(e,currentItem.id)">
                                        <view class="iconImg small"><u-icon name="trash" size="32" color="#888"></u-icon></view>
                                    </view>
								</view>
							</view>
							<template v-if="e.replyList && e.replyList.length > 0">
								<replyItem :talkid="currentItem.id" :replyList="e.replyList" :uid="uid"
									@pickShare="pickShare"
									@pickComment="(e,id)=>pickComment(e,id)"
									@pickCommentLike="(e,id)=>pickCommentLike(e,id)"
									@pickDelete="(e,id)=>pickDelete(e,id)"
								 />
								
							</template>
							
						</view>
					</view></template>
				</view>
				<view class="expandBox" :class="{'expand':currentItem.isExpand}" v-if="currentItem.commentNum > 0" @click.stop="getCommentList(currentItem)">
					<image v-if="!currentItem.isExpand" src="/static/image/nearby/icon_unfold.png"></image>
					<image v-else src="/static/image/nearby/icon_collapse.png"></image>
				</view>
			</view>
		</view>
		<view class="commentBox" v-if="showComment">
            <view class="publishingNotice">{{ publishingNotice }}</view>
			<u-input type="text" v-model="commentMsg" 
				focus
				:placeholder="msg" 
				:customStyle="inputStyle" 
				:clearable="false" 
				:border="false"
				 @input="commentChange"  
			 />
			<view v-if="showSend" class="btnBox" @click.stop="releaseComment">发送</view>
		</view>
		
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
import { runtime, localResource } from '@/utils/runtime.js'

	import replyItem from '@/components/nearby/replyitem.vue'
	import { delComment, getPublishingPolicy, shareNearbyTalk, getNearbyTalkDetail, commentNearbyTalk, shareNearbyComment } from '@/api/nearby.js'
	export default {
		components:{replyItem},
		data(){
			return {
				inputStyle: {
					background: 'rgba(0,0,0,0.02)',
					flex: 1,
					width: '100%',
					borderRadius: '30rpx',
					margin: '0 16rpx',
					padding: '0 20rpx'
				},
				list: [],
				loading: false,
				currentId: 0,
                uid: 0,
                deletingComment: false,
				msg: '友善评论，文明发言',
				commentMsg: '',
				commentId: '',//引用id
				talkId: '',//说说id
				showComment: false,
                publishingNotice: '内容审核状态读取中',
				showSend: false,
				address: '',
				latitude: null,
				longitude: null,
				isAgreeAddr: 0,//是否同意授权获取地址
				showTips: false,
				deleteId: null,
				clickFlag: true,
				currentItem: {},
                detailState: 'idle',
                detailMessage: '',
                detailRequestId: 0,
				showLoading: false,
			}
		},
		onLoad(params) {
			this.currentId = params.id
            this.uid = uni.getStorageSync('uid') || 0
			this.isAgreeAddr = uni.getStorageSync('isAgreeAddr') || 0
            this.latitude = this.isAgreeAddr ? uni.getStorageSync('latitude') : null
            this.longitude = this.isAgreeAddr ? uni.getStorageSync('longitude') : null

			this.getDetail(params.id)
		},
        beforeUnmount() { this.detailRequestId++ },
		methods: {
            backToNearby() {
                uni.switchTab({url: '/pages/tabber/nearby/nearby'})
            },
            retryDetail() {
                if (!this.showLoading) return this.getDetail(this.currentId)
            },
            loadPublishingPolicy() {
                return getPublishingPolicy().then(res => {
                    const notice = res && res.data && res.data.notice
                    this.publishingNotice = typeof notice === 'string' && notice.trim() ? notice : '发布策略暂不可用，请稍后重试'
                }).catch(() => { this.publishingNotice = '发布策略暂不可用，请稍后重试' })
            },
            hasDistance(item) {
                return canShowDistance(this.isAgreeAddr, this.latitude, this.longitude, item.latitude, item.longitude)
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
			formatImgs(val){
				if(val){
					return val.split(',') || [val]
				}
			},
			previewImage(val,index){
				uni.previewImage({
					current: index,     // 当前显示图片的索引值
					urls: this.formatImgs(val),    // 需要预览的图片列表，photoList要求必须是数组
					loop:true,          // 是否可循环预览
				})
			},
            getCommentList(item){
                if (this.showLoading) return
                if (!item.isExpand) return this.getDetail(item.id, true)
                this.currentItem = {...this.currentItem, isExpand: false, commentList: []}
            },
            getDetail(id, isExpand = false){
                const requestId = ++this.detailRequestId
                this.currentId = id
                if (String(this.currentItem.id) !== String(id)) this.currentItem = {}
                this.detailState = 'loading'
                this.detailMessage = ''
                this.showLoading = true
                return getNearbyTalkDetail({id, latitude: this.latitude, longitude: this.longitude}).then(res => {
                    if (requestId !== this.detailRequestId) return
                    const data = res && res.data
                    if (!data || !data.nearbyTalk || data.nearbyTalk.id == null || !data.userinfo) {
                        this.currentItem = {}
                        this.showComment = false
                        this.detailState = 'empty'
                        this.detailMessage = '暂无可显示的说说'
                        return
                    }
                    this.currentItem = {...data.nearbyTalk, isLike: data.isLike, isExpand,
                        commentList: this.formatCommentList(data.nearbyTalkComments), userinfo: data.userinfo}
                    this.detailState = 'ready'
                }).catch(error => {
                    if (requestId !== this.detailRequestId) return
                    const message = String(error && (error.msg || error.message || error.errMsg) || '')
                    const denied = Number(error && error.code) === 403 || (error && error.code != null && /无权|无权限|说说不存在|不可见|禁止访问/.test(message))
                    this.currentItem = {}
                    this.showComment = false
                    this.detailState = denied ? 'denied' : 'error'
                    this.detailMessage = denied ? '说说不存在或无权访问' : '加载失败，请稍后重试'
                }).finally(() => {
                    if (requestId === this.detailRequestId) this.showLoading = false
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
				  return s  // 单位米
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
            pickDelete(item, cid = this.currentItem.id){
                if (!this.uid || String(item.uid) !== String(this.uid)) {
                    uni.showToast({title: '只能删除自己的评论', icon: 'none'})
                    return
                }
                if (this.deletingComment) return
                const talkId = this.currentItem.id
                this.deletingComment = true
                uni.showModal({
                    title: '提示', content: '是否确认删除此条评论？',
                    confirmText: '删除', showCancel: true,
                    success: res => {
                        if (!res.confirm) { this.deletingComment = false; return }
                        return delComment({id: item.id})
                            .then(() => this.getDetail(talkId, true))
                            .catch(() => {})
                            .finally(() => { this.deletingComment = false })
                    },
                    fail: () => { this.deletingComment = false }
                })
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
				this.deleteId = item.id
				this.showTips = true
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
			}
		}
	}
</script>

<style lang="scss" scoped>
.detailStatus{position: relative;z-index: 9;min-height: 60vh;display: flex;flex-direction: column;align-items: center;justify-content: center;text-align: center;padding: 32rpx;color: #666;}
.statusActions{display: flex;margin-top: 32rpx;}
.statusActions > *{margin: 0 12rpx;}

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
		// height: calc(100vh - 264rpx);overflow-y: scroll;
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
				.optionBox{
					position: absolute;top: 0;right: 0;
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
				.title{
					margin: 16rpx 0 14rpx;
					font-size: 24rpx;font-weight: 600;
					line-height: 28rpx;color: #000;
				}
				.msgContent{
					margin: 24rpx 0;
					font-size: 28rpx;font-weight: 400;
					color: #222;line-height: 38rpx;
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
						align-items: flex-start;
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
							border-top: 2rpx solid rgba(34,34,34,0.05);padding-top: 20rpx;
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
						.iconImg{
							width: 42rpx;height: 42rpx;margin-right: 10rpx;
							&.small{
								width: 32rpx;height: 32rpx;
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
</style>
