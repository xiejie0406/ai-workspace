<template>
	<view>
		<!-- <u-navbar title="消息" :border-bottom="false" :background="background" title-color="#fff" back-icon-color="#fff"></u-navbar> -->
		<view class="contena">
			<view class="relative h176">
				<image src="../../static/image/index/beijing6.png" mode="" class="w-100" style="height: 100vh;">
				</image>
				<view class="absolute top106 left30">
					<view class="fixed top106 left30 z-98">
						<image src="../../static/image/index/fh2.png" mode="" class="w36 h36 mr240" @click="fanh">
						</image>
						<text class="fs36 fwb">撤回发布信息</text>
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
						<view class="pl58 pr26 mt40" v-show="lepa == 0">
							<view class="mb24 rowjbic">
								<text class="fs32 fwb">城市</text>
								<view class="rowic">
									<view>
										<input type="text" v-model="valueA" disabled=""
											class="w450 h88 pl225 br44 fs28 pr20 rowjbic"
											style="border: 1rpx solid #ddd;">
									</view>
									<view class="mr10">

									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb">性别</text>
								<view class="rowic">
									<view>
										<input type="text" v-model="valueB" disabled=""
											class="w450 pl225  h88 br44 fs28 pr20 rowjbic"
											style="border: 1rpx solid #ddd;">
									</view>
									<view class="mr10">

									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb">年龄</text>
								<view class="rowic">
									<view>
										<input type="text" v-model="valueC" disabled=""
											class="w450 h88 br44 pl225 fs28 pr20 rowjbic"
											style="border: 1rpx solid #ddd;">
									</view>
									<view class="mr10">

									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb ">星座</text>
								<view class="rowic">
									<view>
										<input type="text" v-model="valueD" disabled=""
											class="w450 h88 pl225 br44 fs28 pr20 rowjbic"
											style="border: 1rpx solid #ddd;">
									</view>
									<view class="mr10">

									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb ">身高</text>
								<view class="rowic">
									<view>
										<input type="text" v-model="valueE" disabled=""
											class="w450 h88 pl225 br44 fs28 pr20 rowjbic"
											style="border: 1rpx solid #ddd;">
									</view>
									<view class="mr10">

									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb ">生肖</text>
								<view class="rowic">
									<view>
										<input type="text" v-model="valueF" disabled=""
											class="w450 h88 pl225 br44 fs28 pr20 rowjbic"
											style="border: 1rpx solid #ddd;">
									</view>
									<view class="mr10">

									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb">颜值自评</text>
								<view class="rowic">
									<view>
										<input type="text" v-model="valueG" disabled=""
											class="w450 h88 pl225 br44 fs28 pr20 rowjbic"
											style="border: 1rpx solid #ddd;">
									</view>
									<view class="mr10">

									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb ">联系方式</text>
								<input type="text" class="w440 h88 pl225 br44 fs28 mr20" @input="indexA"
									style="border: 1rpx solid #ddd; padding-left: 125rpx;" v-model="phone" disabled="">
							</view>
						</view>

						<!-- 择偶 -->
						<view class="pl58 pr26 mt40" v-show="lepa == 1">
							<view class="mb24 rowjbic">
								<text class="fs32 fwb">城市</text>
								<view class="rowic">
									<view>
										<input type="text" v-model="valueAQ" disabled=""
											class="w450 h88 br44 pl225 fs28 pr20 rowjbic"
											style="border: 1rpx solid #ddd;">
									</view>
									<view class="mr10">

									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb">性别</text>
								<view class="rowic">
									<view>
										<input type="text" v-model="valueAW" disabled=""
											class="w450 h88 br44 pl225 fs28 pr20 rowjbic"
											style="border: 1rpx solid #ddd;">
									</view>
									<view class="mr10">

									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb">年龄</text>
								<view class="rowic">
									<view>
										<input type="text" v-model="valueAE" disabled=""
											class="w450 h88 br44 pl225 fs28 pr20 rowjbic"
											style="border: 1rpx solid #ddd;">
									</view>
									<view class="mr10">

									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb ">星座</text>
								<view class="rowic">
									<view>
										<input type="text" v-model="valueAR" disabled=""
											class="w450 h88 br44 pl225 fs28 pr20 rowjbic"
											style="border: 1rpx solid #ddd;">
									</view>
									<view class="mr10">

									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb ">身高</text>
								<view class="rowic">
									<view>
										<input type="text" v-model="valueAT" disabled=""
											class="w450 h88 br44 pl225 fs28 pr20 rowjbic"
											style="border: 1rpx solid #ddd;">
									</view>
									<view class="mr10">

									</view>
								</view>
							</view>
							<view class="mb24 rowjbic">
								<text class="fs32 fwb ">生肖</text>
								<view class="rowic">
									<view>
										<input type="text" v-model="valueAY" disabled=""
											class="w450 h88 br44 fs28 pl225 pr20 rowjbic"
											style="border: 1rpx solid #ddd;">
									</view>
									<view class="mr10">

									</view>
								</view>
							</view>
						</view>

						<view class="maesa">
							<text>您的信息越完善，越容易被别人发现和查看哦</text>
						</view>
					</view>
					<view class="mt61">
						<view class="Loanda" @click="release" v-show="lepa == 0">
							<text>撤回我的条件</text>
						</view>
						<view class="Loanda" @click="releaseA" v-show="lepa == 1">
							<text>撤回择友条件</text>
						</view>
					</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
	import {
		Withdrawal,
		MateSelection,
		QueryMyInformation,
		ConditionsHaveBeenAdded
	} from '@/api/publishdata.js'
	export default {
		data() {
			return {
				order: 2,
				phone: '', //手机号
				lena: true,
				lepa: 0,
				uead: false,
				valueA: '', //城市
				valueB: '', //性别
				valueC: '', //年龄
				valueD: '', //星座
				valueE: '', //身高
				valueF: '', //生肖
				valueG: '', //颜值
				valueAQ: '', //择偶城市
				valueAW: '', //择偶性别
				valueAE: '', //择偶年龄
				valueAR: '', //择偶星座
				valueAT: '', //择偶身高
				valueAY: '', //择偶生肖
				zeoea: []
			}
		},
		methods: {
			// 
			indexA(e) {
				const o = e.target;
				const inputRule = /[\W]/g
				this.$nextTick(function() {
					this.phone = o.value.replace(inputRule, '');
				})
			},

			// 返回
			fanh() {
				uni.navigateBack(1)
			},
			dianji(e) {
				console.log(e)
				let openid = uni.getStorageSync('openid')
				this.lepa = e
				if (this.lepa == 1) {
					ConditionsHaveBeenAdded().then(res => {
						console.log('ada', res)
						this.zeoea = res.data.list[0]
						console.log(this.zeoea)
						this.valueAQ = this.zeoea.city
						this.valueAW = this.zeoea.sex
						if(this.valueAW == '0') {
							this.valueAW ='女'
						}else if(this.valueAW == '1') {
							this.valueAW ='男'
						}
						this.valueAE = this.zeoea.age
						this.valueAR = this.zeoea.constellation
						this.valueAT = this.zeoea.height
						this.valueAY = this.zeoea.zodiac
					})
				}
			},
			// 用户协议
			qufan() {
				this.lena = !this.lena
			},
			//撤销 发布
			release() {
					uni.setStorageSync('order', this.order)
					let openid = uni.getStorageSync('openid')
					Withdrawal({ userStatus: 0 }).then(res => {
						
						console.log(res)
						// this.valueA = ''
						// this.valueB = ''
						// this.valueC = ''
						// this.valueD = ''
						// this.valueE = ''
						// this.valueF = ''
						// this.valueG = ''
						// this.phone = ''
						uni.navigateBack({
							delta:1
						})
						uni.showToast({
							title: '撤回成功',
							icon: 'none',
							duration: 1000
						})
					})

				

			},
			// 择偶
			releaseA() {
				if (this.zeoea == '' && this.valueAQ == '' && this.valueAW == '' && this.valueAE == '' && this.valueAR ==
					'' && this.valueAT == '' && this.valueAY == '') {
						console.log('a')
					uni.showToast({
						title: '您还没有选择择偶条件',
						icon: 'none'
					})

				} else {
					console.log('b')
					uni.setStorageSync('order', this.order)
					let openid = uni.getStorageSync('openid')
					Withdrawal({
						userStatus: 0,
					}).then(res => {
						console.log(res)
						this.zeoea = ''
						this.valueAQ = ''
						this.valueAW = ''
						this.valueAE = ''
						this.valueAR = ''
						this.valueAT = ''
						this.valueAY = ''
						uni.showToast({
							title: '撤回成功',
							icon: 'none',
							duration: 1000
						})
					})
				}

			},
			// 个人信息
			Mycomahe() {
				let openid = uni.getStorageSync('openid')
				QueryMyInformation().then(res => {
					console.log('opaa', res)
					this.list = res.data.userinfo
					// 星座
					this.valueD = this.list.constellation
					// 城市
					this.valueA = this.list.city
					// 生肖
					this.valueF = this.list.zodiac
					// 性别
					this.valueB = this.list.sex
					if (this.valueB == 1) {
						this.valueB = '男'
					} else if (this.valueB == 0) {
						this.valueB = '女'
					}

					// 年龄
					this.valueC = this.list.age
					// 自评
					this.valueG = this.list.face_score
					// 身高
					this.valueE = this.list.height
					this.phone=this.list.phone
					// let phoneNumber = uni.getStorageSync('phoneNumber')
					// this.phone = phoneNumber
				})
			},

		},
		onLoad(data) {
			 this.Mycomahe()
			 // this.phone = uni.getStorageSync('phone')
			// this.valueA = uni.getStorageSync('position')
			// this.valueB = uni.getStorageSync('sae')
			// this.valueC = uni.getStorageSync('resultB')
			// this.valueD = uni.getStorageSync('result')
			// this.valueE = uni.getStorageSync('resultP')
			// this.valueF = uni.getStorageSync('resultA')
			// this.valueG = uni.getStorageSync('appearanceA')
		}
	}
</script>

<style>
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
	}
</style>
