<template>
	<view>
		<view class="content">
			<view class="h176 relative">
				<image src="../../../static/image/index/beijin1.png" mode="" class=" w-100 h676"></image>
				<!-- #ifdef MP-WEIXIN || APP-PLUS -->
				<view class=" back w-100 fs36 fwb absolute h176 top0 relative fixed crowjcic z-99"
					:style="{top: `${Hight}rpx`}">
					<image src="../../../static/image/see/beijing3.png" mode="" class="relative w-100"></image>
					<text class="absolute">密询</text>
				</view>
				<!-- #endif -->
				<view class="absolute top190 left25">
					<view class="relative">
						<image src="../../../static/image/index/beijing2.png" mode="" class="w702 h286"></image>
						<view class="absolute top78 left146">
							<text class="fs24 cfff">发布你的信息，试试你与另一半的缘分</text>
							<view class="w390 h86 br54 rowjcic mt34" style="background-color: #FFDF43; "
								@click="wancheng" v-show="id != 2 || idd != 2">
								发布消息
							</view>
							<view class="w390 h86 br54 rowjcic mt34 cfff" style="background: rgba(255,255,255,0.2);"
								v-show="id == 2 || idd == 2">
								已发布消息
							</view>
						</view>
					</view>
				</view>
				<view class="absolute w702 rowjbic top500 left32">
					<view :class="show == 0 ? 'top-A':'top-B'" @click="dianji(0)">
						<image src="../../../static/image/index/biao.png" mode=""
							:class=" show == 0 ?'w155 h22':'w0 h0'">
						</image>
						<text>缘分配对</text>
					</view>
					<view :class="show == 1 ? 'top-A':'top-B'" @click="dianji(1)">
						<image src="../../../static/image/index/biao.png" mode=""
							:class=" show == 1 ?'w155 h22':'w0 h0'">
						</image>
						<text class="absolute">高级搜索</text>
					</view>
				</view>
				<view class="w-100 rowjcic mb20">
					<text class="fwb fs42" v-show="show == 0">缘分对象</text>
					<text class="fwb fs42" v-show="show == 1">精准筛选</text>
				</view>
				<view class="" v-show="show == 0">
					<view class="w702 h246 bcfff br14" style="margin: 34rpx auto 0;" v-show="ckan == 1">
						<view class="pl16 pr15 pt63 pb62 c999 crowic fs26">
							<text>密询仅提供信息,对方是否通过好友验证不可预知</text>
							<text>请在申请好友时备注来自密询。已消耗积分不做退回</text>
							<text>(对方的信息仅可查看三次)</text>
						</view>
					</view>
					<view class="" v-show="ckan == 2 ">
						<view class="playerBox" v-show="opea">
							<!-- <view :class="paea == true ? 'bg_color' : ''"> -->
							<view>
								<view class="w702  br14 bcfff mb20 paea  " style="margin: 0 auto 20rpx; ">
									<view class="pl25 pr22 pt24 pb20">
										<view class="rowjbic">
											<view class="rowa">
												<image :src="lepa.icon" mode="" class="w110 h110 br-50 mr29"></image>
												<view class="crow">
													<view class="rowa mb20">
														<text class="fs32 fwb mr10 ">{{lepa.nickname}}</text>
														<image src="../../../static/image/see/nv.png" mode=""
															class="w28 h28 " v-show="list.sex == 0"></image>
														<image src="../../../static/image/see/nan.png" mode=""
															class="w28 h28 " v-show="list.sex == 1"></image>
														<view class="pl13 pr13 ml3 rowic fs20 c999"
															style="background-color: #F3F3F3; height: 34rpx;">
															<text>{{list.age}}</text> · <text>{{list.city}}</text>
														</view>
													</view>
													<view class="rowic">
														<view class="pl12 pr12 h32 fs20 mr16"
															style="background: rgba(199,104,255,0.1); color: #7505B6;">
															<text>{{list.constellation}}</text>
														</view>
														<text class="fs24 c999">{{list.zodiac}}</text>
														<text class="ml28 fs24 c999">{{list.height}}</text>
													</view>
												</view>
											</view>
											<view class="crow fs20" style="color: #147AFF;">
												<text>自评</text>
												<text>{{list.face_score}}</text>
											</view>
										</view>
										<view class="rowjcic mt34 pb20">
											<view class=" w214 h70 br35 rowjcic	"
												style="background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);"
												@click="fuphonde">
												点击复制
											</view>
										</view>
									</view>
								</view>
							</view>
						</view>
					</view>
					<view class="" v-show=" pae == true">
						<view class="w702 h246 bcfff br14 rowjcic fs26 c999" style="margin: 34rpx auto 0;"
							v-show="list == ''">
							<text>暂时没有找到有缘人</text>
						</view>
					</view>
				</view>
				<view class="" v-show="show == 1">
					<view class="w702 h246 bcfff br14" style="margin: 0 auto 0;" v-show="opiost == 0">
						<view class="pl16 pr15 pt63 pb62 c999 crowic fs26">
							<text>密询仅提供信息,对方是否通过好友验证不可预知</text>
							<text>请在申请好友时备注来自密询。已消耗积分不做退回</text>
							<text>(对方的信息仅可查看三次)</text>
						</view>
					</view>
					<view class="" v-show="opiost == 9">
						<view class="w702 h246 bcfff br14 rowjcic fs26 c999" style="margin: 34rpx auto 0;">
							<text>暂时没有找到有缘人</text>
						</view>
					</view>
					<!--  -->

					<!--  -->
					<!-- <view class="" v-show="opae == true"> -->
					<view class="w702 h280  br14 mb20 paea " style="margin: 0 auto 20rpx; background-color: #DFDFDF; "
						v-show="opiost == 999">
					</view>
					<view class="relative" v-show="opiost == 1">
						<aylottery @complete="comple" :touchSize="40" :type="6" canvasId="canvasId3" :height="280"
							:width="702" refs="card" style="margin: 40upx; z-index: 1;" :disabled="disabled"
							@init="init_blow">
							<view style="position: absolute;" v-if="is_show_blow">
								<view style="margin: 0;">
									<view class="playerBox">
										<view class="w702  br14 bcfff mb20 paea " style="margin: 0 auto 20rpx; ">
											<view class="pl25 pr22 pt24 ">
												<view class="rowjbic">
													<view class="rowa">
														<image :src="ListSevent[1][0].icon" mode=""
															class="w110 h110 br-50 mr29">
														</image>
														<view class="crow">
															<view class="rowa mb20">
																<text
																	class="fs32 fwb mr10 ">{{ListSevent[1][0].nickname}}</text>
																<image src="../../../static/image/see/nv.png" mode=""
																	class="w28 h28 " v-show="ListSevent[0][0].sex == 0">
																</image>
																<image src="../../../static/image/see/nan.png" mode=""
																	class="w28 h28 " v-show="ListSevent[0][0].sex == 1">
																</image>
																<view class="pl13 pr13 ml3 rowic fs20 c999"
																	style="background-color: #F3F3F3; height: 34rpx;">
																	<text>{{ListSevent[0][0].age}}</text> ·
																	<text>{{ListSevent[0][0].city}}</text>
																</view>
															</view>
															<view class="rowic">
																<view class="pl12 pr12 h32 fs20 mr16"
																	style="background: rgba(199,104,255,0.1); color: #7505B6;">
																	<text>{{ListSevent[0][0].constellation}}</text>
																</view>
																<text
																	class="fs24 c999">{{ListSevent[0][0].zodiac}}</text>
																<text
																	class="ml28 fs24 c999">{{ListSevent[0][0].height}}</text>
															</view>
														</view>
													</view>
													<view class="crow fs20" style="color: #147AFF;">
														<text>自评</text>
														<text>{{ListSevent[0][0].face_score}}</text>
													</view>
												</view>
												<view class="rowjcic mt34 pb20">
													<view class=" w214 h70 br35 rowjcic	">
														<!-- 点击复制 -->
													</view>
												</view>
											</view>
										</view>
									</view>
								</view>
							</view>
						</aylottery>
						<view class=" w214 h70 br35 rowjcic	" v-show="kopaea"
							style="background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%); position: absolute; left: 280rpx; bottom: 80rpx;"
							@click="fuphondeA">
							点击复制
						</view>
						<!-- </view> -->
					</view>
					<view class="fs39 fwb mt61 mb24 w-100 rowjcic">
						<text>选择条件</text>
					</view>
					<view class="rowic pl20 pr20 warp" v-show="aebad == true">
						<view :class="age != '' ? 'screen' : '' ">
							{{age}}
						</view>
						<view :class="city != '' ? 'screen' : '' ">
							{{city}}
						</view>
						<view :class="constellation != '' ? 'screen' : ''">
							{{constellation}}
						</view>
						<view :class="height != '' ? 'screen' : ''">
							{{height}}
						</view>
						<view :class="sex != '' ? 'screen' : ''">
							{{sex}}
						</view>
						<view :class="zodiac != '' ? 'screen' : ''">
							{{zodiac}}
						</view>
						<view class="" @click="opentis">
							<image src="../../../static/image/index/tianjia.png" mode="" class="w106 h66"></image>
						</view>
					</view>
					<view class="rowic pl20 pr20 warp" v-show="aebad == false">
						<view class="screen">
							不限
						</view>
						<!-- 		<view v-show="city == ''">
							不限
						</view>
						<view v-show="constellation == ''">
							不限
						</view>
						<view v-show="height == ''">
							不限
						</view>
						<view v-show="sex == ''">
							不限
						</view>
						<view v-show="zodiac == ''">
							不限
						</view> -->

						<view class="" @click="opentis">
							<image src="../../../static/image/index/tianjia.png" mode="" class="w106 h66"></image>
						</view>
					</view>
				</view>
				<view class="w530 h98 rowjcic br49" v-show="show == 0"
					style="margin: 250rpx auto 0; background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);">
					<!-- <text v-show="ckan == 1" @click="dianjichakan">查看资料</text> -->
					<text @click="Two">消耗20积分查看资料</text>
					<!-- <text v-show="ckan == 3" @click="wuyuan">2￥购买积分</text> -->
				</view>
				<view class="w530 h98 rowjcic br49" v-show="show == 1"
					style="margin: 100rpx auto 0; background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);">
					<!-- <text v-show="opiostA == 0" @click="ckakan">查看资料</text> -->
					<text @click="wuchakan">消耗50积分查看资料</text>
					<!-- <text v-show="opiostA == 2" @click="payment">5￥购买积分</text> -->
				</view>

				<view class="w-100 rowjcic mt18 fs26 c999" v-show="show == 0">
					<text>消耗20积分查看用户资料</text>
				</view>
				<view class="w-100 rowjcic mt18 fs26 c999" v-show="show == 1">
					<text>50积分查看高级筛选用户</text>
				</view>
			</view>
		</view>
		<u-popup z-index="9999999" :mask-close-able="false" v-model="leng" mode="center" :closeable="true"
			close-icon="close-circle" width="588rpx" close-icon-size="34rpx">
			<view class="pt32 mb36 rowjcic">
				<text>请到第三方网址进行支付</text>
			</view>
			<view class="pl39 pr39 pb62 fs28">
				<text class="fs30 huanhang">{{money}}</text>
				<view class="w-100 rowjcic" style="margin: 40rpx auto 0">
					<view class="w200 h60 br20 rowjcic" style="background-color: #FFDF43; color: 000;" @click="copy">
						<text>复制</text>
					</view>
				</view>
			</view>
		</u-popup>
		<!-- 显示支付成功或者失败 -->
		<u-popup v-model="Lopen" :mask-close-able="false" mode="center" :closeable="true" close-icon="close-circle"
			width="588rpx" close-icon-size="34rpx">
			<view class="pt32 mb36 rowjcic">
				<text>是否支付成功</text>
			</view>
			<view class="pl39 pr39 pb62 fs28 rowjbic">
				<view class="w200 h60 br15 rowjcic" style="background: gainsboro ; color: #999;" @click="fail">
					支付失败
				</view>
				<view class="w200 h60 br15 rowjcic" style="background: #FFDF43; color: #000;" @click="succeeded">
					支付成功
				</view>
			</view>
		</u-popup>
	</view>
