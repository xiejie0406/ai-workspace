<template>
	<view class="choiceBox" :class="{'dark':isDark == 1}">
		<view class="choiceItem" v-for="(item,index) in quesItem" :key="index">
			<u-cell-group :border="false">
				<u-cell-item :arrow="false" hover-class="none">
					<template #title><text  class="btitle" style="margin-right: 10rpx;">问题{{item.showIndex}}</text></template>
					<template #right-icon><view  v-if="!item.showEdit" @click.stop="editItem(index)" >
						<u-icon color="#8f60fc" name="edit-pen"></u-icon>
						<text class="ml10" style="color:#8f60fc">编辑</text>
					</view>
<view  v-else @click.stop="closeEditItem(index)" >
						<u-icon color="#8f60fc" name="edit-pen-fill"></u-icon>
						<text class="ml10" style="color:#8f60fc">取消编辑</text>
					</view>
<view  style="margin-left: 20rpx;" @click.stop="deleteItem(index)" >
						<u-icon color="#fa3534" name="trash"></u-icon>
						<text class="ml10 u-type-error">删除</text>
					</view></template>
					
					
				</u-cell-item>
				<u-cell-item :arrow="false" hover-class="none">
					<template #title><text  class="btitle" style="margin-right: 10rpx;">标题</text></template>
					<u-input :custom-style="isDark == 1 ? inputAreaStyleDark : inputAreaStyle" :disabled="!item.showEdit"
						v-model="quesItem[index].title" 
						type="textarea" 
						placeholder="请输入问答标题" />
				</u-cell-item>
				<u-cell-item :arrow="false" hover-class="none" value="添加选项" @click="addItem(index)">
					<template #title><text  class="btitle">选项</text></template>
					<template #right-icon><u-icon  name="plus" color="#8f60fc" style="margin-left: 10rpx;"></u-icon></template>
				</u-cell-item>
				<template v-for="(i,j) in item.qaAnswerSaveParams" :key="j">
<u-cell-item :arrow="false" hover-class="none">
						<template #title><view >
							<u-icon  style="margin-right: 10rpx;"
								name="checkbox-mark" 
								size="60"
								:color="i.isAnswer == activeValue ? '#8f60fc' : '#ccc'"
								@click.stop="changeAnswer(i.isAnswer,index,j)"
								
							></u-icon>
							<text style="margin-right: 10rpx;color: #ccc;">
								选项{{parseInt(j+1)}}
							</text>
						</view></template>
						<u-input maxlength="20" :custom-style="isDark == 1 ? inputStyleDark : inputStyle" :disabled="!item.showEdit"
							v-model="quesItem[index].qaAnswerSaveParams[j].optionContent" 
							type="text" 
							placeholder="请输入选项内容" />
						<template #right-icon><u-icon style="margin-left: 10rpx;"  name="minus" @click="removeItem(index,i)" ></u-icon></template>
					</u-cell-item>
				</template>
				<u-cell-item :arrow="false" hover-class="none" :border-bottom="false">
					<template #title><view  class="btitle" style="margin-right: 10rpx;">附加图片<br>(非必须)</view></template>
					<template v-if="!item.showEdit">
						<u-image :src="quesItem[index].questionImg" width="200" height="200" mode="aspectFit"></u-image>
					</template>
					<template v-else>
						<upload :value="quesItem[index].questionImg" @input="(val) => setImgUrl(val,index)"></upload>
					</template>
				</u-cell-item>
			</u-cell-group>
		</view>
		<view class="btnBox">
			<u-button 
				size="medium" 
				shape="circle" 
				type="primary"
				:custom-style="btnStyle" 
				@click="addQuestion"
			>添加问题</u-button>
			<view class="u-text-center mt20 fs24 ruleTitle" @click="showRules">问答规则</view>
		</view>
		<view class="rateBox" v-if="quesItem.length > 0">
			<view class="title">对方要达到的正确率</view>
			<u-radio-group width="25%" active-color="#8f60fc" v-model="passRate" @change="radioGroupChange">
				<u-radio 
					@change="radioChange" 
					v-for="(item, index) in list" :key="index" 
					:name="item.name"
					:disabled="item.disabled"
				>
					{{item.label}}
				</u-radio>
			</u-radio-group>
		</view>
		
		<u-modal ref="uModal" 
			:async-close="true" 
			:show-cancel-button="true"
			v-model="showDeleteTips" 
			:content="textDeleteTips" 
			@confirm="confirmDelete"
		></u-modal>
	</view>
</template>

