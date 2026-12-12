<template>
	<view>

		<view class="contena">
			<view class="relative h176">
				<image src="../../static/image/index/beijing6.png" mode="" class="w-100" style="height: 100vh;">
				</image>
				<view class="absolute top106 left30">
					<view class="fixed top106 left30 z-98">
						<image src="../../static/image/index/fh2.png" mode="" class="w36 h36 mr240" @click="fanh">
						</image>
						<text class="fs36 fwb">发布信息</text>
					</view>
					<view class="w702 bcfff br144 mt70 pb20">
						<view class="rowjaic">
							<view :class="lepa == 0 ? 'top-A':'top-B'" @click="dianji(0)">
								<image src="../../static/image/index/biao.png" mode=""
									:class=" lepa == 0 ?'w155 h22':'w0 h0'">
								</image>
								<text>我的条件</text>
							</view>
							<view :class="lepa == 1 ? 'top-A':'top-B'" @click="dianji(1)">
								<image src="../../static/image/index/biao.png" mode=""
									:class=" lepa == 1 ?'w155 h22':'w0 h0'">
								</image>
								<text class="absolute">择友条件</text>
							</view>
						</view>
						<!-- 我的条件 -->
						<view class="pl58 pr26 mt40" v-if="lepa == 0 ">
							<view class="mb24 rowjbic">
								<text class="fs32 fwb">城市</text>
								<view class="rowic">
									<view @click="positionB" class="w450 h88 br44 fs28 pr20 rowjbic"
										style="border: 1rpx solid #ddd; padding-left: 125rpx;">
										<text class="c999" >{{position||'请选择'}}</text>
										
										<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
									</view>
									<view class="mr10">
										<u-picker v-model="positionA" mode="region" :default-region="defaultRegion" @confirm="changke"></u-picker>
									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb">性别</text>
								<view class="rowic">
									<view @click="oapenSex" class="w450 h88 br44 fs28 pr20 rowjbic"
										style="border: 1rpx solid #ddd; padding-left: 125rpx;">
										<text class="c999">{{resultSex}}</text>
										<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
									</view>
									<view class="mr10">
										<u-select mode="single-column" title="性别" :safe-area-inset-bottom="true"
											@confirm="confirmSex" v-model="sexA" :list="sex"></u-select>
									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb">年龄</text>
								<view class="rowic">
									<view @click="oapenB" class="w450 h88 br44 fs28 pr20 rowjbic"
										style="border: 1rpx solid #ddd; padding-left: 125rpx;">
										<text class="c999">{{resultB}}</text>
										<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
									</view>
									<view class="mr10">
										<u-select mode="single-column" title="年龄" :safe-area-inset-bottom="true"
											@confirm="confirmB" v-model="showB" :list="listB">
										</u-select>
									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb ">星座</text>
								<view class="rowic">
									<view @click="oapen" class="w450 h88 br44 fs28 pr20 rowjbic"
										style="border: 1rpx solid #ddd; padding-left: 125rpx;">
										<text class="c999">{{result}}</text>
										<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
									</view>
									<view class="mr10">
										<u-select mode="single-column" title="星座" :safe-area-inset-bottom="true"
											@confirm="confirm" v-model="show" :list="list"></u-select>
									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb ">身高</text>
								<view class="rowic">
									<view @click="oapenP" class="w450 h88 br44 fs28 pr20 rowjbic"
										style="border: 1rpx solid #ddd; padding-left: 125rpx;">
										<text class="c999">{{resultP}}</text>
										<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
									</view>
									<view class="mr10">
										<u-select mode="single-column" title="身高" :safe-area-inset-bottom="true"
											@confirm="confirmP" v-model="showP" :list="listP"></u-select>
									</view>
								</view>
							</view>

							<view class="mb24 rowjbic">
								<text class="fs32 fwb ">生肖</text>
								<view class="rowic">
									<view @click="oapenA" class="w450 h88 br44 fs28 pr20 rowjbic"
										style="border: 1rpx solid #ddd; padding-left: 125rpx;">
										<text class="c999">{{resultA}}</text>
										<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
									</view>
									<view class="mr10">
										<u-select mode="single-column" title="生肖" :safe-area-inset-bottom="true"
											@confirm="confirmA" v-model="showA" :list="listA"></u-select>
									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb">颜值自评</text>
								<view class="rowic">
									<view @click="appearance" class="w450 h88 br44 fs28 pr20 rowjbic"
										style="border: 1rpx solid #ddd; padding-left: 125rpx;">
										<text class="c999">{{appearanceA}}</text>
										<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
									</view>
									<view class="mr10">
										<u-select mode="single-column" title="颜值" :safe-area-inset-bottom="true"
											@confirm="appearanceIent" v-model="appearanceSeven" :list="AppearanceList">
										</u-select>
									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb ">联系方式</text>
								<input type="text" class="w440 h88 br44 fs28 mr20" @input="indexA"
									style="border: 1rpx solid #ddd; padding-left: 125rpx;" placeholder="输入自己的联系方式"
									v-model="phone">
							</view>
							<view class="mb24 rowjbic" style="display: flex;">
								<text class="fs32 fwb ">验证码</text>
								<input type="text" class="w440 h88 br44 fs28 mr20 ml70"
									style="border: 1rpx solid #ddd; padding-left: 30rpx;flex: 1;" placeholder="验证码"
									v-model="smsCode">
								<view class="fs30" style="color: #AD25FC;" @tap="getCode">{{tips}}</view>
								<u-verification-code :seconds="seconds" ref="uCode" @change="codeChange"></u-verification-code>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb ">问答设置</text>
								<view class="rowic">
									<view @click="toQuestion" class="w450 h88 br44 fs28 pr20 rowjbic"
										style="border: 1rpx solid #ddd; padding-left: 125rpx;">
										<text class="c999">{{isQues ? '已设置' : '未设置'}}</text>
										<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
									</view>
									<view class="mr10">
									</view>
								</view>
							</view>
						</view>


						<!-- 择偶 -->
						<view class="pl58 pr26 mt40" v-if="lepa == 1">
							<view class="mb24 rowjbic">
								<text class="fs32 fwb">城市</text>
								<view class="rowic">
									<view @click="positionBA" class="w450 h88 br44 fs28 pr20 rowjbic"
										style="border: 1rpx solid #ddd; padding-left: 125rpx;">
										<text class="c999">{{positionAB||'请选择'}}</text>

										<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
									</view>
									<view class="mr10">
										<u-picker v-model="positionAA" :isNolimit="true" mode="region" :default-region="defaultRegion" @confirm="changkeA"></u-picker>
									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb">性别</text>
								<view class="rowic">
									<view @click="oapenSexA" class="w450 h88 br44 fs28 pr20 rowjbic"
										style="border: 1rpx solid #ddd; padding-left: 125rpx;">
										<text class="c999">{{resultSexA}}</text>
										<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
									</view>
									<view class="mr10">
										<u-select mode="single-column" title="性别" :safe-area-inset-bottom="true"
											@confirm="confirmSexA" v-model="sexAA" :default-value="valueSexA" :list="sex"></u-select>
									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb">年龄</text>
								<view class="rowic">
									<view @click="oapenBA" class="w450 h88 br44 fs28 pr20 rowjbic"
										style="border: 1rpx solid #ddd; padding-left: 125rpx;">
										<text class="c999">{{resultBA}}</text>
										<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
									</view>
									<view class="mr10">
										<u-select mode="mutil-column" title="年龄" :safe-area-inset-bottom="true"
											@confirm="confirmBA" v-model="showBA" :list="listBA">
										</u-select>
									</view>
								</view>
							</view>
							<view>
								<xingz :vals="resultAAA" @confirmAAA="confirmAAA" />
								<!-- <text class="fs32 fwb ">星座</text>
								<view class="rowic">
									<view @click="oapenAA" class="w450 h88 br44 fs28 pr20 rowjbic"
										style="border: 1rpx solid #ddd; padding-left: 125rpx;">
										<text class="c999">{{resultAAA}}</text>
										<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
									</view>
									<view class="mr10">
										<u-select mode="single-column" title="星座" :safe-area-inset-bottom="true"
											@confirm="confirmAAA" v-model="showAQA" :list="listAQA"></u-select>
									</view>
								</view> -->
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb ">身高</text>
								<view class="rowic">
									<view @click="oapenY" class="w450 h88 br44 fs28 pr20 rowjbic"
										style="border: 1rpx solid #ddd; padding-left: 125rpx;">
										<text class="c999">{{resultY}}</text>
										<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
									</view>
									<view class="mr10">
										<u-select mode="mutil-column" title="身高" :safe-area-inset-bottom="true"
											@confirm="confirmY" v-model="showY" :list="listY"></u-select>
									</view>
								</view>
							</view>
							<view>
								<shengx :vals="resultABC" @confirmABC="confirmABC" />
								<!-- <text class="fs32 fwb ">生肖</text>
								<view class="rowic">
									<view @click="oapenABC" class="w450 h88 br44 fs28 pr20 rowjbic"
										style="border: 1rpx solid #ddd; padding-left: 125rpx;">
										<text class="c999">{{resultABC}}</text>
										<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
									</view>
									<view class="mr10">
										<u-select mode="single-column" title="生肖" :safe-area-inset-bottom="true"
											@confirm="confirmABC" v-model="showABC" :list="listABC"></u-select>
									</view>
								</view> -->
							</view>
						</view>
						<view class="maesa">
							<text>您的信息越完善，越容易被别人发现和查看哦</text>
						</view>
						
					</view>
					<view class="mt61">
						<view class="rowjcic">
							<image src="../../static/image/index/no.png" mode="" class="w32 h32" v-if="lena"
								@click="qufan"></image>
							<image src="../../static/image/index/yes.png" mode="" class="w32 h32" v-else @click="qufan">
							</image>
							<text>发布即表示阅读并同意</text><text class="" style="color: #ffd102;" @click="yonghui">《用户协议》</text>
						</view>
						<!-- <view class="Loanda" :class="isQues ? 'noactive' : ''" @click="toQuestion" v-show="lepa == 0">
							<text>问答设置</text>
						</view> -->
						<view class="Loanda" @click="release" v-if="lepa == 0">
							<text>发布我的条件</text>
						</view>
						<view class="Loanda" @click="releaseA" v-else>
							<text>发布择友条件</text>
						</view>
					</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
	import {
		PublishPersonalInformation, MateSelection, ConditionsHaveBeenAdded, QueryMyInformation
	} from '@/api/publishdata.js'
	import { sendSms } from '@/api/recharge.js'
	import { getMyQuestionList } from '@/api/question.js'
	import xingz from '@/components/selected/xingz.vue'
	import shengx from '@/components/selected/shengx.vue'
	// import {
	// 	PublishPersonalInformation,

	// } from '@/api/PublishPersonalInformation.js'
	export default {
		components: { xingz, shengx },
		data() {
			return {
				phone: '',
				smsCode: '',
				seconds: 60,
				tips: '获取验证码',
				lena: true,
				lepa: 0,
				uead: false,
				// 身高
				showP: false,
				resultP: '请选择',
				listP: [{
					id: '',
					label: ''
				}],
				// 择偶身高
				showY: false,
				resultY: '请选择',
				listY: [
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
				// 颜值
				appearanceSeven: false,
				appearanceA: '选择自己的分值',
				AppearanceList: [{
						value: 1,
						label: '1分'
					},
					{
						value: 2,
						label: '2分'
					},
					{
						value: 3,
						label: '3分'
					},
					{
						value: 4,
						label: '4分'
					},
					{
						value: 5,
						label: '5分'
					},
					{
						value: 6,
						label: '6分'
					},
					{
						value: 7,
						label: '7分'
					},
					{
						value: 8,
						label: '8分'
					},
					{
						value: 9,
						label: '9分'
					},
					{
						value: 10,
						label: '10分'
					},
				],
				// 生肖
				showA: false,
				resultA: '选择生肖',
				listA: [{
						value: 1,
						label: '子鼠'
					},
					{
						value: 2,
						label: '丑牛'
					},
					{
						value: 3,
						label: '寅虎'
					},
					{
						value: 4,
						label: '卯兔'
					},
					{
						value: 5,
						label: '辰龙'
					},
					{
						value: 6,
						label: '巳蛇'
					},
					{
						value: 7,
						label: '午马'
					},
					{
						value: 8,
						label: '未羊'
					},
					{
						value: 9,
						label: '申猴'
					},
					{
						value: 10,
						label: '酉鸡'
					},
					{
						value: 11,
						label: '戌狗'
					},
					{
						value: 12,
						label: '亥猪'
					},
				],
				// 择偶生肖
				// 生肖
				showABC: false,
				resultABC: '选择生肖',
				listABC: [{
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


				// 性别
				resultSex: '选择性别',
				sexA: false,
				sex: [{
						value: 0,
						label: '未知'
					},
					{
						value: 1,
						label: '男'
					},
					{
						value: 2,
						label: '女'
					}
				],
				// 择偶性别
				resultSexA: '选择性别',
				valueSexA: [],//择偶性别选中值
				sexAA: false,
				// sexAAA: [{
				// 		value: 1,
				// 		label: '不限'
				// 	}, {
				// 		value: 2,
				// 		label: '男'
				// 	},
				// 	{
				// 		value: 3,
				// 		label: '女'
				// 	}
				// ],
				defaultRegion: [],//默认位置
				// 位置
				position: '',
				positionA: false,
				// 择偶位置
				positionAB: '',
				positionAA: false,
				// 星座
				result: '请选择',
				show: false,
				list: [{
						value: 1,
						label: '水瓶座'
					},
					{
						value: 2,
						label: '双鱼座'
					},
					{
						value: 3,
						label: '白羊座'
					},
					{
						value: 4,
						label: '金牛座'
					},
					{
						value: 5,
						label: '双子座'
					},
					{
						value: 6,
						label: '巨蟹座'
					},
					{
						value: 7,
						label: '狮子座'
					},
					{
						value: 8,
						label: '处女座'
					},
					{
						value: 9,
						label: '天秤座'
					},
					{
						value: 10,
						label: '天蝎座'
					},
					{
						value: 11,
						label: '射手座'
					},
					{
						value: 12,
						label: '摩羯座'
					},
				],
				// 择偶星座
				// 星座
				resultAAA: '请选择',
				showAQA: false,
				listMoreAQA: [],
				listAQA: [{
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


				// 择偶年龄
				resultBA: '请选择',
				showBA: false,
				listBA: [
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
				// 年龄
				resultB: '请选择',
				showB: false,
				listB: [


				],
				minhight: '',
				maxhight: '',
				minage: '',
				maxage: '',
				isQues: false//未设置答题
			}
		},
		methods: {
			getQuesList(){
				getMyQuestionList().then((res) => {
					if(res.data.qaQuestionListReplies && res.data.qaQuestionListReplies.length > 0){
						this.isQues = true
					}else{
						this.isQues = false
					}
				})
			},
			// 用户协议
			yonghui() {
				uni.navigateTo({
					url: '/pagesOnw/home/home'
				})
			},



			// 
			indexA(e) {
				console.log(e)
				uni.setStorageSync('phone', e.detail.value)
			},

			// 身高
			oapenP(e) {
				this.showP = true
				this.index = e
			},
			confirmP(e) {
				console.log(e)
				this.resultP = ''
				console.log(this.resultP)
				this.resultP = e[0].label
				if (this.lepa == 0) {
					uni.setStorageSync('resultP', this.resultP)
				}

			},
			// 择偶身高
			oapenY(e) {
				this.showY = true
				this.index = e
			},
			confirmY(e) {
				console.log(e)
				if (e[0].label == undefined || e[1].label == undefined) {
					e[0].label = 141
					e[1].label = 200
				} else if (e[0].label == undefined) {
					console.log('aaa')
					e[0].label = 141
				} else if (e[1].label == undefined) {
					console.log('aaddd')
					e[1].label = 200
				}
				this.resultY = ''
				this.resultY = e[0].label + '-' + e[1].label
				this.minhight = e[0].label
				this.maxhight = e[1].label

				console.log(this.resultY)
			},

			// 年龄
			oapenB(e) {
				this.showB = true
				this.index = e
			},
			confirmB(e) {
				// console.log(e)
				this.resultB = ''
				this.resultB = e[0].label
				if (this.lepa == 0) {
					uni.setStorageSync('resultB', this.resultB)

				}

			},
			// 择偶年龄
			oapenBA(e) {
				this.showBA = true
				this.index = e
			},
			confirmBA(e) {
				// console.log(e)
				if (e[0].label == undefined) {
					console.log('aaa')
					e[0].label = 0
				} else if (e[1].label == undefined) {
					console.log('aaddd')
					e[1].label = 101
				}
				this.resultBA = ''
				this.resultBA = e[0].label + '-' + e[1].label
				this.minage = e[0].label
				this.maxage = e[1].label

			},
			// 颜值
			appearance() {
				this.appearanceSeven = true
			},
			appearanceIent(e) {
				this.appearanceA = ''
				e.map((val, index) => {
					// this.result += this.result == '' ? val.label : '-' + val.label;
					let appearanceA = val.label
					this.appearanceA += appearanceA;
					if (this.lepa == 0) {
						uni.setStorageSync('appearanceA', this.appearanceA)
					}

				})
			},
			// 生肖
			oapenA() {
				this.showA = true
			},
			confirmA(e) {
				this.resultA = ''
				e.map((val, index) => {
					let resultA = val.label
					this.resultA += resultA;
				})
				if (this.lepa == 0) {
					uni.setStorageSync('resultA', this.resultA)
				}

			},
			// 择偶生肖
			// 生肖
			oapenABC() {
				this.showABC = true
			},
			confirmABC(e) {
				this.resultABC = e
				// e.map((val, index) => {
				// 	let resultABC = val.label
				// 	this.resultABC += resultABC;
				// })
			},


			// 性别
			oapenSex() {
				this.sexA = true
			},
			confirmSex(e) {
				this.resultSex = ''
				e.map((val, index) => {
					// this.result += this.result == '' ? val.label : '-' + val.label;
					let resultSex = val.label
					this.resultSex += resultSex;
					if (this.lepa == 0) {
						uni.setStorageSync('resultSex', this.resultSex)
					}

				})
			},
			//择偶 性别
			oapenSexA() {
				this.sexAA = true
			},
			confirmSexA(e) {
				this.resultSexA = ''
				this.valueSexA = []
				e.map((val, index) => {
					// this.result += this.result == '' ? val.label : '-' + val.label;
					let resultSexA = val.label
					this.resultSexA += resultSexA;
					this.valueSexA.push(val.value)
				})
			},


			// 位置
			positionB() {
				this.positionA = true
			},
			changke(e) {
				this.uead = true
				console.log(e)
				this.position = ''
				this.position = e.province.label+'-'+e.city.label
				if (this.lepa == 0) {
					uni.setStorageSync('position', this.position)
				}
				this.defaultRegion = [e.province.label,e.city.label]

				// console.log(this.position)
			},
			// 择偶位置
			positionBA() {
				this.positionAA = true
			},
			changkeA(e) {
				this.uead = true
				console.log(e)
				this.positionAB = ''
				this.positionAB = e.province.label+'-'+e.city.label
				this.defaultRegion = [e.province.label,e.city.label]
				// console.log(this.position)
			},

			// 十二星座
			oapen() {
				this.show = true
			},
			confirm(e) {
				this.result = ''
				e.map((val, index) => {
					// this.result += this.result == '' ? val.label : '-' + val.label;
					let result = val.label
					this.result += result;
					if (this.lepa == 0) {
						uni.setStorageSync('result', this.result)
					}

				})
			},
			// 择偶十二星座
			oapenAA() {
				this.showAQA = true
			},
			confirmAAA(e) {
				this.resultAAA = e
				// e.map((val, index) => {
				// 	// this.result += this.result == '' ? val.label : '-' + val.label;
				// 	let resultAAA = val.label
				// 	this.resultAAA += resultAAA;
					
				// })
			},

			// 返回
			fanh() {
				uni.navigateBack(1)
			},
			dianji(e) {
				this.lepa = e
				console.log(e)
				console.log(this.lepa)
			},
			// 用户协议
			qufan() {
				this.lena = !this.lena
			},
			codeChange(text) {
				this.tips = text;
			},
			getCode() {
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
				uni.showLoading({
					title: '正在获取验证码'
				})
				// type短信类型 1登录 2发布信息 3提现绑定
				sendSms({ mobile: this.phone, type: 2 }).then((res) => {
					uni.hideLoading();
					this.$u.toast('验证码已发送');
					this.$refs.uCode.start();
				})
			},
			// 发布
			release() {
				let reg = /^[1][3,4,5,7,8,9][0-9]{9}$/

				if (this.lena == true) {
					uni.showToast({
						title: '请勾选用户协议',
						icon: 'none'
					})
					return
				} else if (this.position == '') {
					uni.showToast({
						title: '请选择您的城市',
						icon: 'none'
					})
					return
				} else if (this.resultSex == '') {
					uni.showToast({
						title: '请选择您的性别',
						icon: 'none'
					})
					return
				} else if (this.resultB == '') {
					uni.showToast({
						title: '请选择您的年龄',
						icon: 'none'
					})
					return
				} 
				// else if (this.result == '') {
				// 	uni.showToast({
				// 		title: '请选择您的星座',
				// 		icon: 'none'
				// 	})
				// 	return
				// } else if (this.resultP == '') {
				// 	uni.showToast({
				// 		title: '请选择您的身高',
				// 		icon: 'none'
				// 	})
				// 	return
				// } else if (this.resultA == '') {
				// 	uni.showToast({
				// 		title: '请选择您的生肖属相',
				// 		icon: 'none'
				// 	})
				// 	return
				// } else if (this.appearanceA == '') {
				// 	uni.showToast({
				// 		title: '请选择您的颜值自评',
				// 		icon: 'none'
				// 	})
				// 	return
				// } 
				else if (this.phone == '') {
					uni.showToast({
						title: '请输入您的手机号',
						icon: 'none'
					})
					return
				}else if (this.smsCode == '') {
					uni.showToast({
						title: '请输入短信验证码',
						icon: 'none'
					})
					return
				} else if (!reg.test(this.phone)) {
					uni.showToast({
						title: '请输入正确的手机号',
						icon: 'none'
					})
					return
				} else {


					let obj = {
						"city": this.position,
						"sex": this.resultSex,
						"age": this.resultB,
						"constellation": this.result,
						"height": this.resultP,
						"zodiac": this.resultA,
						"faceScore": this.appearanceA,
						"phone": this.phone,
						"smsCode": this.smsCode,
						"userStatus": 1//1开放
					}
					// this.$tools.axios('POST', 'user/info/modify', obj).then(res => {
					PublishPersonalInformation(obj).then((res) => {
						if (res.code == 0) {
							setTimeout(() => {
								this.$tools.goBack(1)
							}, 650)
						} else {
							this.$tools.showtt(res.msg)
						}
					})

				}

			},
			// 择偶
			releaseA() {


				if (this.lena == true) {
					uni.showToast({
						title: '请勾选用户协议',
						icon: 'none'
					})
					return
				}
				if (this.resultAAA == '不限' || this.resultAAA == '请选择') {
					this.resultAAA = ''
					// return
				}
				if (this.positionAB == '不限' || this.positionAB == '') {
					this.positionAB = ''
					// return
				}
				if (this.resultABC == '不限' || this.resultABC == '选择生肖') {
					this.resultABC = ''
					// return
				}
				if (this.resultBA == '不限-不限' || this.resultBA == '请选择') {
					this.resultBA = ''
				}
				if (this.resultY == '不限-不限' || this.resultY == '请选择') {
					this.resultY = ''
				} else {


					let obj = {
						"city": this.positionAB,
						"sex": this.valueSexA.toString(),
						"age": this.resultBA,
						"constellation": this.resultAAA,
						"height": this.resultY,
						"zodiac": this.resultABC,

					}
					
					// this.$tools.axios('POST', 'user/spouseConfig', obj).then(res => {
					MateSelection(obj).then((res) => {
						if (res.code == 0) {
							setTimeout(() => {
								this.$tools.goBack(1)
							}, 850)
						} else {
							this.$tools.showtt(res.msg)
						}
					})

				}

			},
			// 去问答设置
			toQuestion(){
				uni.navigateTo({
					url: '/pagesOnw/question/index'
				})
			},
			getSpouseConfig() {
				let obj = {}
				// this.$tools.axios('POST', 'user/getSpouseConfig', obj).then(res => {
				ConditionsHaveBeenAdded(obj).then((res) => {
					if (res.data) {
						const { city, sex, age, constellation, height, zodiac } = res.data
						this.positionAB = city
						this.resultBA = age
						this.resultAAA = constellation
						this.resultY = height
						this.resultABC = zodiac
						if(sex){
							if(sex == 1){
								this.resultSexA = '男'
							}else if(sex == 2){
								this.resultSexA = '女'
							}else{
								this.resultSexA = '未知'
							}
							this.valueSexA = [sex]
						}else{
							this.resultSexA = ''
							this.valueSexA = []
						}
					}
				})
			},
			getUserInfo() {
				let obj = {}
				// this.$tools.axios('POST', 'user/info/me', obj).then(res => {
				QueryMyInformation(obj).then((res) => {
					if (res.data&&res.data.userinfo) {
						const { phone } = res.data.user
						const { city, sex, age, faceScore, constellation, height, zodiac } = res.data.userinfo
						this.position = city ? city : ''
						this.resultSex = sex ? sex : ''
						this.resultB = age ? age : ''
						this.phone = phone ? phone : ''
						this.appearanceA = faceScore ? faceScore : ''
						this.resultA = zodiac ? zodiac : ''
						this.resultP = height ? height : ''
						this.result = constellation ? constellation : ''
						if(this.position && this.position.indexOf('-') > -1){
							this.defaultRegion = this.position.split('-')
						}
					}
				})
			},
		},
		onLoad() {
			this.getQuesList()
			this.getSpouseConfig()
			this.getUserInfo()
			// this.listMoreAQA = [this.listAQA,this.listAQA,this.listAQA]
			for (let i = 0; i <= 58; i++) {
				// console.log(i);
				this.listP[i] = {
					id: i + 1,
					label: i + 142
				}
			}

			for (let a = 0; a <= 58; a++) {
				// console.log(i);
				this.listY[0].push({
					value: a + 1,
					label: a + 141
				})
				this.listY[1].push({
					value: a + 2,
					label: a + 142
				})
			}
			// 择偶年龄
			for (let b = 0; b <= 82; b++) {
				// console.log(i);
				this.listBA[0].push({
					value: b + 1,
					label: b + 18
				})
				this.listBA[1].push({
					value: b + 2,
					label: b + 19
				})
			}
			// 我的年龄
			for (let p = 0; p <= 82; p++) {
				// console.log(p)
				this.listB[p] = {
					value: p + 1,
					label: p + 18
				}
			}

		}
	}
</script>

<style lang="scss" scoped>
	.contena {
		width: 100%;
		height: 176rpx;
	}

	.fenxiang {
		width: 530rpx;
		height: 98rpx;
		background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);
		border-radius: 49rpx;
		opacity: 1;
		display: flex;
		align-items: center;
		justify-content: center;
		margin-top: 68rpx;
		margin-left: 80rpx;
	}

	.iosSafe {
		/* ios 底部安全距离 兼容ios<11.2 */
		padding-bottom: constant(safe-area-inset-bottom) !important;
		/* ios 底部安全距离 兼容ios>=11.2 */
		padding-bottom: env(safe-area-inset-bottom) !important;
	}

	.top-A {
		position: relative;
		display: flex;
		align-items: flex-end;
		/* justify-content: center; */
		/* width: 318rpx; */
		width: 50%;
		height: 80rpx;
		/* margin-right: 200rpx; */
		margin-left: 115rpx;
	}

	.top-A text {
		position: absolute;
		left: 0;
		font-size: 38rpx;
		font-weight: bold;
	}

	.top-B {
		position: relative;
		display: flex;
		align-items: flex-end;
		/* justify-content: center; */
		/* width: 318rpx; */
		width: 50%;
		height: 80rpx;
		margin-left: 115rpx;
		/* margin-right: 200rpx; */
	}

	.top-B text {
		position: absolute;
		left: 0;
		font-size: 30rpx;
		font-weight: bold;
	}

	.maesa {
		width: 650rpx;
		height: 56rpx;
		background: rgba(150, 0, 238, 0.1);
		border-radius: 28rpx;
		/* opacity: 1; */
		display: flex;
		align-items: center;
		justify-content: center;

		font-size: 28rpx;
		font-family: PingFang SC-Regular, PingFang SC;
		font-weight: 400;
		color: #9600EE;
		margin-left: 20rpx;
		/* margin-bottom: 40rpx; */
		/* padding-bottom: 38rpx; */
	}

	.Loanda {
		width: 702rpx;
		height: 98rpx;
		background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);
		border-radius: 49rpx;
		opacity: 1;
		display: flex;
		align-items: center;
		justify-content: center;

		font-size: 32rpx;
		font-family: PingFang SC-Bold, PingFang SC;
		font-weight: bold;
		color: #000000;
		margin-top: 14rpx;
		&.noactive{
			background: linear-gradient(180deg, #fefefe 0%, #ccc 100%);
		}
	}
</style>
