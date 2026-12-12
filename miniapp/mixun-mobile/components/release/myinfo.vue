<template>
	<view>
		<view class="mb24 rowjbic">
			<view>
				<text style="color: #FA3534;">*</text>
				<text class="fs32 fwb">城市</text>
			</view>
			<view class="rowic">
				<view @click="showPositionFunc" class="w450 h88 br44 fs28 pr20 rowjbic"
					style="border: 1rpx solid #ddd; padding-left: 125rpx;">
					<text class="c999" >{{textPosition||'请选择'}}</text>
					<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
				</view>
				<view class="mr10">
					<u-picker mode="region" 
						v-model="showPosition" 
						:default-region="defaultRegion" 
						@confirm="confirmPosition"></u-picker>
				</view>
			</view>
		</view>
		<view class="mb24 rowjbic">
			<view>
				<text style="color: #FA3534;">*</text>
				<text class="fs32 fwb">性别</text>
			</view>
			<view class="rowic">
				<view @click="showSexFunc" class="w450 h88 br44 fs28 pr20 rowjbic"
					style="border: 1rpx solid #ddd; padding-left: 125rpx;">
					<text class="c999">{{textSex}}</text>
					<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
				</view>
				<view class="mr10">
					<u-select mode="single-column" title="性别" :safe-area-inset-bottom="true"
						@confirm="confirmSex" 
						v-model="showSex" 
						:default-value="valueSex" 
						:list="sexList"></u-select>
				</view>
			</view>
		</view>
		<view class="mb24 rowjbic">
			<view>
				<text style="color: #FA3534;">*</text>
				<text class="fs32 fwb">年龄</text>
			</view>
			<view class="rowic">
				<view @click="showAgeFunc" class="w450 h88 br44 fs28 pr20 rowjbic"
					style="border: 1rpx solid #ddd; padding-left: 125rpx;">
					<text class="c999">{{textAge}}</text>
					<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
				</view>
				<view class="mr10">
					<u-select mode="single-column" title="年龄" :safe-area-inset-bottom="true"
						@confirm="confirmAge" 
						v-model="showAge" 
						:default-value="formatDefault('age',textAge)"
						:list="ageList">
					</u-select>
				</view>
			</view>
		</view>
		<view class="mb24 rowjbic">
			<text class="fs32 fwb ">星座</text>
			<view class="rowic">
				<view @click="showStarFunc" class="w450 h88 br44 fs28 pr20 rowjbic"
					style="border: 1rpx solid #ddd; padding-left: 125rpx;">
					<text class="c999">{{textStar}}</text>
					<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
				</view>
				<view class="mr10">
					<u-select mode="single-column" title="星座" :safe-area-inset-bottom="true"
						@confirm="confirmStar" 
						v-model="showStar" 
						:default-value="formatDefault('star',textStar)"
						:list="starList"></u-select>
				</view>
			</view>
		</view>
		<view class="mb24 rowjbic">
			<text class="fs32 fwb ">身高</text>
			<view class="rowic">
				<view @click="showHeightFunc" class="w450 h88 br44 fs28 pr20 rowjbic"
					style="border: 1rpx solid #ddd; padding-left: 125rpx;">
					<text class="c999">{{textHeight}}</text>
					<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
				</view>
				<view class="mr10">
					<u-select mode="single-column" title="身高" :safe-area-inset-bottom="true"
						@confirm="confirmHeight" 
						v-model="showHeight"
						:default-value="formatDefault('height',textHeight)" 
						:list="heightList"></u-select>
				</view>
			</view>
		</view>
	
		<view class="mb24 rowjbic">
			<text class="fs32 fwb ">生肖</text>
			<view class="rowic">
				<view @click="showShengxFunc" class="w450 h88 br44 fs28 pr20 rowjbic"
					style="border: 1rpx solid #ddd; padding-left: 125rpx;">
					<text class="c999">{{textShengx}}</text>
					<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
				</view>
				<view class="mr10">
					<u-select mode="single-column" title="生肖" :safe-area-inset-bottom="true"
						@confirm="confirmShengx" 
						v-model="showShengx" 
						:default-value="formatDefault('shengx',textShengx)" 
						:list="shengxList"></u-select>
				</view>
			</view>
		</view>
		<view class="mb24 rowjbic">
			<text class="fs32 fwb">颜值自评</text>
			<view class="rowic">
				<view @click="showAppearanceFunc" class="w450 h88 br44 fs28 pr20 rowjbic"
					style="border: 1rpx solid #ddd; padding-left: 125rpx;">
					<text class="c999">{{textAppearance}}</text>
					<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
				</view>
				<view class="mr10">
					<u-select mode="single-column" title="颜值" :safe-area-inset-bottom="true"
						@confirm="confirmAppearance" v-model="showAppearance" :default-value="valueAppearance" :list="appearanceList">
					</u-select>
				</view>
			</view>
		</view>
		<!-- #ifdef MP-WEIXIN || APP-PLUS || H5 -->
		<view class="mb24 rowjbic" v-if="!showDisabled">
			<text class="fs32 fwb ">问答设置</text>
			<view class="rowic">
				<view @click="toQuestion" class="w450 h88 br44 fs28 pr20 rowjbic"
					style="border: 1rpx solid #ddd; padding-left: 125rpx;">
					<text class="c999">{{quesStatus}}</text>
					<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
				</view>
				<view class="mr10">
				</view>
			</view>
		</view>
		<!-- #endif -->
		<view class="mb40 rowjbic">
			<text class="fs32 fwb">自我介绍</text>
			<view class="rowic" style="position: relative;">
				<view class="w450 h176 br44 fs28"
					style="border: 1rpx solid #ddd;">
					<u-input :custom-style="inputAreaStyle"
						v-model="textAboutMe" 
						:disabled="showDisabled"
						type="textarea" 
						maxlength="80"
						height="176"
						:auto-height="false"
						@input="confirmAboutMe"
						@click="showTips"
					 />
					<!-- <text class="c999">{{textAboutMe}}</text> -->
				</view>
				<view class="fs24 u-line-1" v-if="msgTips" 
					style="position: absolute;bottom: -36rpx;right: 0;color: #FA3534;"
				>{{ msgTips }}</view>
			</view>
		</view>
		<view class="mb24 rowjbic">
			<view>
				<text style="color: #FA3534;">*</text>
				<text class="fs32 fwb">联系方式</text>
			</view>
			<input type="text" class="w440 h88 br44 fs28 mr20" :disabled="showDisabled" @input="changePhone"
				style="border: 1rpx solid #ddd; padding-left: 125rpx;" placeholder="输入自己的联系方式"
				v-model="phone">
		</view>
		<view class="mb24 rowjbic" style="display: flex;" v-if="!showDisabled">
			<view>
				<text style="color: #FA3534;">*</text>
				<text class="fs32 fwb">验证码</text>
			</view>
			<input type="text" class="w440 h88 br44 fs28 mr20 ml70"
				style="border: 1rpx solid #ddd; padding-left: 30rpx;flex: 1;" placeholder="验证码"
				v-model="smsCode" @input="changeSmsCode">
			<view class="fs30" style="color: #AD25FC;" @tap="getCode">{{tips}}</view>
			<u-verification-code :seconds="seconds" ref="uCode" @change="codeChange"></u-verification-code>
		</view>
		
	</view>
