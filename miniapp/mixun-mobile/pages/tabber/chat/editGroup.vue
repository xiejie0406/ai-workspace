<template>
	<!-- 编辑群聊圈子 -->
	<!-- 圈子名称 -->
	<!-- 圈子介绍200 -->
	<view class="groupBox" :class="{'dark':isDark == 1}">
		<u-form :model="form" ref="gForm" label-width="130" :label-style="{color:isDark == 1?'#d2d2d2':'#333'}">
			<u-form-item label="圈子名称" prop="name">
				<u-input :custom-style="isDark == 1 ? inputStyleDark : inputStyle" v-model="form.name" @input="onKeyinput" placeholder="名称请不要用特殊字符" />
			</u-form-item>
			<u-form-item label="圈子介绍" prop="description">
				<u-input :custom-style="isDark == 1 ? inputAreaStyleDark : inputAreaStyle" v-model="form.description" type="textarea" placeholder="请输入不超过200字内容介绍" :maxlength="200" />
			</u-form-item>
			<u-form-item label="圈子图片(非必填)" prop="icon">
				<upload :value="form.icon" @input="setImgUrl"></upload>
			</u-form-item>
		</u-form>
		<u-button class="groupBtn w600" shape="circle" type="primary" :custom-style="btnStyle" @click="submit">提交</u-button>
		<view class="circleList mt90">
			<view class="tc fs32 pb10">当前已有关键词圈子</view>
			<view class="circleBox">
				<view class="circleItem" v-for="(item,index) in list" :key="index">
					<view class="avatar" v-if="item.icon">
						<image :src="item.icon"></image>
					</view>
					<view class="name">{{item.name}}</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import upload from '@/components/upload.vue'
	import { addChatCircle, getChatCircleList } from '@/api/chat.js'
	export default {
		components: { upload },
		data(){
			return {
				btnStyle:{
					boxShadow: 'inset 0rpx 5rpx 11rpx 2rpx #C19CCA',
					backgroundColor: '#8E5DB0'
				},
				inputAreaStyle:{
					backgroundColor: '#f4f5f6',
					borderRadius: '30rpx',
					padding: '10rpx 20rpx'
				},
				inputAreaStyleDark:{
					backgroundColor: '#303133',
					borderRadius: '30rpx',
					padding: '10rpx 20rpx',
					color: '#d2d2d2'
				},
				inputStyle:{
					backgroundColor: '#f4f5f6',
					borderRadius: '30rpx',
					padding: '0 20rpx'
				},
				inputStyleDark:{
					backgroundColor: '#303133',
					borderRadius: '30rpx',
					padding: '0 20rpx',
					color: '#d2d2d2'
				},
				list: [],
				queryParams: {
					page: 1,
					size: 10
				},
				form: {
					name: '',
					description: '',
					icon: '',
					clickFlag: true,
				},
				rules: {
					name: [
						{ 
							required: true, 
							message: '请输入圈子名称', 
							// 可以单个或者同时写两个触发验证方式 
							trigger: ['change','blur'],
						}
					],
					description: [
						{
							required: true,
							min: 5, 
							message: '介绍不能少于5个字', 
							trigger: 'change'
						}
					]
				}
			}
		},
		computed:{
			...mapGetters(['isDark'])
		},
		onLoad() {
			this.clear()
		},
		onShow() {
			this.getList()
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
		methods: {
			onKeyinput(val){
				this.getList({ name: val })
			},
			getList(params){
				if(params){
					this.queryParams = Object.assign(this.queryParams,params)
				}
				getChatCircleList(this.queryParams).then((res) => {
					this.list = res.data
				}).catch((err) => {

				})
			},
			submit() {
				if(!this.clickFlag){
					uni.showToast({
						title: '请不要重复点击',
						icon: 'none'
					})
					return false
				}
				this.$refs.gForm.validate(valid => {
					if (valid) {
						this.clickFlag = false
						addChatCircle(this.form).then((res) => {
							this.clickFlag = true
							this.clear()
							uni.navigateBack({
								delta:1,//返回层数，2则上上页
							})

						}).catch(() => {
							this.clickFlag = true
						})


					} else {

					}
				});
			},
			setImgUrl(val){
				this.$set(this.form,'icon',val)
			},
			clear(){
				this.form = {}
				this.clickFlag = true
			}
		},
		onReady() {
			this.$refs.gForm.setRules(this.rules);
		}
	}
</script>

<style lang="scss" scoped>
	.groupBox{
		width: 100%;padding: 0 40rpx;box-sizing: border-box;
		position: relative;height: 100vh;
		.groupBtn{
			position: absolute;bottom: 30rpx;left: 50%;transform: translate(-50%,0);
		}
		.circleList{
			width: 100%;color:#999;
			.circleBox{
				width: 100%;height: calc(100vh - 800rpx);overflow-y: scroll;
			}
			.circleItem{
				display: flex;align-items: flex-start;justify-content: flex-start;
				border-bottom: 1px solid rgba(112, 112, 112, 0.2);
				.avatar{
					width: 70rpx;height: 70rpx;border-radius: 20rpx;margin-right: 28rpx;
					image{
						width: 100%;height: 100%;margin-top: 20rpx;
					}
				}
				.name{
					font-weight: 500;color: #999;font-size: 32rpx;
					flex: 1;padding: 30rpx 0;
				}
			}
		}
		&.dark{
			:deep(.u-border-bottom:after) {
				border-bottom:1px solid #282828;
			}
			background: #111;
			.circleList{
				color:#ccc;
				// .circleItem{
				// 	.name{
				// 		color: #ccc;
				// 	}
				// }
			}
		}
	}
</style>
