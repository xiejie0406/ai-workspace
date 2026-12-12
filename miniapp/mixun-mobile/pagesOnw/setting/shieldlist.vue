<template>
	<!-- 屏蔽名单 -->
	<view class="likeList" :class="{'dark':isDark == 1}">
		<scroll-view style="height: 100%;" :scroll-y="true" @scrolltolower="scrollBottom">
			<view class="likeItem" v-for="(item,index) in list" :key="index">
				<view class="avatar">
					<image :src="item.userinfo.icon"></image>
				</view>
				<view class="contents">
					<view class="head">
						<view class="name">{{ item.remarkName || item.userinfo.nickname }}</view>
						<view class="removeBtn" @click.stop="handleRemove(item)" >移出</view>
					</view>
				</view>
			</view>
			<u-loadmore :status="status" :icon-type="iconType" :load-text="loadText" :margin-top="30" :margin-bottom="30" />
		</scroll-view>
		<u-modal v-model="show" @confirm="confirm" :content="content" :show-cancel-button="true" :mask-close-able="true"></u-modal>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { removeShield, getShieldList } from '@/api/chat.js'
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
				show: false,
				removeObj: {},
				content: '',
				queryParams: {
					page: 1,
					size: 10
				}
			};
		},
		onLoad() {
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
			scrollBottom(){
				if(this.status == 'nomore') return ;
				this.status = 'loading';
				this.queryParams.page ++;
				this.getList()

			},
			getList(){
				this.queryParams.groupId = this.groupId
				getShieldList(this.queryParams).then((res) => {
					if(this.queryParams.page === 1){
						this.list = res.data
					}else{
						this.list = this.list.concat(res.data)
					}
					if(res.data.length < this.queryParams.size) this.status = 'nomore';
					else this.status = 'loading';
				}).catch((err) => {

				})
			},
			handleRemove(row){
				this.removeObj = Object.assign({},row)
				this.content = '是否确认将'+row.userinfo.nickname+'移出黑名单？'
				this.show = true
			},
			cancel(){
				this.show = false
				this.removeObj = {}
				this.content = ''
			},
			confirm() {
				if(!this.removeObj.relatedUid){
					uni.showToast({
						title: '操作有误',
						icon: 'none'
					})
				}
				removeShield({ relatedUid: this.removeObj.relatedUid }).then((res) => {
					uni.showToast({
						title: '移出成功',
						icon: 'none'
					})
					this.getList()
					this.cancel()
				}).catch((err)=>{

					this.cancel()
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
				width: 80rpx;height: 80rpx;border-radius: 20rpx;margin-right: 28rpx;overflow: hidden;
				margin-top: 20rpx;margin-bottom: 10rpx;
				image{
					width: 100%;height: 100%;
				}
			}
			.contents{
				flex: 1;min-height: 110rpx;
				border-bottom: 1px solid rgba(112, 112, 112, 0.2);padding: 20rpx 0;
				.head{
					display: flex;align-items: center;justify-content: space-between;
					font-size: 24rpx;
					.name{
						font-weight: 600;color: #999;font-size: 28rpx;
					}
					.num{
						color: #6A6A6C;font-size: 20rpx;
						display: flex;align-items: center;justify-content: flex-end;
						image{
							width: 28rpx;height: 26rpx;margin-left: 6rpx;
						}
					}
				}
				.msg,.removeBtn{
					color: #616161;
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
						color: #999;
					}
					.msg,.num,.removeBtn{
						color: #999;
					}
				}
				
			}
		}
	}
</style>
