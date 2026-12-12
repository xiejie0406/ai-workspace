<template>
	<!-- 举报 -->
	<!-- 发布色情内容
	发布政治敏感信息
	发布暴力恐怖内容
	发布其他违法信息
	发布欺诈信息
	违规发布广告
	其他（内容框让用户填写，200字限制） -->
	<view class="reportBox" :class="{'dark':isDark == 1}">
		<u-form :model="form" ref="rForm" :label-style="{color:isDark == 1?'#d2d2d2':'#333'}">
			<u-form-item label="用户">
				<u-input v-model="name" :custom-style="isDark == 1 ? inputStyleDark : inputStyle" type="text" disabled />
			</u-form-item>
			<u-form-item label="类型" prop="type">
				<u-radio-group v-model="form.type" :wrap="true" width="100%">
					<u-radio 
						@change="radioChange" 
						v-for="(item, index) in typeList" :key="index" 
						:name="item.text"
						 active-color="#8f60fc"
					>
						{{item.text}}
					</u-radio>
				</u-radio-group>
				<!-- <u-input v-model="form.type" type="select" @click="show = true" /> -->
			</u-form-item>
			<!-- <u-action-sheet :list="typeList" v-model="show" @click="typeCallback"></u-action-sheet> -->
			<u-form-item label="内容" prop="detail" v-if="form.type == '其他'">
				<u-input v-model="form.detail" :custom-style="isDark == 1 ? inputAreaStyleDark : inputAreaStyle" type="textarea" :maxlength="200" />
			</u-form-item>
		</u-form>
		<u-button class="reportBtn w600" shape="circle" type="primary" :custom-style="btnStyle" @click="submit">提交</u-button>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { report } from '@/api/publishdata.js'
	export default {
		data(){
			return {
				btnStyle:{
					boxShadow: 'inset 0rpx 5rpx 11rpx 2rpx #C19CCA',
					backgroundColor: '#8E5DB0',
					fontWeight: 500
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
				show: false,
				typeList: [
					{ text: '发布色情内容' },
					{ text: '发布政治敏感信息' },
					{ text: '发布暴力恐怖内容' },
					{ text: '发布其他违法信息' },
					{ text: '发布欺诈信息' },
					{ text: '违规发布广告' },
					{ text: '其他' }
				],
				name: '',
				form: {
					reportedUid: 0,
					type: '',
					detail: '',
				},
				rules: {
					type: [
						{ 
							required: true, 
							message: '请选择举报类型', 
							// 可以单个或者同时写两个触发验证方式 
							trigger: ['change','blur'],
						}
					],
					detail: [
						{
							required: true,
							min: 5, 
							message: '内容不能少于5个字', 
							trigger: 'change'
						}
					]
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
		onLoad(e) {
			this.form.reportedUid = e.uid
			this.name = e.name
		},
		methods: {
			typeCallback(index) {
				this.form.type = this.typeList[index].text;
			},
			radioChange(e) {

			},
			submit() {
				let _this = this
				this.$refs.rForm.validate(valid => {
					if (valid) {
						this.form.reasonIds = [this.form.type]
						report(this.form).then(res => {
							uni.showToast({
								title: '举报申请中',
								icon: 'none',
								duration: 2000
							})
							setTimeout(() => {
								_this.$tools.goBack(1)
							}, 850)
						})
					} else {

					}
				});
			}
		},
		onReady() {
			this.$refs.rForm.setRules(this.rules);
		}
	}
</script>

<style lang="scss" scoped>
	.reportBox{
		width: 100%;padding: 0 40rpx;box-sizing: border-box;
		position: relative;height: calc(max(100vh, 470px));
		.reportBtn{
			position: absolute;bottom: 30rpx;left: 50%;transform: translate(-50%,0);
		}
		&.dark{
			:deep(.u-radio__label) {
				color: #d2d2d2;
			}
			:deep(.u-border-bottom:after) {
				border-bottom:1px solid #282828;
			}
			background: #111;
		}
	}
</style>
