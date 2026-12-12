<template>
	<view class="quesBox u-rela" :class="{'dark':isDark == 1}">
		<view class="maesa">
			<text>{{description}}</text>
		</view>
		<view v-if="loadError" class="pl30 pr30 pt20 pb20">
			<view>题库加载失败：{{loadError}}</view>
			<u-button size="mini" :disabled="loading" @click="getList">重试加载</u-button>
		</view>
		<view v-else-if="loading" class="pl30 pt20 pb20">正在加载题库...</view>
		<u-subsection active-color="#8f60fc" :list="list" :current="current" @change="sectionChange"
			:bg-color="isDark == 1 ? '#181818':'#eeeeef'"
			:button-color="isDark == 1 ? '#303133':'#eeeeef'"
			:inactive-color="isDark == 1 ? '#d2d2d2':'#606266'"
		></u-subsection>
		<scroll-view scroll-y class="mainBox" v-if="!loading">
			<choice v-if="current === 0" 
				:paperId="paperId"
				:rate="passRate"
				:allList="questionList"
				@changeEdit="changeEdit"
				@showPopup="showPopup"
				@saveQuestion="saveQuestion"></choice>
			<judge v-else
				:paperId="paperId"
				:rate="passRate"
				:allList="questionList"
				@changeEdit="changeEdit"
				@showPopup="showPopup"
				@saveQuestion="saveQuestion"></judge>
		</scroll-view>
		<view class="btnBox u-abso u-flex">
			<view class="btn" @click="submitForm(savaStatus)">
				<template v-if="isEdit">保存设置</template>
				<template v-else>{{paperStatus==0?'已保存':'保存设置'}}</template>
			</view>
			<view class="btn" :class="{'active':isEdit||paperStatus!=2}" @click="submitForm(submitStatus)">
				<template v-if="!moderationEnabled">提交审核（暂未启用）</template>
				<template v-else-if="isEdit">提交审核</template>
				<template v-else>{{formatPaperStatus(paperStatus)}}</template>
			</view>
		</view>
		
		<u-popup v-model="showRule" mode="bottom">
			<view class="ruleBox">
				<view class="u-text-center fs36 pb20">问答规则</view>
				<view class="mb20">
					1、问答设置的目的：您可以通过设置一定的问题来过滤用户，未通过问答规则的用户将无法获取您的联系方式。
				</view>
				<view class="mb20">
					2、每设置一道题目将消耗10积分。
				</view>
				<view class="mb20">
					3、用户确认进入答题后将必须完成您设置的每一道题目，不可跳过某一题。
				</view>
				<view class="mb20">
					4、每一个题目都必须设置某一项正确答案。
				</view>
				<view class="mb20">
					5、已发布过的问题若重新编辑，仍需要重新审核，并将消耗10积分每题。
				</view>
				<view class="mb20">
					6、选择题选项请至少设置2个选项。
				</view>
			</view>
		</u-popup>
	</view>
</template>