</template>

<script>
	import aylottery from '@/components/ay-lottery/ay-lottery.vue';
	import {
		ConditionsHaveBeenAdded,
		RandomMatching,
		RechargePurchase,
		OrderSucceeded,
		AdvancedSearch,
		QueryMyInformation,
		succese
	} from '@/api/PublishPersonalInformation.js'
	export default {
		components: {
			aylottery,
		},
		data() {
			return {
				aebad: false, //判断选择条件是否为不限
				Price: '',
				kopaea: false, //高级搜索的点击复制
				Lopen: false, //判断是否支付成功弹窗
				opea: true, //判断是否显示高斯模糊
				membership_points: '', //积分
				age: '', //年龄
				city: '', //地址
				constellation: '', //星座
				height: '', //身高
				sex: '', //性别
				zodiac: '', //生肖
				opiostA: 0, //高级搜索 0为查看资料 1为消耗积分 2为5元购买
				paea: true, //高斯模糊
				pae: false, //未搜索到
				money: '', //支付链接
				leng: false, //弹窗
				ckan: 1, //为1 默认显示  2消耗积分  3  2元
				id: '', //
				idd: '', //
				opiost: 0, // 1  刮刮乐  9 未搜索到  0 默认
				// 刮刮乐
				is_show_blow: false, //防止画布画好前闪烁
				disabled: true, //  刮刮乐
				// 
				show: 0,
				Hight: '',
				list: [],
				screen: [

				],
				lepa: [],
				ListSevent: []
			}
		},
		mounted() {
			uni.getSystemInfo({
				success: (res) => {
					// console.log('高', res)
					this.Hight = res.safeArea.top
				}
			})
		},
		onLoad(data) {

			this.Mycomahe()
			let openid = uni.getStorageSync('openid')
			if (this.show == 1) {
				ConditionsHaveBeenAdded({
					openid: openid
				}).then(res => {
					// console.log('条件', res)
					this.screen = res.data.list[0]
					// console.log('s', this.screen)
					if (this.screen.sex == '0') {
						this.screen.sex = '女'
					} else if (this.screen.sex == '1') {
						this.screen.sex = '男'
					}
					this.age = this.screen.age
					// console.log('年龄', this.age)
					this.city = this.screen.city
					this.constellation = this.screen.constellation
					this.height = this.screen.height
					this.sex = this.screen.sex
					this.zodiac = this.screen.zodiac
					if (this.age == '' && this.city == '' && this.constellation == '' && this.height == '' && this
						.sex ==
						'' && this.zodiac == '') {
						this.aebad = false
					} else {
						this.aebad = true
					}
				})
			}
			// this.list = JSON.stringify(data)
			let id = uni.getStorageSync('id')
			this.id = id
			let idd = uni.getStorageSync('idd')
			this.idd = idd
		},
		onShow() {
			this.Mycomahe()
			let totle = uni.getStorageSync('item')
			this.screen = totle

			let id = uni.getStorageSync('id')
			this.id = id
			let idd = uni.getStorageSync('idd')
			this.idd = idd
			let openid = uni.getStorageSync('openid')

			ConditionsHaveBeenAdded({
				openid: openid
			}).then(res => {
				// console.log('条件', res)
				this.screen = res.data.list[0]

				if (this.screen.sex == '0') {
					this.screen.sex = '女'
				} else if (this.screen.sex == '1') {
					this.screen.sex = '男'
				}
				this.age = this.screen.age
				// console.log('年龄', this.age)
				this.city = this.screen.city
				this.constellation = this.screen.constellation
				this.height = this.screen.height
				this.sex = this.screen.sex
				this.zodiac = this.screen.zodiac
				if (this.age == '' && this.city == '' && this.constellation == '' && this.height == '' && this
					.sex == '' && this.zodiac == '') {

					this.aebad = false
				} else {

					this.aebad = true
				}
			})

		},
		methods: {
			//点击复制
			fuphonde() {
				uni.setClipboardData({
					data: this.list.phone,
					success: function(res) {
						// console.log(res.data)
						uni.showToast({
							title: '复制联系方式成功',
							icon: 'none',
							duration: 2000
						})
					}
				})
			},
			//搜索点击复制
			fuphondeA() {

				uni.setClipboardData({
					data: this.ListSevent[0][0].phone,
					success: function(res) {
						// console.log(res.data)
						uni.showToast({
							title: '复制联系方式成功',
							icon: 'none',
							duration: 2000
						})
					}
				})
			},


			// 支付成功
			succeeded() {
				let openid = uni.getStorageSync('openid')
				succese({
					openid: openid
				}).then(res => {
					// console.log('支付成功', res)
					if (res.data.money > this.Price) {
						this.Lopen = false
						if (this.Lopen == false) {
							this.opiost = 1
						}
						this.ckan = 2
						this.opiostA = 1
						RandomMatching({
							openid: openid
						}).then(res => {
							// console.log('可爱的', res)
							this.list = res.data.data[0]
						})
					} else {
						setTimeout(() => {
							this.Lopen = false
						}, 2000)
						uni.showToast({
							title: '支付失败',
							icon: 'none'
						}, 2000)
					}
				})
			},

			// 支付失败
			fail() {
				this.Lopen = false
				if (this.Lopen == false) {
					this.opiost = 1
				}
			},

			// 5元
			ckakan() {
				let membership_points = uni.getStorageSync('membership_points')
				let openid = uni.getStorageSync('openid')
				if (openid) {
					// this.Towad()
					if (membership_points < 50) {
						this.opiostA = 2
						this.opiost = 1
					} else if (membership_points >= 50) {
						this.opiost = 1
						this.opiostA = 1
					}
				} else {
					setTimeout(() => {
						uni.switchTab({
							url: '/pages/tabber/My/My'
						})
					}, 1500)
					uni.showToast({
						title: '请先登录',
						icon: 'none'
					})
				}
			},
			// 五元筛选
			fiveYuan() {
				let openid = uni.getStorageSync('openid')
				let minage = uni.getStorageSync('minage')
				let maxage = uni.getStorageSync('maxage')
				let minhight = uni.getStorageSync('minhight')
				let maxhight = uni.getStorageSync('maxhight')
				if (openid) {
					let sexA = ''
					if (this.sex == '男') {
						sexA = 1
					} else if (this.sex == '女') {
						sexA = 0
					}
					if (minage == '不限') {
						minage = ''
					}
					if (maxage == '不限') {
						maxage = ''
					}
					if (minhight == '不限') {
						minhight = ''
					}
					if (maxhight == '不限') {
						maxhight = ''
					}
					AdvancedSearch({
						"openid": openid,
						"city": this.city,
						"sex": String(sexA),
						"minage": String(minage),
						"maxage": String(maxage),
						"constellation": this.constellation,
						"minheight": String(minhight),
						"maxheight": String(maxhight),
						"zodiac": this.zodiac,
					}).then(rop => {

						if (rop.data.code == 1) {
							this.opiost = 9
						} else {
							this.ListSevent = rop.data.list

							// this.list = rop.data.data[0][0]
							// this.lepa = rop.data.data[1][0]
							uni.showToast({
								title: '请刮开刮刮卡查看信息'
							})
							this.opiost = 1
							this.disabled = false
						}
						// this.opiost = 1
						// if (membership_points < 50) {
						// 	this.opiostA = 2
						// 	// this.opiost = 1
						// 	console.log('aa')
						// } else if (membership_points >= 50) {
						// 	this.opiostA = 1
						// 	console.log('mmm')
						// }
					})
				} else {
					setTimeout(() => {
						uni.switchTab({
							url: '/pages/tabber/My/My'
						})
					}, 1500)
					uni.showToast({
						title: '请先登录',
						icon: 'none'
					})
				}
			},


			// 支付购买
			Towad() {
				this.ckan = 2
				let openid = uni.getStorageSync('openid')
				let membership_points = uni.getStorageSync('membership_points')
				if (membership_points < 20) {
					this.ckan = 3
					RechargePurchase({
						openid: openid,
						money: 2
					}).then(res => {
						this.Price = res.data.money
						// console.log('购买', res)
						this.leng = true

						if (this.leng == true) {
							this.opiost = 999
						}
						this.money = res.data.url

					})
				} else if (membership_points >= 20) {
					this.ckan = 2
				}
			},
			// 2元
			dianjichakan() {
				let membership_points = uni.getStorageSync('membership_points')
				let openid = uni.getStorageSync('openid')
				if (openid) {
					// this.Towad()
					if (membership_points < 20) {
						this.ckan = 3
					} else if (membership_points >= 20) {
						this.ckan = 2
					}
				} else {
					setTimeout(() => {
						uni.switchTab({
							url: '/pages/tabber/My/My'
						})
					}, 1500)
					uni.showToast({
						title: '请先登录',
						icon: 'none'
					})
				}

			},
			// 复制
			copy() {
				setTimeout(() => {
					this.leng = false
					if (this.leng == false) {
						this.opiost = 1
					}
				}, 2000)
				setTimeout(() => {
					this.Lopen = true
					if (this.Lopen == true) {
						this.opiost = 999
					}
				}, 5000)
				uni.setClipboardData({
					data: this.money,
					success: function(res) {
						// console.log(res.data)
						uni.showToast({
							title: '复制成功,请去浏览器进行支付',
							icon: 'none',
							duration: 1000
						})

					}
				})
			},
			// 个人信息
			Mycomahe() {
				let openid = uni.getStorageSync('openid')
				QueryMyInformation({
					openid: openid
				}).then(res => {
					// console.log(res.data.data[0].membership_points)
					//我的积分
					if (res.nopoint == 0) {
						this.membership_points = 0
					} else {
						this.membership_points = res.data.data[0].membership_points
						uni.setStorageSync('membership_points', this.membership_points)
					}
				})
			},
			// 花费2元
			wuyuan() {
				let membership_points = uni.getStorageSync('membership_points')
				let openid = uni.getStorageSync('openid')
				// RechargePurchase({
				// 	openid: openid,
				// 	money: 2
				// }).then(rs => {
				// 	console.log('aaaadd',rs)
				// 	this.leng = true
				// })
				this.Towad()
			},
			// 花费20积分
			Two() {
				this.Mycomahe()
				let membership_points = uni.getStorageSync('membership_points')
				let openid = uni.getStorageSync('openid')
				RechargePurchase({
					openid: openid,
					money: 2
				}).then(res => {
					// console.log('购买', res)
					this.money = res.data.url
					if (membership_points >= 20) {
						RandomMatching({
							openid: openid
						}).then(res => {
							this.paea = false
							// console.log('可爱的', res)
							this.list = res.data.data[0][0]
							this.lepa = res.data.data[1][0]
							this.ckan = 2
							// console.log('hhhh', this.list)
						})
					} else {
						this.paea = true
						uni.showToast({
							title: '积分不足，请登陆官网个人中心操作获取积分',
							icon: 'none'
						})
					}



				})
			},
			// 5元支付
			payment() {
				let membership_points = uni.getStorageSync('membership_points')
				let openid = uni.getStorageSync('openid')
				RechargePurchase({
					openid: openid,
					money: 5
				}).then(res => {
					this.leng = true

					if (this.leng == true) {
						this.opiost = 999
					}
					// console.log('购买', res)
					this.money = res.data.url
					// this.disabled = false
					// if (membership_points >= 50) {
					// 	RandomMatching({
					// 		openid: openid
					// 	}).then(res => {
					// 		console.log('可爱的', res)
					// 		this.list = res.data.data[0][0]
					// 		this.lepa = res.data.data[1][0]
					// 		console.log('hhhh', this.list)
					// 		this.opiostA = 1
					// 	})
					// }
				})
			},
			// 50积分查看
			wuchakan() {
				let openid = uni.getStorageSync('openid')
				let membership_points = uni.getStorageSync('membership_points')
				if (this.aebad == true) {

					RechargePurchase({
						openid: openid,
						money: 5
					}).then(res => {
						if (membership_points >= 50) {
							this.fiveYuan()
						} else {
							uni.showToast({
								title: '积分不足'
							})
							this.opiostA = 2
						}
					})
				} else {

					RechargePurchase({
						openid: openid,
						money: 5
					}).then(res => {
						if (membership_points >= 50) {
							RandomMatching({
								openid: openid
							}).then(rop => {

								this.ListSevent = rop.data.data
								uni.showToast({
									title: '请刮开刮刮卡查看信息'
								})
								this.opiost = 1
								this.disabled = false

								// console.log('hhhh', this.list)
							})
						} else {
							uni.showToast({
								title: '积分不足'
							})
							this.opiostA = 2
						}
					})

				}

				// }
			},

			// 刮刮乐
			init_blow() {
				this.is_show_blow = true;
			},
			comple(e) {

				this.kopaea = true
			},
			seatShow: function() {

			},
			// 匹配和高级搜索切换
			dianji(e) {
				let openid = uni.getStorageSync('openid')
				let membership_points = uni.getStorageSync('membership_points')
				this.show = e
				if (this.show == 1) {

					ConditionsHaveBeenAdded({
						openid: openid
					}).then(res => {
						// console.log('条件', res)
						this.screen = res.data.list[0]
						// console.log('s', this.screen)
						if (this.screen.sex == '0') {
							this.screen.sex = '女'
						} else if (this.screen.sex == '1') {
							this.screen.sex = '男'
						}
						this.age = this.screen.age
						this.city = this.screen.city
						this.constellation = this.screen.constellation
						this.height = this.screen.height
						this.sex = this.screen.sex
						this.zodiac = this.screen.zodiac
					})
				}
			},
			// 添加筛选
			opentis() {
				let openid = uni.getStorageSync('openid')
				if (openid) {
					uni.navigateTo({
						url: '/pagesOnw/choice/choice'
					})
				} else {
					setTimeout(() => {
						uni.switchTab({
							url: '/pages/tabber/My/My'
						})
					}, 1500)
					uni.showToast({
						title: '请先登录',
						icon: 'none'
					})
				}

			},
			// 发布
			wancheng() {
				let openid = uni.getStorageSync('openid')
				if (openid) {
					uni.navigateTo({
						url: '/pagesOnw/PublishInformation/PublishInformation'
					})
				} else {
					setTimeout(() => {
						uni.switchTab({
							url: '/pages/tabber/My/My'
						})
					}, 1500)
					uni.showToast({
						title: '请先登录',
						icon: 'none'
					})
				}

			}
		},
	}
