<template>
	<view :class="{'dark':isDark == 1}">
		<u-navbar title="消息" 
			:background="isDark == 1 ? backgroundDark:backgroundLight"
			:title-color="isDark == 1 ? '#d2d2d2' : '#181818'"
			:back-icon-color="isDark == 1 ? '#d2d2d2' : '#181818'"
			:border-bottom="false"
		></u-navbar>
		<view class="newsBox">
			<scroll-view style="height: 100%;" :scroll-y="true" @scrolltolower="scrollBottom">
			<view class="box" v-for="(item,index) in list" :key="index">
				<view class="pl20 pr32">
					<view class="content">
						<view class="rowic pt28 mb28 title">
							<!-- <u-badge v-if="item.isRead == 0" :is-dot="true" type="error" :absolute="true" :offset="[16,-16]"></u-badge> -->
							<image src="../../../static/image/My/laba.png" mode="" class="w46 h46 mr18"></image>
							<text v-if="item.notifyType == 1">系统消息</text>
							<text v-else-if="item.notifyType == 2">被举报</text>
							<text v-else-if="item.notifyType == 3">账号冻结</text>
							<text v-else-if="item.notifyType == 4">账号恢复</text>
						</view>
						<view class="pb28 ">
							<!-- <text class="mb10">举报受理结果</text> -->
							<view class="fs26 c999">
								<view v-html="item.content"></view>
								<!-- <text>您举报的对象（联系方式{{item.phone}}）已审核,{{item.systemmessage}}</text> -->
							</view>
						</view>
					</view>
				</view>
				<view class="pt28 pb30 pl20 fs28 c999">
					{{item.createTime}}
				</view>
			</view>
			<u-loadmore :status="status" :icon-type="iconType" :load-text="loadText" :margin-top="30" :margin-bottom="30" />
			</scroll-view>
		</view>
		
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { NewsList, readNews } from '@/api/publishdata.js'
	// import {
	// 	NewsList
	// } from '@/api/PublishPersonalInformation.js'
	export default {
		data() {
			return {
				backgroundDark:{
					backgroundColor: '#181818'
				},
				backgroundLight:{
					backgroundColor: '#ffffff'
				},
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
			}
		},
		computed:{
			...mapGetters(['isDark'])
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
		onShow() {
			this.getList()
		},
		methods: {
			scrollBottom(){
				if(this.status == 'nomore') return ;
				this.status = 'loading';
				this.queryParams.page ++;
				this.getList()

			},
			getList(){
				NewsList(this.queryParams).then(res => {
					// this.list = res.data.msgNotifyList
					if(res.data.msgNotifyList){
						if(this.queryParams.page === 1){
							this.list = res.data.msgNotifyList || []
						}else{
							this.list = this.list.concat(res.data.msgNotifyList)
						}
						if(res.data.msgNotifyList.length < this.queryParams.size) this.status = 'nomore';
						else this.status = 'loading';
					}else{
						this.status = 'nomore';
					}
					
				}).catch(() => {})
			},
			read(){
				readNews().then((res) => {

				}).catch(() => {})
			}
		},
		onLoad() {
			this.read()
			
		}
	}
</script>

<style lang="scss" scoped>
	page {
		background-color: #f4f4f4;
	}

	.box {
		width: 690rpx;
		/* height: 395rpx; */
		background: #FFFFFF;
		border-radius: 20rpx;
		/* opacity: 1; */
		margin: 20rpx auto;
		.content{
			border-bottom: 2rpx solid #ddd;
		}
	}
	.dark{
		background: #111;min-height: 100vh;
		.box{
			background: #181818;
			.title{
				color: #fff;
			}
			.content{
				border-bottom: 2rpx solid #111;
			}
		}
	}
</style>
