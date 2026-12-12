<template>
	<view>
		<u-popup v-model="showPopup" :mask-close-able="false" mode="center" length="85%" border-radius="40">
			<view class="answerBox">
				<view class="fs36 u-text-center pb20">问答填写</view>
				<view v-if="!isAnswer" class="fs26">此用户设置了问答题目，您必须通过对方的考验后才可获得对方的信息，
				未通过暂不消耗积分，请认真对待，感谢您的支持。
				（正确率达到{{passRate}}%及以上即可获得对方的信息）</view>
				<view class="startBox" v-if="!isAnswer && step == 'start'">
					<view class="u-text-center fs32 pb30 pt30">是否开始对方的问答？</view>
					<u-button
						size="medium" 
						shape="circle" 
						type="primary"
						:custom-style="btnStyle" 
						@click="start"
					>开始答题</u-button>
					<u-button
						size="medium" 
						shape="circle" 
						type="plain"
						:custom-style="btnStyle2" 
						@click="jumpQues"
					>黄金以上会员可消耗{{quesCount*500}}积分跳过问答</u-button>
					<u-button
						size="medium" 
						shape="circle" 
						type="plain"
						:custom-style="btn2Style"
						@click="close"
					>关闭</u-button>
				</view>
				<!-- 结果 -->
				<view class="resultBox" v-if="!isAnswer && step == 'end'">
					<template v-if="answerRate >= passRate">
						<view class="u-text-center fs32 pt30 pb20">恭喜您通过了对方的考验</view>
						<view class="u-text-center fs32 pb30">正确率：{{answerRate}}%</view>
						<u-button
							size="medium" 
							shape="circle" 
							type="primary"
							:custom-style="btnStyle" 
							@click="answerCorrect"
						>我真强</u-button>
						<view class="fs20 pt10 u-text-center">刮开对方的信息</view>
					</template>
					<template v-else>
						<view class="u-text-center fs32 pb20 pt30">不好意思您未通过对方的考验</view>
						<view class="u-text-center fs32 pb30">正确率：{{answerRate}}%</view>
						<u-button
							size="medium" 
							shape="circle" 
							type="primary"
							:custom-style="btnStyle" 
							@click="answerError"
						>重新换一个</u-button>
						<view class="fs20 pt10 u-text-center">在对方未更改试题的情况下您将不可再遇到此用户</view>
					</template>
				</view>
				<!-- 题目 -->
				<view class="questionBox" v-if="isAnswer && quesList[quesIndex]">
					<view class="fs32 pb40">{{quesIndex+1}}. {{getQuesType(quesList[quesIndex].questionType)}}</view>
					<view>{{ quesList[quesIndex].title }}</view>
					<view class="quesItems">
						<ul>
							<template v-for="(i,j) in quesList[quesIndex].qaAnswers" :key="j">
<li :class="{'active': activeItem.quesId == quesList[quesIndex].id && activeItem.answerId == i.id}" @click="clickItem(quesList[quesIndex].id,i.id)">
									{{ i.optionContent }}
									<u-icon name="checkbox-mark" color="#fff" size="26"></u-icon>
								</li>
							</template>
							<!-- <li>
								西瓜
								<u-icon name="checkbox-mark" color="#fff" size="26"></u-icon>
							</li>
							<li>牛奶</li>
							<li>芒果</li> -->
						</ul>
					</view>
					<view class="fs24 pt20 mb20">剩余题目 {{quesIndex+1}} / {{quesCount}}</view>
					<view class="u-text-center quesImg" v-if="quesList[quesIndex].questionImg">
						<u-image @click="imgPreview(quesList[quesIndex].questionImg)" width="100%" height="300rpx" mode="aspectFit" :src="quesList[quesIndex].questionImg"></u-image>
					</view>
					<u-button
						size="medium" 
						shape="circle" 
						type="primary"
						:custom-style="btnStyle" 
						@click="saveQues"
					>提交<span v-if="(quesIndex+1) != quesCount">去下一题</span></u-button>
					<view class="pt20" style="display: flex;justify-content: space-between;">
						<view><text @click="preQues" v-if="quesIndex > 0 && answerObj.qaQuestionParamList.length > 0">上一题</text></view>
						<view><text @click="nextQues" v-if="isNext">下一题</text></view>
					</view>
				</view>
			</view>
		</u-popup>
	</view>
</template>

