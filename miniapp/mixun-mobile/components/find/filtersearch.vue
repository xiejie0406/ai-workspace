<template>
	<!-- 高级搜索条件 -->
	<view class="searchBox" @click="addFilters">
		<input :value="searchContent" disabled placeholder="高级搜索" />
	</view>
	<!-- <view class="pb40">
		<view class="fs39 fwb mt61 mb24 w-100 rowjcic">
			<text>选择条件</text>
		</view>
		<view class="rowic pl20 pr20 warp">
			<template v-if="queryParams.length > 0">
				<view class="screen" v-for="(item,index) in queryParams" :key="index">{{item.value}}</view>
			</template>
			<template v-else>
				<view class="screen">不限</view>
			</template>
			<view class="" @click="addFilters" style="margin: 0 20rpx 20rpx 0;font-size: 0;">
				<image src="/static/image/index/tianjia.png" mode="" class="w106 h66"></image>
			</view>
			<view class="screen" v-if="queryParams.length > 0" @click="emptyFilters">
				清空
			</view>
		</view>
	</view> -->
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import {
		ConditionsHaveBeenAdded,
		MateSelection
	} from '@/api/publishdata.js'
	export default {
		props: ['clickNum'],
		data() {
			return {
				searchContent: '',
				queryParams: []
			};
		},
		created() {
			// this.emptyFilters()
		},
		computed:{
			...mapGetters(['isDark'])
		},
		watch:{
			clickNum:{
				handler(newVal,oldVal){
					this.getFilters()
				},
				immediate: true,
				deep: true
			},
			// isDark: {
			// 	handler(newVal,oldValue){
			// 		if(newVal){
			// 			this.$tools.setThemeStyle(newVal)
			// 		}
			// 	},
			// 	deep: true,
			// 	immediate: true
			// }
		},
		methods:{
			getFilters(){
				let params = uni.getStorageSync('filterparams')
				// ConditionsHaveBeenAdded().then(res => {
					this.queryParams = []
					if(!params){
						let querys = this.formatParams(this.queryParams)
						this.$emit('querys',querys)
						return false
					}
					const { age,city,constellation,height,sex,zodiac } = JSON.parse(params)
					if(age){
						this.queryParams.push({ label:'age', value:age })
					}
					if(city){
						this.queryParams.push({ label:'city', value:city })
					}
					if(constellation){
						this.queryParams.push({ label:'constellation', value:constellation })
					}
					if(height){
						this.queryParams.push({ label:'height', value:height })
					}
					if(sex){
						let val = sex == 1 ? '男' : '女'
						this.queryParams.push({ label:'sex', value:val })
					}
					if(zodiac){
						this.queryParams.push({ label:'zodiac', value:zodiac })
					}
					let querys = this.formatParams(this.queryParams)
					this.$emit('querys',querys)
				// }).catch(() => {})
			},
			formatParams(){
				let args = {},arr = [];
				this.queryParams.forEach((item,index) => {
					arr.push(item.value)
					if(item.label == 'sex'){
						let val = 0
						if(item.value == '男'){
							val = 1
						}else if(item.value == '女'){
							val = 2
						}
						args[item.label] = val
					}else{
						args[item.label] = item.value
					}
				})
				this.searchContent = arr.join(',')
				return args
			},
			addFilters(){
				uni.navigateTo({
					url: '/pagesOnw/choice/choice'
				})
			},
			emptyFilters(){
				let _this = this
				uni.removeStorage({
					key: 'filterparams',
					success: function (res) {
						_this.getFilters()
					}
				});
				// MateSelection({
				// 	"city":'',
				// 	"sex": '',
				// 	"age": '',
				// 	"constellation": '',
				// 	"height": '',
				// 	"zodiac": '',
				// }).then(res=>{
				// 	this.getFilters()
				// }).catch(() => {})
			}
		}
	}
</script>

<style lang="scss" scoped>
.screen {
	/* width: 150rpx; */
	height: 66rpx;
	background: rgba(255, 223, 67, 0.1);
	border-radius: 33rpx;
	opacity: 1;
	border: 1rpx solid #FFDF43;
	display: flex;
	align-items: center;
	justify-content: center;

	font-size: 26rpx;
	font-family: PingFang SC-Regular, PingFang SC;
	font-weight: 400;
	color: #000000;
	padding-left: 46rpx;
	padding-right: 46rpx;
	margin-right: 20rpx;
	margin-bottom: 20rpx;
}
.dark{
	.searchBox{
		input{
			border: 2rpx solid #898587;
			background: rgba(0,0,0,0.5);color: #d2d2d2;
		}
	}
}
</style>