<script>
	import upload from '@/components/upload.vue'
	import { mapGetters,mapState } from 'vuex'
	export default {
		components: { upload },
		props: ['paperId','rate','allList'],
		data() {
			return {
				showDeleteTips: false,
				textDeleteTips: '确认删除整个题目？',
				deleteIndex: null,
				btnStyle:{
					marginTop: '20px',
					// backgroundImage: 'linear-gradient(to bottom right, #a682e2, #28104c)',
					boxShadow: 'inset 0rpx 5rpx 11rpx 2rpx #C19CCA',
					backgroundColor: '#8E5DB0',
					width: '100%'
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
				value:'',
				
				activeValue: 1,
				inactiveValue: 0,
				list: [
					{
						name: '20',
						label: '20%',
						disabled: false
					},
					{
						name: '40',
						label: '40%',
						disabled: false
					},
					{
						name: '80',
						label: '80%',
						disabled: false
					},
					{
						name: '100',
						label: '100%',
						disabled: false
					}
				],
				questionType: 1,//1选择题 2判断题
				passRate: null,//通过达标率
				quesItem: [],
				myshowIndex: 0,
				// quesItem: [{
				// 	title:'',
				// 	qaAnswerSaveParams:[{
				// 		optionContent:'',
				// 		isAnswer:0//1是0否
				// 	}],
				// 	questionImg:''
				// }]
			};
		},
		computed:{
			...mapGetters(['quesIndex','quesItems','delQuesIndex','isDark'])
		},
		watch:{
			quesItem: {
				handler(newVal,oldValue){
					this.submit()
				},
				deep: true
			},
			rate: {
				handler(newVal,oldValue){
					this.passRate = newVal
				},
				immediate: true
			},
		},
		created() {
			let arrItems = [],originalData = [];
			//看vuex里面有没有存储数据
			if(this.quesItems.qaQuestionSaveParams){
				originalData = this.quesItems.qaQuestionSaveParams
			}else{
				originalData = this.allList
			}
			if(originalData && originalData.length > 0){
				originalData.forEach((item,index) => {
					if(item.questionType == this.questionType){
						arrItems.push({
							qaAnswerSaveParams: item.qaAnswers,
							...item, 
							showIndex: item.showIndex ? item.showIndex : index+1,
							showEdit: item.id ? false : true ,
						})
					}
				})
			}
			this.quesItem = Object.assign([],arrItems)
		},
		methods:{
			// 选中某个单选框时，由radio时触发
			radioChange(e) {
				// console.log(e);
			},
			// 选中任一radio时，由radio-group触发
			radioGroupChange(e) {
				this.passRate = e;
				this.submit()
				this.$emit('changeEdit')
				// console.log(e);
			},
			changeAnswer(val,index,i){
				if(!this.quesItem[index].showEdit){
					return false
				}
				let answer = null;
				this.$nextTick(() =>{
					if(val == this.activeValue){
						answer = this.inactiveValue
					}else{
						answer = this.activeValue
						this.quesItem[index].qaAnswerSaveParams.forEach((item) => {
							item.isAnswer = this.inactiveValue
						})
					}
					this.quesItem[index].qaAnswerSaveParams[i].isAnswer = answer
				})
			},
			removeItem(i,item) {
				if(!this.quesItem[i].showEdit){
					return false
				}
				let index = this.quesItem[i].qaAnswerSaveParams.indexOf(item)
				if (index !== -1) {
					this.quesItem[i].qaAnswerSaveParams.splice(index, 1)
				}
			},
			addItem(i) {
				if(!this.quesItem[i].showEdit){
					return false
				}
				let len = this.quesItem[i].qaAnswerSaveParams.length
				if(len >= 4){
					this.$u.toast('每个问题最多只能设置4个选项');
					return false
				}
				this.quesItem[i].qaAnswerSaveParams.push({
					optionContent:'',
					isAnswer:0
				});
			},
			// 开启问题编辑
			editItem(i){
				this.quesItem[i].showEdit = true
				this.$emit('changeEdit')
			},
			// 关闭问题编辑
			closeEditItem(i){
				this.quesItem[i].showEdit = false
			},
			// 删除问题
			deleteItem(i){
				this.deleteIndex = i
				this.showDeleteTips = true
				// this.quesItem.splice(i, 1)
				this.$emit('changeEdit')
			},
			confirmDelete(){
				this.$store.dispatch('app/updateDelQuesIndex', this.quesItem[this.deleteIndex].showIndex);
				this.quesItem.splice(this.deleteIndex, 1)
				this.deleteIndex = null
				this.showDeleteTips = false
			},
			addQuestion() {
				this.quesItem.push({
					title:'',
					qaAnswerSaveParams:[{
						optionContent:'',
						isAnswer:0
					}],
					questionImg:'',
					questionType: this.questionType,
					showIndex: parseInt(this.quesIndex) + 1,
					showEdit: true
				})
				this.$emit('changeEdit')
			},
			setImgUrl(val,index){
				this.quesItem[index].questionImg = val
				this.$emit('changeEdit')
			},
			submit(){
				let args = {
					passRate: this.passRate,
					qaQuestionSaveParams: []
				}
				let otherQues = [],originalData = [];
				if(this.quesItems.qaQuestionSaveParams){
					originalData = this.quesItems.qaQuestionSaveParams
				}else{
					originalData = this.allList
				}
				if(originalData && originalData.length > 0){
					originalData.forEach((item) => {
						if(item.questionType != this.questionType){
							otherQues.push({ qaAnswerSaveParams: item.qaAnswers, ...item})
						}
					})
				}
				args.qaQuestionSaveParams = [...this.quesItem,...otherQues]
				if(this.paperId){
					args.id = this.paperId
				}
				this.$emit('saveQuestion',args)
			},
			showRules(){
				this.$emit('showPopup',true)
			}
		}
	}
</script>

<style lang="scss" scoped>
.choiceBox{
	width: 100%;padding: 24rpx;box-sizing: border-box;
	background: #F6F7FB;
	.choiceItem{
		margin-bottom: 20rpx;
	}
	.btnBox{
		width: 100%;padding: 0 32rpx;box-sizing: border-box;
	}
	.rateBox{
		width: 100%;padding: 0 32rpx;box-sizing: border-box;margin-top: 20rpx;
		.title{
			padding: 30rpx 0 10rpx 0;
			font-size: 30rpx;
			text-align: left;
			color: #909399;
		}
	}
	&.dark{
		background: #111;
		.ruleTitle{
			color: #ccc;
		}
		.rateBox{
			color: #ccc;
			.title{
				color: #d2d2d2;
			}
		}
		.btitle{
			color: #d2d2d2;
		}
		:deep(.u-cell-item-box) {
			background: #181818;
		}
		:deep(.u-border-bottom) {
			&::after{
				border-color: #111111;
			}
		}
		:deep(.u-radio__label) {
			color: #ccc;
		}
	}
}
</style>
