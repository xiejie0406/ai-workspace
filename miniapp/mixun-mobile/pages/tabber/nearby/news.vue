<template>
	<view class="newsBox">
		<view class="listItem" v-for="(item,index) in list" :key="index" @click="getDetail(item)">
			<view class="avatar">
				<image :src="item.userinfo.icon" mode="aspectFill"></image>
			</view>
			<view class="con">
				<view class="name">{{item.userinfo.nickname}}</view>
				<view class="msg" v-if="item.msgType == 1"><u-icon name="thumb-up"></u-icon></view>
				<view class="msg" v-else-if="item.msgType == 2">{{item.commentContent}}</view>
				<view class="time">{{item.updateTime}}</view>
			</view>
			<view class="imgs" v-if="item.img">
				<image :src="formatShowImg(item.img)" mode="aspectFill"></image>
			</view>
			<view class="imgs u-line-3" v-else>
				{{ item.talkContent }}
			</view>
		</view>
		<u-loadmore :status="status" :icon-type="iconType" :load-text="loadText" :margin-top="30" :margin-bottom="30" />
	</view>
</template>

<script>
	import { newsList } from '@/api/nearby.js'
	export default {
		data(){
			return {
				list: [],
				loading: false,
				status: 'loadmore',
				iconType: 'flower',
				loadText: {
					loadmore: '上拉或点击加载更多',
					loading: '努力加载中',
					nomore: '实在没有了'
				},
				queryParams: {
					page: 1,
					size: 20
				}
			}
		},
		onLoad(params) {
			if(params.ids && params.ids.indexOf(',') > -1){
				this.queryParams.idList = params.ids.split(',')
			}else if(params.ids && params.ids.indexOf(',') == -1){
				this.queryParams.idList = [Number(params.ids)]
			}

			this.getList()
		},
		onReachBottom() {
			if(this.status == 'nomore') return ;
			this.status = 'loading';
			this.queryParams.page ++;
			this.getList()
		},
		methods: {
			formatShowImg(str){
				if(str && str.indexOf(',') > -1){
					let arr = str.split(',')
					return arr[0]
				}else if(str && str.indexOf(',') == -1){
					return str
				}else{
					return false
				}
			},
			getList(){
				newsList(this.queryParams).then((res) => {

					this.list = res.data
				}).catch((err) => {

				})
			},
			getDetail(row){
				uni.navigateTo({
					url: '/pages/tabber/nearby/detail?id='+row.talkId
				})
			}
		}
	}
</script>

<style lang="scss" scoped>
	.newsBox{
		width: 100%;padding: 0 32rpx;box-sizing: border-box;
		.listItem{
			width: 100%;display: flex;align-items: flex-start;justify-content: space-between;
			padding: 20rpx 0;box-sizing: border-box;border-bottom: 1px solid #efefef;
			.avatar{
				flex-shrink: 0;width: 86rpx;height: 86rpx;margin-right: 20rpx;
				image{
					width: 100%;height: 100%;border-radius: 10rpx;
				}
			}
			.con{
				flex: 1;
				.name{
					font-weight: 600;color: #6333A5;margin-bottom: 4rpx;
				}
				.msg{
					font-size: 26rpx;line-height: 34rpx;
				}
				.time{
					color: rgba(34,34,34,0.5);font-weight: 400;
					font-size: 24rpx;height: 28rpx;
					line-height: 23rpx;margin-top: 10rpx;
				}
			}
			.imgs{
				flex-shrink: 0;width: 100rpx;height: 100rpx;margin-left: 40rpx;
				font-size: 24rpx;color: #666;line-height: 33rpx;
				image{
					width: 100%;height: 100%;
				}
			}
		}
	}
</style>
