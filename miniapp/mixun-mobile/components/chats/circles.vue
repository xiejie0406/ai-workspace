<template>
	<view class="circleList" :class="{'dark':isDark == 1}">
		<view class="circleItem">
			<view class="contents topbox">
				<view class="name" @click.stop="addCircle()" >
					<u-icon class="mr10" name="plus" size="36"></u-icon>新建
				</view>
				<view class="searchBox">
					<input :value="searchCon" confirm-type="search" placeholder="输入圈子关键词..." @confirm="searchContent" />
					<view class="searchBtn" @click.stop="searchConfirm(searchCon)" ></view>
				</view>
			</view>
		</view>
		<view class="circleItem">
			<view class="contents">
				<view class="name havebtn">
					<view class="u-line-2">附近聊</view>
					<view class="joinBtn" @click.stop="goNearbyGroup()" >进入聊聊</view>
				</view>
				<view class="msg">
					进来说点什么～
				</view>
			</view>
		</view>
		<view class="listBox" @touchmove.stop>
			<scroll-view style="height: 100%;" :scroll-y="true" @scrolltolower="scrollBottom">
				<view class="circleItem" v-for="(item,index) in list" :key="index">
					<view class="avatar" v-if="item.icon">
						<image :src="item.icon"></image>
					</view>
					<view class="contents">
						<view class="name havebtn">
							<view class="u-line-2">{{ item.name }}</view>
							<view class="joinBtn" @click.stop="goGroup(item)" >进入聊聊</view>
						</view>
						<view class="msg">
							<u-read-more :toggle="true" :shadow-style="shadowStyle" show-height="60" close-text="圈子介绍详情" text-indent="0">
								<rich-text :nodes="item.description"></rich-text>
							</u-read-more>
						</view>
					</view>
				</view>
				<u-loadmore :status="status" :icon-type="iconType" :load-text="loadText" :margin-top="30" :margin-bottom="30" />
			</scroll-view>
		</view>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { getChatCircleList,updateChatCircleType } from '@/api/chat.js'
	export default {
		data() {
			return {
				shadowStyle: {
					paddingTop: "0rpx",
					paddingBottom: "10rpx",
					marginTop: "20rpx"
				},
				searchCon: '',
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
		computed:{
			...mapGetters(['isDark','circleList','chatNearbyId'])
		},
		// watch:{
		// 	circleList: {
		// 		handler(newVal,oldValue){
		// 			console.log(newVal)
		// 		},
		// 		deep: true,
		// 		immediate: true
		// 	}
		// },
		created() {
			// if(this.circleList == 0){
				this.getList()
			// }else{
			// 	this.list = Object.assign([],this.circleList)
			// 	this.list.sort((a,b) => b.id - a.id)
			// 	this.queryParams.maxId = this.list[0].id
			// }
		},
		methods:{
			searchContent({ detail } = e){
				this.searchCon = detail.value
				this.searchConfirm(this.searchCon)
			},
			searchConfirm(val){

				this.getList({ name: val })
			},
			scrollBottom(){
				if(this.status == 'nomore') return ;
				this.status = 'loading';
				this.queryParams.page ++;
				this.getList()

			},
			getList(params){
				if(params){
					this.queryParams = Object.assign(this.queryParams,params)
				}

				getChatCircleList(this.queryParams).then((res) => {

					if(this.queryParams.page === 1){
						this.list = res.data
					}else{
						// this.list = Array.from(new Set([...this.list, ...res.data]))
						this.list = this.list.concat(res.data)
					}
					// this.list.forEach((item,index) => {
					// 	if(!item.count){
					// 		this.$set(this.list[index],'count',0)
					// 	}
					// })
					// this.$store.dispatch('app/updateCircleList', this.list);
					if(res.data.length < this.queryParams.size) this.status = 'nomore';
					else this.status = 'loading';
				}).catch((err) => {

				})
			},
			addCircle(){
				uni.navigateTo({
					url: '/pages/tabber/chat/editGroup'
				})
			},
			goNearbyGroup(){
				let arr = this.chatNearbyId.split('_')
				let initGroupId = arr[0]
				this.$store.dispatch('chatMsg/addCircleGroupInfo', {id:initGroupId,name:'附近聊'});
				setTimeout(() => {
					uni.switchTab({
						url: '/pages/tabber/chat/index'
					})
				},500)
			},
			goGroup(row){
				this.list.forEach((item,index) => {
					if(item.id == row.id){
						item.count++
					}
				})
				this.$store.dispatch('app/updateCircleList', this.list);
				uni.navigateTo({
					url: '/pages/tabber/chat/circleChat?id='+row.id+'&name='+row.name+'&description='+row.description
				})
			}
		}
	}
</script>

<style lang="scss" scoped>
	.circleList{
		width: 100%;padding: 0 32rpx;box-sizing: border-box;
		.circleItem{
			display: flex;align-items: flex-start;justify-content: flex-start;
			.avatar{
				width: 100rpx;height: 100rpx;border-radius: 20rpx;margin-right: 28rpx;overflow: hidden;margin-top: 20rpx;
				image{
					width: 100%;height: 100%;
				}
			}
			.contents{
				flex: 1;
				border-bottom: 1px solid rgba(112, 112, 112, 0.2);padding: 20rpx 0;
				.name{
					font-weight: 600;color: #333;font-size: 36rpx;
					&.havebtn{
						display: flex;align-items: center;justify-content: space-between;
					}
					.joinBtn{
						width: 140rpx;height: 42rpx;text-align: center;font-size: 24rpx;line-height: 42rpx;
						background: #9954FE;color: #fff;flex-shrink: 0;
						box-shadow: 0rpx 3rpx 6rpx 1rpx rgba(0,0,0,0.16);
						border-radius: 30rpx;
					}
				}
				&.topbox{
					display: flex;
					.searchBox{
						margin-left: 40rpx;position: relative;flex: 1;
						input{
							border: 2rpx solid #C6C6C6;border-radius: 30rpx;height: 62rpx;padding: 0 62rpx 0 20rpx;box-sizing: border-box;
							background: rgba(255,255,255,0.5);font-size: 26rpx;
							
						}
						.searchBtn{
							display: block;position: absolute;right: 16rpx;top: 12rpx;content: '';
							width: 36rpx;height: 36rpx;background: url('@/static/image/chat/icon_search.png') no-repeat center;
							background-size: 100%;
						}
					}
				}
				
				.msg{
					color: #616161;font-size: 28rpx;line-height: 30rpx;
				}
				
			}
		}
		.listBox{
			width: 100%;height: calc(100vh - 298rpx);
			overflow-y: scroll;
		}
		&.dark{
			background: #111;
			.circleItem{
				.contents{
					.name{
						color: #d2d2d2;
					}
					&.topbox{
						.searchBox{
							input{
								border: 2rpx solid #333;
								background: rgba(0,0,0,0.5);color: #d2d2d2;
							}
						}
					}
				}
			}
		}
	}
</style>
