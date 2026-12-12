<template>
	<view>
		<u-navbar :border-bottom="false" :is-back="false">
		</u-navbar>
		<view class="pl30 pr30 mb28 rowjbic">
			<text class="fs32 fwb">已选择条件</text>
			<text class="fs47" style="color: #DBDBDB;" @click="fanhui"> > </text>
		</view>
		<view class="rowa pl20 pr20 warp">
			<!-- 	<view class="screen mr20 ml10 mb20" v-for="(item,index) in screen" :key="index" v-show="index == 0">
				{{item}}
			</view>
			<view class="screen mr20 ml10 mb20" v-for="(item,index) in screen" :key="index" v-show="index == 1">
				{{item}}
			</view> -->
			<view class="screen mr20 ml10 mb20" v-if="item != ''" v-for="(item,index) in screen" :key="index">
				<!-- <view class=""  v-show="item != ''"> -->
				{{item}}
				<!-- </view> -->
			</view>
			<!-- <view class="screen mr20 ml10 mb20" v-for="(item,index) in screen" :key="index" v-show="index == 1">
				{{item}}
			</view> -->
			<!-- <view class="mb72" @click="opentis">
				<image src="../../static/image/index/tianjia.png" mode="" class="w106 h66"></image>
			</view> -->
		</view>
		<view class="pl30">
			<view class="fs32 fwb">
				选择条件
			</view>
			<view class="p72 pr30 ">

				<view class="rowjbic mb34">
					<text>年龄</text>
					<view class="">
						<view class="rowic">
							<text @click="oapenB(0)" class="c999">{{resultB}}</text>
							<view class="mr10">
								<u-select mode="mutil-column" :safe-area-inset-bottom="true" @confirm="confirmB"
									v-model="showB" :list="listB">
								</u-select>
							</view>
							<text class="fwb c000 fs36"> > </text>
						</view>
					</view>
				</view>

				<view>
					<xingz :vals="result" :stype="true" @confirmAAA="confirm" />
					<!-- <text>星座</text>
					<view class="rowic">
						<text @click="oapen(1)" class="c999">{{result}}</text>
						<view class="mr10">
							<u-select mode="single-column" title="星座" :safe-area-inset-bottom="true" @confirm="confirm"
								v-model="show" :list="list"></u-select>
						</view>
						<text class="fwb c000 fs24"> > </text>
					</view> -->
				</view>
				<view class="rowjbic mb34">
					<text>身高</text>
					<view class="rowic">
						<text @click="oapenP(2)" class="c999">{{resultP}}</text>
						<view class="mr10">
							<u-select mode="mutil-column" title="身高" :safe-area-inset-bottom="true" @confirm="confirmP"
								value-name="id" v-model="showP" :list="listP"></u-select>
						</view>
						<text class="fwb c000 fs36"> > </text>
					</view>
				</view>
				<view class="rowjbic mb34">
					<text>位置</text>
					<view class="rowic">
						<text @click="positionB(3)" class="c999">{{position}}</text>
						<view class="mr10">
							<u-picker v-model="positionA" mode="region" @confirm="changke"></u-picker>
						</view>
						<text class="fwb c000 fs36"> > </text>
					</view>
				</view>
				<view>
					<shengx :vals="resultA" :stype="true" @confirmABC="confirmA" />
					<!-- <text>生肖</text>
					<view class="rowic">
						<text @click="oapenA(4)" class="c999">{{resultA}}</text>
						<view class="mr10">
							<u-select mode="single-column" title="生肖" :safe-area-inset-bottom="true" @confirm="confirmA"
								v-model="showA" :list="listA"></u-select>
						</view>
						<text class="fwb c000 fs24"> > </text>
					</view> -->
				</view>
				<view class="rowjbic mb34">
					<text>性别</text>
					<view class="rowic">
						<text @click="oapenBA(5)" class="c999">{{resultBA}}</text>
						<view class="mr10">
							<u-select mode="single-column" title="性别" :safe-area-inset-bottom="true"
								@confirm="confirmBA" v-model="showBA" :list="listBA"></u-select>
						</view>
						<text class="fwb c000 fs36"> > </text>
					</view>
				</view>
			</view>
		</view>
		<view :class=" Maen == true ? 'name' : 'Namead'" @click="Select(screen)">
			选好了
		</view>
		<view class="name clear" @click="clear">
			清空
		</view>
	</view>