</script>

<style lang="scss">
	page {

		background: #F6F7FB;
	}

	.content {
		width: 750rpx;
		height: calc((100vh) - (100rpx));
	}

	.leadn {
		width: 155rpx;
		height: 22rpx;
		background: linear-gradient(90deg, #FFDF43 0%, rgba(255, 237, 148, 0.57) 63%, rgba(255, 255, 255, 0) 100%);
	}

	.top-A {
		position: relative;
		display: flex;
		align-items: flex-end;
		/* justify-content: center; */
		width: 155rpx;
		height: 106rpx;
		// margin-right: 200rpx;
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
		width: 155rpx;
		height: 106rpx;
		// margin-right: 200rpx;
	}

	.top-B text {
		position: absolute;
		left: 0;
		font-size: 30rpx;
		font-weight: bold;
	}


	.playerBox {}

	.bg_color {
		filter: blur(810rpx);
		-webkit-filter: blur(15rpx);
	}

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
		margin: 0 10rpx 20rpx 10rpx;
	}

	/* 刮刮乐 */
	// .canvasView {
	// 	width: 702rpx;
	// 	height: 246rpx;

	.imgbox {
		position: relative;
		// margin-top: 100rpx;
		width: 702rpx;
		height: 246rpx;
		background-color: #eee;

		.canvas1 {
			position: absolute;
			left: 0;
			top: 0;
			width: 702rpx;
			height: 246rpx;
		}
	}

	// }
</style>
