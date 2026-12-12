<template>
	<view>
	<template v-for="(j,k) in replyList" :key="k">
		<view class="replys">
			<view class="lines">
				<view class="replyName">{{ j.userinfo.nickname }}</view>
				<view class="replyMsg">回复@{{ j.replyName }}：{{ j.commentContent }}</view>
			</view>
			<!-- <view class="moreReply">共{{e.replyList.length}}条回复<u-icon name="arrow-right" color="#50A9FF" size="26"></u-icon></view> -->
			<view class="more">
				<view class="time">{{j.createTime}}</view>
				<view class="iconList">
					<view class="iconItem" @click.stop="pickShare(j)">
						<view class="iconImg small">
							<image :class="{'darks':isDark == 1}" src="/static/image/nearby/icon_02forward.png"></image>
						</view>
						{{ j.shareNum || '' }}
					</view>
					<view class="iconItem" @click.stop="pickComment(j,j.id)">
						<view class="iconImg small">
							<image :class="{'darks':isDark == 1}" src="/static/image/nearby/icon_02message.png"></image>
						</view>
						{{ j.commentNum || '' }}
					</view>
					<view class="iconItem" @click.stop="pickCommentLike(j,talkid)">
						<view class="iconImg small">
							<image :class="{'darks':isDark == 1}" v-if="j.isLike == false" src="/static/image/nearby/icon_02Like_n.png"></image>
							<image v-else src="/static/image/nearby/icon_02Like_s.png"></image>
						</view>
						{{ j.likeNum || '' }}
					</view>
					<view class="iconItem" v-if="uid && uid==j.uid" @click.stop="pickDelete(j,talkid)">
						<view class="iconImg small">
							<u-icon name="trash" size="32" color="#888"></u-icon>
						</view>
					</view>
				</view>
			</view>
		</view>
		<replyitem v-if="j.replyList && j.replyList.length > 0" 
			:replyList="j.replyList" 
			:uid="uid" 
			:talkid="talkid"
			 @pickShare="pickShare"
			 @pickComment="(e,id)=>pickComment(e,id)"
			 @pickCommentLike="(e,id)=>pickCommentLike(e,id)"
			 @pickDelete="(e,id)=>pickDelete(e,id)"
		 />
		</template>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	export default {
		name:"replyitem",
		props: ['replyList','uid','talkid'],
		data() {
			return {
			};
		},
		created() {
		},
		computed:{
			...mapGetters(['isDark'])
		},
		methods: {
			pickShare(j){
				this.$emit('pickShare',j)
			},
			pickComment(j,id){
				this.$emit('pickComment',j,id)
			},
			pickCommentLike(j,cid){
				this.$emit('pickCommentLike',j,cid)
			},
			pickDelete(j,cid){
				this.$emit('pickDelete',j,cid)
			}
		}
	}
</script>

<style lang="scss" scoped>
	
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
		.more{
			display: flex;align-items: center;justify-content: space-between;
			.time{
				width: 50%;
				color: rgba(34,34,34,0.5);font-weight: 400;
				font-size: 24rpx;height: 28rpx;
				line-height: 23rpx;margin-top: 10rpx;
			}
			.iconList{
				width: 50%;
			}
		}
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
	.dark{
		.replys{
			background: rgba(255,255,255,0.05);
			.lines{
				.replyMsg{color: #999;}
			}
			.more{
				.time{
					color: #666;
				}
			}
		}
		.iconList{
			color: #999;
			.iconItem{
				color: #999;
				.iconImg{
					image.darks{
						filter: brightness(600%);
					}
				}
			}
		}
	}
</style>