</template>

<script>
	import {
		MateSelection,ConditionsHaveBeenAdded
	} from '@/api/publishdata.js'
	// import {
	// 	MateSelection
	// } from '@/api/PublishPersonalInformation.js'
	import xingz from '@/components/selected/xingz.vue'
	import shengx from '@/components/selected/shengx.vue'
	export default {
		components:{ xingz, shengx },
		data() {
			return {
				Poad: [],
				index: '',
				Maen: true,
				// 性别
				resultBA: '请选择',
				showBA: false,
				listBA: [{
						value: 0,
						label: '未知'
					}, {
						value: 1,
						label: '男'
					},
					{
						value: 2,
						label: '女'
					}
				],
				// 身高
				showP: false,
				resultP: '请选择',
				listP: [
					[{
							value: 0,
							label: '不限'
						},

					],
					[{
							value: 0,
							label: '不限'
						},

					]
				],
				// 位置
				position: '请选择',
				positionA: false,
				// 
				screen: ['','','','','',''],
				// 星座
				result: '请选择',
				show: false,
				list: [{
						value: 1,
						label: '不限'
					},
					{
						value: 2,
						label: '水瓶座'
					},
					{
						value: 3,
						label: '双鱼座'
					},
					{
						value: 4,
						label: '白羊座'
					},
					{
						value: 5,
						label: '金牛座'
					},
					{
						value: 6,
						label: '双子座'
					},
					{
						value: 7,
						label: '巨蟹座'
					},
					{
						value: 8,
						label: '狮子座'
					},
					{
						value: 9,
						label: '处女座'
					},
					{
						value: 10,
						label: '天秤座'
					},
					{
						value: 11,
						label: '天蝎座'
					},
					{
						value: 12,
						label: '射手座'
					},
					{
						value: 13,
						label: '摩羯座'
					},
				],

				// 生肖
				showA: false,
				resultA: '请选择',
				listA: [{
						value: 1,
						label: '不限'
					}, {
						value: 2,
						label: '子鼠'
					},
					{
						value: 3,
						label: '丑牛'
					},
					{
						value: 4,
						label: '寅虎'
					},
					{
						value: 5,
						label: '卯兔'
					},
					{
						value: 6,
						label: '辰龙'
					},
					{
						value: 7,
						label: '巳蛇'
					},
					{
						value: 8,
						label: '午马'
					},
					{
						value: 9,
						label: '未羊'
					},
					{
						value: 10,
						label: '申猴'
					},
					{
						value: 11,
						label: '酉鸡'
					},
					{
						value: 12,
						label: '戌狗'
					},
					{
						value: 13,
						label: '亥猪'
					},
				],
				// 年龄
				resultB: '请选择',
				showB: false,
				listB: [
					[{
							value: 0,
							label: '不限'
						},

					],
					[{
							value: 0,
							label: '不限'
						},

					],
				]
			}
		},
		methods: {
			// 返回
			fanhui() {
				uni.navigateBack(1)
			},
			clear(){
				uni.removeStorage({
					key: 'filterparams',
					success: function (res) {
						setTimeout(() => {
							let pages = getCurrentPages() 
							let prevPage = pages[pages.length -2] 
							prevPage.$vm.getValue(true) 
							uni.navigateBack({
								delta: 1 // 返回的页面数
							})
							// uni.navigateBack(1)
						}, 1000)
					}
				});
			},
			// 选好了
			Select() {
				if (this.result == '请选择' && this.position == '请选择' && this.resultB == '请选择' && this.resultP == '请选择' && this.resultA == '请选择' && this.resultBA == '请选择') {
					uni.showToast({
						title:'至少选择一项',
						icon:'none'
					})
					return
				}
				if (this.result == '请选择' || this.result == '不限') {
					this.result = ''
				}
				if (this.position == '请选择' || this.position == '不限不限') {
					this.position = ''
				}
				if (this.resultB == '请选择' || this.resultB == '不限-不限') {
					this.resultB = ''
				}
				if (this.resultP == '请选择' || this.resultP == '不限-不限') {
					this.resultP = ''
				}
				if (this.resultA == '请选择' || this.resultA == '不限') {
					this.resultA = ''
				}
				if (this.resultBA == '请选择' || this.resultBA == '不限') {
					this.resultBA = ''
				}
				if (this.resultBA == '男') {
					this.resultBA = 1
				}
				if (this.resultBA == '女') {
					this.resultBA = 2
				}
				if (this.resultP == '') {
					uni.removeStorage({
						key: 'minhight'
					})
					uni.removeStorage({
						key: 'maxhight'
					})
				}
				if (this.resultB == '') {
					uni.removeStorage({
						key: 'minage'
					})
					uni.removeStorage({
						key: 'maxage'
					})
				}
				// let openid = uni.getStorageSync('openid')
				let args = {
					"city": this.position,
					"age": this.resultB,
					"constellation": this.result,
					"height": this.resultP,
					"zodiac": this.resultA,
					"sex": this.resultBA
				}
				uni.setStorage({
					key: 'filterparams',
					data: JSON.stringify(args),
					success: function () {
						setTimeout(() => {
							let pages = getCurrentPages() 
							let prevPage = pages[pages.length -2] 
							prevPage.$vm.getValue(true) 
							uni.navigateBack({
								delta: 1 // 返回的页面数
							})
							// uni.navigateBack(1)
						}, 2000)
					}
				});
				// MateSelection().then(rs => {
				// 	console.log(rs)
				// 	setTimeout(() => {
				// 		let pages = getCurrentPages() 
				// 		let prevPage = pages[pages.length -2] 
				// 		prevPage.$vm.getValue(true) 
				// 		uni.navigateBack({
				// 			delta: 1 // 返回的页面数
				// 		})
				// 		// uni.navigateBack(1)
				// 	}, 2000)
				// 	uni.showToast({
				// 		title: '修改成功',
				// 		icon: 'none'
				// 	})
				// })

			},
			getHaved(){
				let params = uni.getStorageSync('filterparams')
				// ConditionsHaveBeenAdded().then((res) => {
					// console.log(res)
					if(!params){return false}
					const { age, city, constellation, height, sex, zodiac } = JSON.parse(params)
					this.screen[0] = age
					this.screen[1] = constellation
					this.screen[2] = height
					this.screen[3] = city
					this.screen[4] = zodiac
					this.screen[5] = sex
					
					this.resultB = age ? age : '请选择'
					this.result = constellation ? constellation : '请选择'
					this.resultP = height ? height : '请选择'
					this.position = city ? city : '请选择'
					this.resultA = zodiac ? zodiac : '请选择'
					if(sex){
						this.screen[5] = this.resultBA = sex == 1 ? '男' : '女'
					}else{
						this.resultBA = '请选择'
					}
				// })
			},
			// 性别
			oapenBA(e) {
				this.showBA = true
				this.index = e
			},
			confirmBA(e) {
				// console.log(e)
				this.resultBA = ''
				this.resultBA = e[0].label
				// this.resultB = e[0].label
				// e.map((val, index) => {
				// 	// this.result += this.result == '' ? val.label : '-' + val.label;
				// 	let resultB = val.label
				// 	this.resultB += resultB;
				// })
				// this.screen.push(this.resultB.slice(0,3))
				this.screen[this.index] = this.resultBA
				this.Maen = false
				// this.screen.splice(0,1,this.resultB.slice(0,3))


			},

			// 年龄
			oapenB(e) {
				this.showB = true
				this.index = e
			},
			confirmB(e) {
				if (e[0].label == undefined) {

					e[0].label = 0
				} else if (e[1].label == undefined) {

					e[1].label = 101
				}
				this.resultB = ''
				this.resultB = e[0].label + '-' + e[1].label
				uni.setStorageSync('minage', e[0].label)
				uni.setStorageSync('maxage', e[1].label)
				this.screen[this.index] = this.resultB
				this.Maen = false
			},
			// 十二星座
			oapen(e) {
				this.show = true
				this.index = e
			},
			confirm(e) {
				this.index = 1
				this.result = e //点击选择的
				// this.result = e[0].label
				this.screen[this.index] = this.result
				
				this.Maen = false

				// console.log(this.screen)
			},
			// 身高
			oapenP(e) {
				this.showP = true
				this.index = e
			},
			confirmP(e) {

				if (e[0].label == undefined) {

					e[0].label = 141
				} else if (e[1].label == undefined) {

					e[1].label = 200
				}
				// console.log(e)
				this.resultP = ''

				this.resultP = e[0].label + '-' + e[1].label
				uni.setStorageSync('minhight', e[0].label)
				uni.setStorageSync('maxhight', e[1].label)
				this.screen[this.index] = this.resultP
				this.Maen = false
				// console.log(this.screen)
			},
			// 位置
			positionB(e) {
				this.positionA = true
				this.index = e
			},
			changke(e) {
				// console.log(e)
				this.position = ''
				this.position = e.province.label + e.city.label

				// this.screen.push(this.position)
				this.screen[this.index] = this.position
				this.Maen = false
				// this.screen.splice(0,2,this.position)
				// console.log(this.screen)
			},


			// 生肖
			oapenA(e) {
				this.showA = true //打开选择
				// console.log(e)
				// this.resultA = ''
				// this.screen[3] = e
				this.index = e
			},
			confirmA(e) {
				// console.log(e)
				this.index = 4
				this.resultA = e //点击选择的生肖时让默认显示的字为空
				// console.log(this.resultA)
				// this.resultA = e[0].label
				
				this.screen[this.index] = this.resultA
				this.Maen = false
				// console.log(this.screen)
			},

		},
		onLoad() {
			this.getHaved()
			for (let a = 0; a <= 58; a++) {
				// console.log(i);
				this.listP[0].push({
					value: a + 1,
					label: a + 141
				})
				this.listP[1].push({
					value: a + 2,
					label: a + 142
				})
			}
			// 择偶年龄
			for (let b = 0; b <= 82; b++) {
				// console.log(i);
				this.listB[0].push({
					value: b + 1,
					label: b + 18
				})
				this.listB[1].push({
					value: b + 2,
					label: b + 19
				})
			}
			// for (let i = 0; i <= 58; i++) {
			// 	// console.log(i);
			// 	this.listP[i] = {
			// 		id: i + 1,
			// 		label: i + 142
			// 	}
			// }
			// for (let p = 0; p <= 58; p++) {
			// 	// console.log(p)
			// 	this.listB[p] = {
			// 		value: p + 1,
			// 		label: p + 18
			// 	}
			// }
			// console.log(this.listB)

			// console.log(this.listP);
		}
	}
</script>

<style lang="scss">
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
	}

	.name {
		width: 530rpx;
		height: 98rpx;
		background: #EBEBEB;
		border-radius: 49rpx;
		opacity: 1;
		display: flex;
		align-items: center;
		justify-content: center;

		font-size: 32rpx;
		font-family: PingFang SC-Bold, PingFang SC;
		font-weight: bold;
		color: #999999;
		margin: 200rpx auto 0;
		&.clear{
			background: transparent;
			margin-top: 40rpx;
		}
	}

	.Namead {
		width: 530rpx;
		height: 98rpx;
		background: #FFDF43;
		border-radius: 49rpx;
		opacity: 1;
		display: flex;
		align-items: center;
		justify-content: center;

		font-size: 32rpx;
		font-family: PingFang SC-Bold, PingFang SC;
		font-weight: bold;
		color: #fff;
		margin: 200rpx auto 0;
		&.clear{
			background: transparent;
			margin-top: 40rpx;
		}
	}
</style>