</template>

<script>
import { supplierEnabled } from '@/utils/runtime.js'
	import {
		PublishPersonalInformation, MateSelection, ConditionsHaveBeenAdded, QueryMyInformation
	} from '@/api/publishdata.js'
	import { sendSms } from '@/api/recharge.js'
	import { getMyQuestionList } from '@/api/question.js'
	export default {
		props: ['isDisabled','myinfoTips'],
		data() {
			return {
				inputAreaStyle:{
					width: '450rpx',
					height: '174rpx',
					borderRadius: '44rpx',
					padding: '10rpx 20rpx',
					boxSizing: 'border-box',
					backgroundColor: 'transparent'
				},
				msgTips: uni.getStorageSync('myinfoTips') || '',
				showDisabled: false,
				showPosition: false,
				showSex: false,
				showAge: false,
				showStar: false,
				showHeight: false,
				showShengx: false,
				showAppearance: false,
				textPosition: '',
				textSex: '',
				textAge: '',
				textStar: '',
				textHeight: '',
				textShengx: '',
				textAppearance: '',
				textAboutMe: '',
				defaultRegion: [],//选中地址
				valueSex: [],//选中性别
				valueAppearance: [],//选中颜值分数
				sexList: [
					// { value: 0, label: '未知' },
					{ value: 1, label: '男' },
					{ value: 2, label: '女' }
				],
				ageList: [],
				starList: [
					{ value: 1, label: '水瓶座' },
					{ value: 2, label: '双鱼座' },
					{ value: 3, label: '白羊座' },
					{ value: 4, label: '金牛座' },
					{ value: 5, label: '双子座' },
					{ value: 6, label: '巨蟹座' },
					{ value: 7, label: '狮子座' },
					{ value: 8, label: '处女座' },
					{ value: 9, label: '天秤座' },
					{ value: 10, label: '天蝎座' },
					{ value: 11, label: '射手座' },
					{ value: 12, label: '摩羯座' }
				],
				heightList: [],
				shengxList: [
					{ value: 1, label: '子鼠' },
					{ value: 2, label: '丑牛' },
					{ value: 3, label: '寅虎' },
					{ value: 4, label: '卯兔' },
					{ value: 5, label: '辰龙' },
					{ value: 6, label: '巳蛇' },
					{ value: 7, label: '午马' },
					{ value: 8, label: '未羊' },
					{ value: 9, label: '申猴' },
					{ value: 10, label: '酉鸡' },
					{ value: 11, label: '戌狗' },
					{ value: 12, label: '亥猪' }
				],
				appearanceList: [],
				phone: '',
				smsCode: '',
				seconds: 60,
				tips: supplierEnabled('sms') ? '获取验证码' : '短信暂未启用',
				quesStatus: '',//问卷状态
				isQues: false//未设置答题
			};
		},
		watch:{
			isDisabled:{
				handler(newVal,oldVal){
					this.showDisabled = newVal
				},
				immediate: true,
				deep: true
			},
			myinfoTips:{
				handler(newVal,oldVal){
					this.msgTips = newVal
				},
				deep: true
			}
		},
		created() {
			this.init()
		},
		methods: {
			init(){
				this.setHeightList()
				this.setAgeList()
				this.setAppearanceList()
				this.getQuesList()
				let userInfo = uni.getStorageSync('userinfo')
				if(userInfo){//拿缓存数据
					let info = JSON.parse(userInfo)
					const { phone, city, sex, age, faceScore, constellation, height, zodiac, aboutMe } = info
					this.textAboutMe = aboutMe ? aboutMe : ''
					this.phone = phone ? phone : ''
					this.textPosition = city ? city : ''
					this.textAge = age ? age : ''
					this.textAppearance = faceScore ? faceScore+'分' : ''
					this.textShengx = zodiac ? zodiac : ''
					this.textHeight = height ? height : ''
					this.textStar = constellation ? constellation : ''
					this.initValue(city,sex,faceScore)
					this.submit()
				}else{
					this.getUserInfo()
				}
			},
			//0已保存(草稿) 1待审核 2审核通过 3拒绝
			formatPaperStatus(val){
				switch(val){
					case 0:
						return '已保存';
						break;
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
						return '未设置';
						break;
				}
			},
			getQuesList(){
				getMyQuestionList().then((res) => {
					this.quesStatus = this.formatPaperStatus(res.data.status)
					// if(res.data.qaQuestionListReplies && res.data.qaQuestionListReplies.length > 0){
					// 	this.isQues = true
					// }else{
					// 	this.isQues = false
					// }
				}).catch(()=>{})
			},
			getUserInfo(){
				QueryMyInformation().then((res) => {
					if (res.data&&res.data.userinfo) {
						const { phone } = res.data.user
						const { city, sex, age, faceScore, constellation, height, zodiac, aboutMe } = res.data.userinfo
						// let args = Object.assign({},res.data.userinfo)
						if(res.data.userinfo.phone){
							this.phone = res.data.userinfo.phone
						}else{
							this.phone = phone
							// args.phone = phone
						}
						// uni.setStorageSync("userinfo", JSON.stringify(args))
						// this.phone = phone ? phone : ''
						this.textAboutMe = aboutMe ? aboutMe : ''
						this.textPosition = city ? city : ''
						this.textAge = age ? age : ''
						this.textAppearance = faceScore ? faceScore+'分' : ''
						this.textShengx = zodiac ? zodiac : ''
						this.textHeight = height ? height : ''
						this.textStar = constellation ? constellation : ''
						this.initValue(city,sex,faceScore)
						this.submit()
					}
				}).catch(()=>{})
			},
			initValue(city,sex,score){
				if(city && city.indexOf('-') > -1){
					this.defaultRegion = city.split('-')
				}else{
					this.defaultRegion = []
				}
				this.valueAppearance = score ? [score-1] : []
				switch(sex){
					case '0':
						this.textSex = '未知'
						this.valueSex = [0]
						break
					case '1':
						this.textSex = '男'
						this.valueSex = [1]
						break
					case '2':
						this.textSex = '女'
						this.valueSex = [2]
						break
					default:
						this.textSex = '不限'
						this.valueSex = []
						break
				}
			},
			setHeightList(){
				this.heightList = []
				for (let i = 1; i <= 58; i++) {
					this.heightList.push({
						value: i,
						label: i + 142
					})
				}
			},
			setAgeList(){
				this.ageList = []
				for (let p = 0; p <= 82; p++) {
					this.ageList.push({
						value: p,
						label: p + 18
					})
				}
			},
			setAppearanceList(){
				this.appearanceList = []
				for (let i = 1; i <= 10; i++) {
					this.appearanceList.push({
						value: i,
						label: i + '分'
					})
				}
			},
			//根据显示值获取默认渲染值
			formatDefault(labelName,labelValue){
				let value = [],that = this;
				if(labelValue){
					switch(labelName){
						case 'age':
							value = that.formatValue(that.ageList,labelValue)
							break
						case 'star':
							value = that.formatValue(that.starList,labelValue)
							break
						case 'height':
							value = that.formatValue(that.heightList,labelValue)
							break
						case 'shengx':
							value = that.formatValue(that.shengxList,labelValue)
							break
					}
				}
				return value
			},
			formatValue(arr,val){
				let value = []
				if(arr){
					arr.forEach((item,index) => {
						if(item.label == val){
							value = [index]
						}
					})
				}
				return value
			},
			submit(){
				let score = Number(this.valueAppearance.toString()) + 1
				let args = {
					"city": this.textPosition,
					"sex": this.valueSex.toString(),
					"age": this.textAge,
					"constellation": this.textStar,
					"height": this.textHeight,
					"zodiac": this.textShengx,
					"faceScore": score,
					"phone": this.phone,
					"smsCode": this.smsCode,
					"aboutMe": this.textAboutMe,
					"userStatus": 1//1开放
				}
				this.$emit('editParams',args)
			},
			// 城市
			showPositionFunc(){
				if(!this.showDisabled){
					this.showPosition = true
				}else{
					this.showTips()
				}
			},
			confirmPosition(e){
				this.textPosition = e.province.label+'-'+e.city.label
				this.defaultRegion = [e.province.label,e.city.label]
				this.submit()
			},
			// 性别
			showSexFunc(){
				if(!this.showDisabled){
					this.showSex = true
				}else{
					this.showTips()
				}
			},
			confirmSex(e){
				this.textSex = e[0].label
				this.valueSex = [e[0].value]
				this.submit()
			},
			// 年龄
			showAgeFunc(){
				if(!this.showDisabled){
					this.showAge = true
				}else{
					this.showTips()
				}
			},
			confirmAge(e){
				this.textAge = e[0].label
				this.submit()
			},
			// 星座
			showStarFunc(){
				if(!this.showDisabled){
					this.showStar = true
				}else{
					this.showTips()
				}
			},
			confirmStar(e){
				this.textStar = e[0].label
				this.submit()
			},
			// 身高
			showHeightFunc(){
				if(!this.showDisabled){
					this.showHeight = true
				}else{
					this.showTips()
				}
			},
			confirmHeight(e){
				this.textHeight = e[0].label
				this.submit()
			},
			// 生肖
			showShengxFunc(){
				if(!this.showDisabled){
					this.showShengx = true
				}else{
					this.showTips()
				}
			},
			confirmShengx(e){
				this.textShengx = e[0].label
				this.submit()
			},
			// 自评
			showAppearanceFunc(){
				if(!this.showDisabled){
					this.showAppearance = true
				}else{
					this.showTips()
				}
			},
			confirmAppearance(e){
				this.textAppearance = e[0].label
				let value = e[0].value
				let index = parseInt(value) - 1
				this.valueAppearance = [index]
				this.submit()
			},
			confirmAboutMe(e){
				this.textAboutMe = e
				this.submit()
			},
			changePhone(e){
				this.phone = e.detail.value
				this.submit()
			},
			changeSmsCode(e){
				this.smsCode = e.detail.value
				this.submit()
			},
			codeChange(text) {
				this.tips = text;
			},
			getCode() {
                if (!supplierEnabled('sms')) { this.$u.toast('短信服务暂未启用'); return }
				if (this.$refs.uCode.canGetCode) {
					if (!this.$tools.isPhone(this.phone)) {
						return false
					}
					this.sendCode();
				} else {
					this.$u.toast('倒计时结束后再发送');
				}
			},
			sendCode(){
                if (!supplierEnabled('sms')) { this.$u.toast('短信服务暂未启用'); return }
				uni.showLoading({
					title: '正在获取验证码'
				})
				// type短信类型 1登录 2发布信息 3提现绑定
				sendSms({ mobile: this.phone, type: 2 }).then((res) => {
					uni.hideLoading();
					this.$u.toast('验证码已发送');
					this.$refs.uCode.start();
				}).catch(()=>{})
			},
			// 去问答设置
			toQuestion(){
				uni.navigateTo({
					url: '/pagesOnw/question/index'
				})
			},
			showTips(){
				if(this.showDisabled){
					this.$u.toast('已发布内容不可编辑，需撤回后操作');
				}
			}
		}
	}
</script>

<style>

</style>