<script>
import { runtime, localResource } from '@/utils/runtime.js'

	import { addAnswer, getOtherQuestionList } from '@/api/question.js'
	export default {
		props: ['show','uid','type'],
		data() {
			return {
				// src:localResource('test/20230321/d4167dc3dadcbfe18cd59052f2601121.jpeg'),
				btnStyle:{
					marginTop: '20rpx',
					backgroundImage: 'linear-gradient(to bottom right, #a682e2, #28104c)',
					width: '100%'
				},
				btnStyle2:{
					marginTop: '20rpx',
					backgroundImage: 'linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%)',
					color: '#000',
					width: '100%'
				},
				btn2Style:{
					marginTop: '40rpx',
					width: '100%'
				},
				showPopup: false,
				passRate: 0,
				answerRate: 0,
				quesIndex: 0,
				quesCount: 1,
				isAnswer: false,
				isNext: false,
				step: 'start',
				quesList: [],
				answerObj: {
					qaPaperId: 0,
					qaQuestionParamList: []
				},
				activeItem: {
					quesId: null,
					answerId: null
				}
			};
		},
		created() {
			this.getQuestion()
		},
		methods:{
			getQuesType(val){
				let questype = val == 1 ? '选择题' : '判断题';
				return questype;
			},
			getQuestion(){
				getOtherQuestionList({uid:this.uid}).then((res) => {
					this.passRate = res.data.passRate;
					this.quesList = res.data.qaQuestionListReplies?res.data.qaQuestionListReplies:[];
					this.quesCount = res.data.qaQuestionListReplies?res.data.qaQuestionListReplies.length:0;
					this.answerObj.qaPaperId = res.data.id;
					//有问答题目显示答题，没有跟回答正确一样走下一步
					if(this.quesList.length > 0){
						this.showPopup = true;
						uni.hideTabBar()
					}else{
						this.answerCorrect()
					}
				})
			},
			//开始答题
			start(){
				this.isAnswer = true
				this.step = 'answer'
			},
			//上一题
			preQues(){
				if(this.quesIndex > 0){
					this.quesIndex --
					this.activeItem.quesId = this.quesList[this.quesIndex].id
					let obj = this.answerObj.qaQuestionParamList.filter((item) => {
						return item.qaQuestionId == this.activeItem.quesId
					})
					if(obj.length > 0){
						this.activeItem.answerId = obj[0].qaAnswerParamList[0].qaAnswerId
					}
					this.isNext = true
				}
			},
			//下一题
			nextQues(){
				if(this.quesIndex < (this.quesList.length -1)){
					this.quesIndex ++
					this.activeItem.quesId = this.quesList[this.quesIndex].id
					let obj = this.answerObj.qaQuestionParamList.filter((item) => {
						return item.qaQuestionId == this.activeItem.quesId
					})
					if(obj.length > 0){
						this.activeItem.quesId = this.quesList[this.quesIndex].id
						this.activeItem.answerId = obj[0].qaAnswerParamList[0].qaAnswerId
						this.isNext = true
					}else{
						this.activeItem.quesId = null
						this.activeItem.answerId = null
						this.isNext = false
					}
				}
			},
			//点击选项
			clickItem(id,answer){
				this.activeItem.quesId = id;
				this.activeItem.answerId = answer;
			},
			//提交下一题
			saveQues(){
				let obj = this.answerObj.qaQuestionParamList.filter((item) => {
					return item.qaQuestionId == this.activeItem.quesId
				})
				if(obj.length > 0){
					this.answerObj.qaQuestionParamList.forEach((item) => {
						if(item.qaQuestionId == this.activeItem.quesId){
							item.qaAnswerParamList = [{ qaAnswerId: this.activeItem.answerId}]
						}
					})
				}else{
					this.answerObj.qaQuestionParamList.push({
						qaQuestionId: this.activeItem.quesId,
						qaAnswerParamList: [{ qaAnswerId: this.activeItem.answerId}]
					})
				}
				
				if((this.quesIndex+1) == this.quesList.length){
					this.answer()
				}else{
					this.nextQues()
				}
			},
			//图片预览
			imgPreview(val){
				if(val){
					uni.previewImage({
						urls:[val]
					})
				}
			},
			answer(){
				addAnswer(this.answerObj).then((res) => {
					this.isAnswer = false;
					this.step = 'end';
					this.answerRate = res.data.precisionRate;
				})
			},
			//回答正确调父组件
			answerCorrect(){
				this.$emit('showUserInfo',this.type)
			},
			//回答错误调父组件
			answerError(){
				this.$emit('showOtherInfo',this.type)//看别人的
				this.close()
			},
			//关闭
			close(){
				this.showPopup = false;
				uni.showTabBar()
				this.$emit('closeAnswer',this.type)
			},
			//跳过问答
			jumpQues(){
				this.$emit('jumpQues',this.type)
			}
		}
	}
</script>

<style lang="less" scoped>
.answerBox{
	padding: 40rpx 36rpx;
	.questionBox{
		.quesItems{
			ul{
				li{
					border: 1px solid #eee;padding: 10rpx 20rpx;color: #999;
					display: flex;justify-content: space-between;
					border-radius: 30rpx;margin-top: 20rpx;font-size: 26rpx;
					&.active{
						color: #fff;
						background-image: linear-gradient(to right, #8f60fc, #a682e2);
					}
				}
			}
		}
		.quesImg{
			width: 100%;height: 300rpx;overflow: hidden;
		}
	}
}
</style>
