<template>
	<view>
		<view class="mb24 rowjbic">
			<text class="fs32 fwb">城市</text>
			<view class="rowic">
				<view @click="showPositionFunc" class="w450 h88 br44 fs28 pr20 rowjbic"
					style="border: 1rpx solid #ddd; padding-left: 125rpx;">
					<text class="c999" >{{textPosition||'请选择'}}</text>
					<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
				</view>
				<view class="mr10">
					<u-picker mode="region" 
						v-model="showPosition" 
						:isNolimit="true"
						:default-region="defaultRegion" 
						@confirm="confirmPosition"></u-picker>
				</view>
			</view>
		</view>
		<view class="mb24 rowjbic">
			<text class="fs32 fwb">性别</text>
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
			<text class="fs32 fwb">年龄</text>
			<view class="rowic">
				<view @click="showAgeFunc" class="w450 h88 br44 fs28 pr20 rowjbic"
					style="border: 1rpx solid #ddd; padding-left: 125rpx;">
					<text class="c999">{{textAge}}</text>
					<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
				</view>
				<view class="mr10">
					<u-select mode="mutil-column" title="年龄" :safe-area-inset-bottom="true"
						@confirm="confirmAge" 
						v-model="showAge" 
						:default-value="formatDefault('age',textAge)"
						:list="ageList">
					</u-select>
				</view>
			</view>
		</view>
		<view>
			<xingz :vals="textStar" :isDisabled="showDisabled" @confirmAAA="confirmStar" />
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
					<u-select mode="mutil-column" title="身高" :safe-area-inset-bottom="true"
						@confirm="confirmHeight" 
						v-model="showHeight"
						:default-value="formatDefault('height',textHeight)" 
						:list="heightList"></u-select>
				</view>
			</view>
		</view>
		<view>
			<shengx :vals="textShengx" :isDisabled="showDisabled" @confirmABC="confirmShengx" />
		</view>
	</view>
</template>

<script>
	import xingz from '@/components/selected/xingz.vue'
	import shengx from '@/components/selected/shengx.vue'
	import {
		ConditionsHaveBeenAdded
	} from '@/api/publishdata.js'
	export default {
		props: ['isDisabled'],
		components: { xingz, shengx },
		data() {
			return {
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
				defaultRegion: [],//选中地址
				valueSex: [],//选中性别
				sexList: [
					// { value: 0, label: '未知' },
					{ value: 1, label: '男' },
					{ value: 2, label: '女' }
				],
				ageList: [],
				heightList: [],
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
		},
		created() {
			this.init()
		},
		methods: {
			init(){
				this.setHeightList()
				this.setAgeList()
				let likeInfo = uni.getStorageSync('likeinfo')
				if(likeInfo){//拿缓存数据
					let info = JSON.parse(likeInfo)
					const { city, sex, age, constellation, height, zodiac } = info
					this.textPosition = city ? city : ''
					this.textAge = age ? age : ''
					this.textShengx = zodiac ? zodiac : ''
					this.textHeight = height ? height : ''
					this.textStar = constellation ? constellation : ''
					this.initValue(city,sex)
					this.submit()
				}else{
					this.getUserInfo()
				}
			},
			getUserInfo(){
				ConditionsHaveBeenAdded().then((res) => {
					if (res.data) {
						const { city, sex, age, constellation, height, zodiac } = res.data
						// uni.setStorageSync("likeinfo", JSON.stringify(res.data))
						this.textPosition = city ? city : ''
						this.textAge = age ? age : ''
						this.textShengx = zodiac ? zodiac : ''
						this.textHeight = height ? height : ''
						this.textStar = constellation ? constellation : ''
						this.initValue(city,sex)
						this.submit()
					}
				}).catch(()=>{})
			},
			initValue(city,sex){
				if(city && city.indexOf('-') > -1){
					this.defaultRegion = city.split('-')
				}else{
					this.defaultRegion = []
				}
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
				this.heightList = [[],[]]
				for (let a = 0; a <= 58; a++) {
					this.heightList[0].push({
						value: a,
						label: a == 0 ? '不限' : a + 140
					})
					this.heightList[1].push({
						value: a,
						label: a == 0 ? '不限' : a + 141
					})
				}
			},
			setAgeList(){
				this.ageList = [[],[]]
				for (let b = 0; b <= 82; b++) {
					this.ageList[0].push({
						value: b,
						label: b == 0 ? '不限' : b + 17
					})
					this.ageList[1].push({
						value: b,
						label: b == 0 ? '不限' : b + 18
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
						case 'height':
							value = that.formatValue(that.heightList,labelValue)
							break
					}
				}
				return value
			},
			formatValue(arr,val){
				let value = [],begin = 0,end = 0;
				if(arr && val.indexOf('-') > -1){
					let valArr = val.split('-')
					arr[0].forEach((item,index) => {
						if(item.label == valArr[0]){
							begin = index
						}
					})
					arr[1].forEach((item,index) => {
						if(item.label == valArr[1]){
							end = index
						}
					})
				}
				value = [begin,end]
				return value
			},
			submit(){
				let args = {
					"city": this.textPosition,
					"sex": this.valueSex.toString(),
					"age": this.textAge,
					"constellation": this.textStar,
					"height": this.textHeight,
					"zodiac": this.textShengx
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
				let arr = []
				e.map((item) => {
					arr.push(item.label)
				})
				this.textAge = arr.join('-')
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
				let arr = []
				e.map((item) => {
					arr.push(item.label)
				})
				this.textHeight = arr.join('-')
				this.submit()
			},
			// 星座
			confirmStar(e){
				this.textStar = e
				this.submit()
			},
			// 生肖
			confirmShengx(e){
				this.textShengx = e
				this.submit()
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