<script>
	import { supplierEnabled } from '@/utils/runtime.js'
	import choice from '@/components/question/choice.vue'
	import judge from '@/components/question/judge.vue'
	import { mapGetters,mapState } from 'vuex'
	import { addQuestion, getMyQuestionList } from '@/api/question.js'
	export default {
		components: { choice, judge },
		data() {
			return {
				description: '设置问答可以避免黄金以下会员等不符合条件的人打扰您',
				list: [{
					name: '选择题'
				}, {
					name: '判断题'
				}],
				current: 0,
				saveParams: {},
				savaStatus: 0,
				submitStatus: 1,
				paperId: null,
				questionList: [],
				passRate: 0,
				loading: false,
				loadError: '',
				showRule: false,
				paperStatus: null,//0已保存(草稿) 1待审核 2审核通过 3拒绝
				isEdit: false,
				clickFlag: true
			}
		},
		onLoad() {
			this.getList()
		},
		onShow() {
			this.$tools.setThemeStyle(this.isDark)
		},
		computed:{
			...mapGetters(['quesItems','delQuesIndex','isDark']),
			moderationEnabled() { return supplierEnabled('contentModeration') }
		},
		methods: {
			//0已保存(草稿) 1待审核 2审核通过 3拒绝
			formatPaperStatus(val){
				switch(val){
					case 1:
						return '待审核';
						break;
					case 2:
						return '审核通过';
						break;
					case 3:
						return '拒绝';
						break;
					default:
						return '提交审核';
						break;
				}
			},
			sectionChange(index){
				this.$store.dispatch('app/updateQuesItem', this.saveParams);
				this.current = index
			},
			saveQuestion(params){
				let showIndex = 0
				this.saveParams = Object.assign({},params)
				if(this.saveParams.qaQuestionSaveParams.length > 0){
					this.saveParams.qaQuestionSaveParams.forEach((item) => {
						if(item.showIndex > this.delQuesIndex && this.delQuesIndex > 0){
							item.showIndex = item.showIndex - 1
						}
						showIndex ++
					})
				}
				this.$store.dispatch('app/updateDelQuesIndex', 0);
				this.$store.dispatch('app/updateQuesIndex', showIndex);
				//题目删完后调清空答题
				if(showIndex == 0 && this.questionList.length > 0){
					this.clearForm()
				}
			},
			//清空答题配置
			clearForm(){
				if (this.loading || this.loadError) { this.$u.toast('请先成功加载题库后再保存'); return }
				this.saveParams.qaQuestionSaveParams = []
				this.saveParams.passRate = 0
				this.saveParams.status = 0
				addQuestion(this.saveParams).then((res) => {
					this.$tools.showtt('已清空题库')
					this.$store.dispatch('app/updateQuesItem', {});
					this.getList()
				}).catch((res) => {
					this.$tools.showtt(res.msg)
				})
			},
			// 0提交保存 1提交审核
			submitForm(status){
				if (this.loading || this.loadError) { this.$u.toast('请先成功加载题库后再保存'); return }
				if (status == 1 && !this.moderationEnabled) { this.$u.toast('内容审核暂未启用，可保存草稿'); return }
				if(status == 1 && !this.isEdit && this.paperStatus == 2){//已通过并且未编辑
					return false
				}
				if(this.saveParams.passRate == 0 || this.saveParams.passRate == null || this.saveParams.passRate == ''){
					this.$u.toast('请设置答题正确率～');
					return false
				}
				let quesCount = 0,answerCount = 0;
				if(this.saveParams.qaQuestionSaveParams && this.saveParams.qaQuestionSaveParams.length > 0){
					this.saveParams.qaQuestionSaveParams.forEach((item) => {
						quesCount ++;
						if(item.title && item.qaAnswerSaveParams.length > 0){
							item.qaAnswerSaveParams.forEach((i) => {
								if(i.optionContent && i.isAnswer == 1){
									answerCount ++;
								}
							})
						}
					})
					this.saveParams.qaQuestionSaveParams.sort((a,b) => {
						return a.showIndex - b.showIndex
					})
				}
				if(quesCount > 0 && quesCount === answerCount){
					if(!this.clickFlag){
						uni.showToast({
							title: '请不要频繁点击',
							icon: 'none'
						})
						return false
					}
					let args = { ...this.saveParams, status: status }
					this.clickFlag = false
					addQuestion(args).then((res) => {
						this.$tools.showtt(res.msg)
						this.$store.dispatch('app/updateQuesItem', {});
						this.getList()
						this.clickFlag = true
					}).catch((res) => {
						this.clickFlag = true
						this.$tools.showtt(res.msg)
					})
				}else{
					this.$u.toast('请确定问题答案是否填充完整～');
				}
				// console.log('题目有：'+quesCount)
				// console.log('答案有：'+answerCount)
			},
			async getList(){
				if (this.loading) return
				this.loading = true
				this.loadError = ''
				try {
					const res = await getMyQuestionList()
					const paper = res.data
					if (!paper || typeof paper !== 'object' || Array.isArray(paper)) throw new Error('题库响应格式不正确')
					const questions = paper.qaQuestionListReplies == null ? [] : paper.qaQuestionListReplies
					if (!Array.isArray(questions)) throw new Error('题目列表格式不正确')
					this.isEdit = false
					this.paperId = paper.id
					this.passRate = paper.passRate
					this.paperStatus = paper.status
					this.questionList = questions.map((item,index) => ({ ...item, showIndex: index+1 }))
				} catch (error) {
					this.loadError = error?.msg || error?.message || '网络请求失败，请检查服务连接后重试'
				} finally {
					this.loading = false
				}
			},
			changeEdit(){
				this.isEdit = true
			},
			showPopup(val){
				this.showRule = val
			}
		}
	}
</script>

<style lang="scss" scoped>
	.maesa {
		width: 100%;
		height: 56rpx;
		background: rgba(150, 0, 238, 0.1);
		display: flex;
		align-items: center;
		justify-content: center;
	
		font-size: 28rpx;
		font-family: PingFang SC-Regular, PingFang SC;
		font-weight: 400;
		color: #9600EE;
	}
	.quesBox{
		width: 100%;height: 100vh;
		.mainBox{
			width: 100%;height: calc(100vh - 70rpx - 88rpx - 56rpx);
		}
		.btnBox{
			bottom: 0;left: 0;
			width: 100%;height: 88rpx;
			background: #eee;
			.btn{
				width: 50%;height: 88rpx;line-height: 88rpx;
				text-align: center;color: #8f60fc;
				&:last-child{
					background: #999;color: #fff;
				}
				&.active{
					background: #8f60fc;color: #fff;
				}
			}
		}
		.ruleBox{
			padding: 32rpx;
			line-height: 40rpx;
		}
		&.dark{
			background: #111;
			.btnBox{
				background: #181818;
			}
		}
	}
</style>
