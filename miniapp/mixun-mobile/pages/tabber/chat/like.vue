<template>
	<!-- 点赞 -->
	<view class="likeList" :class="{'dark':isDark == 1}">
		<scroll-view style="height: 100%;" :scroll-y="true" @scrolltolower="scrollBottom">
			<view class="likeItem" v-for="(item,index) in list" :key="index">
				<view class="avatar">
					<image :src="item.userinfo.icon"></image>
				</view>
				<view class="contents">
					<view class="head">
						<view class="name">{{ item.userinfo.nickname }}</view>
						<view class="num">
							<view>{{ item.likeNum }}</view>
							<image src="/static/image/chat/icon_heart1.png"></image>
						</view>
					</view>
					<view class="msg emojifont" v-if="item.msgType == 1">
						{{ formatMsg(item.msgContent) }}
					</view>
					<view class="msg" v-if="item.msgType == 2">
						<image class="msgImg" mode="widthFix" :src="item.msgContent"></image>
					</view>
					<view class="time">{{ item.createTime }}</view>
				</view>
			</view>
			<u-loadmore :status="status" :icon-type="iconType" :load-text="loadText" :margin-top="30" :margin-bottom="30" />
		</scroll-view>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { getAroundBroadcast } from '@/api/chat.js'
	import { aesEncrypt,aesDecrypt } from '@/utils/chatencrypt.js';
	export default {
		data() {
			return {
				groupId: 0,
				list: [],
				status: 'loadmore',
				iconType: 'flower',
				loadText: {
					loadmore: '上拉或点击加载更多',
					loading: '努力加载中',
					nomore: '实在没有了'
				},
				queryParams: {
					page: 1,
					size: 10
				}
			};
		},
		onLoad(e) {
			this.groupId = e.id
		},
		onShow() {
			this.getList()
		},
		computed:{
			...mapGetters(['latitude','longitude','isDark'])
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
			}
		},
		methods:{
			formatMsg(str){
				if(!str){
					return ''
				}
				return aesDecrypt(str)
			},
			scrollBottom(){
				if(this.status == 'nomore') return ;
				this.status = 'loading';
				this.queryParams.page ++;
				this.getList()

			},
			getList(){
				this.queryParams.groupId = this.groupId
				getAroundBroadcast(this.queryParams).then((res) => {
					if(this.queryParams.page === 1){
						this.list = res.data
					}else{
						this.list = this.list.concat(res.data)
					}
					if(res.data.length < this.queryParams.size) this.status = 'nomore';
					else this.status = 'loading';
				}).catch((err) => {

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
	.likeList{
		width: 100%;padding: 0 32rpx;box-sizing: border-box;min-height: 100vh;
		.likeItem{
			display: flex;align-items: flex-start;justify-content: flex-start;
			.avatar{
				width: 100rpx;height: 100rpx;border-radius: 20rpx;margin-right: 28rpx;
				image{
					width: 100%;height: 100%;margin-top: 20rpx;
				}
			}
			.contents{
				flex: 1;
				border-bottom: 1px solid rgba(112, 112, 112, 0.2);padding: 20rpx 0;
				.head{
					display: flex;align-items: center;justify-content: space-between;
					font-size: 24rpx;
					.name{
						font-weight: 600;color: #999;
					}
					.num{
						color: #6A6A6C;font-size: 20rpx;
						display: flex;align-items: center;justify-content: flex-end;
						image{
							width: 28rpx;height: 26rpx;margin-left: 6rpx;
						}
					}
				}
				.msg{
					color: #616161;
					.msgImg{
						max-width: 60rpx;
					}
				}
				.time{
					font-size: 22rpx;color: #6A6A6C;margin-top: 8rpx;
				}
			}
		}
		&.dark{
			background: #111;
			.likeItem{
				.contents{
					border-bottom: 1px solid #181818;
					.name{
						color: #d2d2d2;
					}
					.time{
						color: #666;
					}
					.msg,.num{
						color: #999;
					}
				}
				
			}
		}
	}
</style>
