<template>
	<view>
		<view class="content">
			<view class="h176 relative">
				<!-- <image src="../../static/image/tabBer/beijing3.png" mode="" </image> -->
				<image src="../../../static/image/see/beijing3.png" mode="" class="w-100 h676" v-show="showA == false">
				</image>
				<image src="../../../static/image/see/beijing3.png" mode="" class="w-100" style="height: 100vh;"
					v-show="showA == true"></image>
				<view class="fs36 fwb absolute w-100 h176  rowjcic relative fixed z-99" :style="{top: `${Hight}rpx`}"
					v-show="showA ==true">
					<text>已查看</text>
				</view>
				<view class=" w-100 rowjcic fs36 fwb absolute h150 top0  relative fixed z-99"
					:style="{top: `${Hight}rpx`}" v-show="showA == false">
					<image src="../../../static/image/see/beijing3.png" mode="" class="w-100 h176 relative"
						v-show="showA == false"></image>
					<view class="absolute">已查看列表 <span style="font-size: 28rpx;">（显示近一个月）</span></view>
					
				</view>
				<view class="absolute top570 left25" v-show="showA == true">
					<view class="pl60 pr60 rowjcic fs26" style="color: #A0A1B2;">
						已查看的联系方式需要自己去应用添加好友等操作，
						如在添加好友过程中发现异常信息等，请在列表里对该用户点击举报反馈给后台”。
					</view>
				</view>
				<view class="absolute top190 left25" v-show="showA == false">
					<view class="w702  br14 mb20" v-for="(item,index) in list" :key="index">
						<!-- <view class="pl25 pr22 pt24 pb20">
							<view class="rowjbic">
								<view class="rowa">
									<image :src="item.icon" mode="" class="w110 h110 br-50 mr29"></image>
									<view class="crow">
										<view class="rowa mb20">
											<text class="fs32 fwb mr10 ">{{item.nickname}}</text>
											<image src="../../../static/image/see/nv.png" mode="" class="w28 h28 "
												v-show="item.sex == 2"></image>
											<image src="../../../static/image/see/nan.png" mode="" class="w28 h28 "
												v-show="item.sex == 1"></image>
											<view class="pl13 pr13 ml3 rowic fs20 c999"
												style="background-color: #F3F3F3; height: 34rpx;">
												<text>{{item.age}}</text> · <text>{{item.city}}</text>
											</view>
										</view>
										<view class="rowic">
											<view class="pl12 pr12 h32 fs20 mr16"
												style="background: rgba(199,104,255,0.1); color: #7505B6;">
												<text>{{item.constellation}}</text>
											</view>
											<text class="fs24 c999">{{item.height}}</text>
										</view>
									</view>
								</view>
								<view class="crowjcic fs20" style="color: #147AFF; ">
									<text>自评</text>
									<text>{{item.face_score}}</text>
								</view>
							</view>
							<view class="rowjeic mt34 pb20">
								<view class=" mr88 w214 h70 br35 rowjcic fs26 c000" style="border: 1rpx solid #ddd;"
									@click="handleReport(item)">
									举报
								</view>
								<view class=" w214 h70 br35 rowjcic	"
									style="background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);"
									@click="fuphonde(item)">
									点击复制
								</view>
							</view>
						</view> -->
						<view class="listCard" :class="'card'+formatLevel(item.userinfo.memberLevel)" style="height: 277rpx;padding: 20rpx 32rpx;">
							<view class="itemGrade">
								<view>
									<image :src="item.userinfo.icon" mode="" class="w100 h100 br-50 mr24 mt10" style="border:1px solid #fff"></image>
								</view>
								<view style="flex: 1;">
									<view class="txtName">
										<view :class="'textColor'+formatLevel(item.userinfo.memberLevel)">{{item.userinfo.nickname}}</view>
										<span :class="item.userinfo.sex == 1 ? 'men' : 'women'"><i></i>{{item.userinfo.age}}</span>
									</view>
									<view class="txtGrade">
										<i v-if="formatLevel(item.userinfo.memberLevel) > 0" :class="'iconGrade'+formatLevel(item.userinfo.memberLevel)"></i>
										<text :class="'textColor0'+formatLevel(item.userinfo.memberLevel)">
											{{formatLevelTxt(item.userinfo.memberLevel)}}
										</text>
									</view>
									<view class="txtDes h28" :class="formatLevel(item.userinfo.memberLevel) > 1 ? 'textColor'+formatLevel(item.userinfo.memberLevel) : ''">
										<text v-if="formatCity(item.userinfo.city,1)">城市：{{formatCity(item.userinfo.city,1)}}</text>
										<text v-if="item.userinfo.constellation">星座：{{item.userinfo.constellation}}</text>
										<text v-if="item.userinfo.height">身高：{{item.userinfo.height}}CM</text>
									</view>
									<view class="btnBox">
										<view class="btnReport" :style="formatLevel(item.userinfo.memberLevel) > 1 ? 'color:#fff':''" @click="handleReport(item)">举报</view>
										<view class="btnCopy" @click="fuphonde(item.userinfo)">点击复制</view>
									</view>
								</view>
							</view>
							<view class="itemDes" :class="formatLevel(item.userinfo.memberLevel) > 1 ? 'textColor'+formatLevel(item.userinfo.memberLevel) : ''">
								<text class="footShadow">查看时间：{{item.lookTime}}</text>
								<text class="footShadow" v-if="item.userinfo.ipCity">IP：{{item.userinfo.ipCity}}</text>
								<!-- <text v-if="item.userinfo.city">IP：{{item.userinfo.city}}</text> -->
							</view>
						</view>
					</view>
				</view>

			</view>
		</view>
		<u-popup v-model="show" mode="center" :closeable="true" close-icon="close-circle" width="588rpx"
			close-icon-size="34rpx">
			<view class="pt32 fwb mb36 rowjcic">
				<text>举报</text>
			</view>
			<view class=" crowic pl39 pr39 pb62 fs28">
				<text>对方信息有误，觉得受到欺骗？举报
					后官方会审核此用户，在此期间该用
					户会被下架，请您静候处理结果</text>
			</view>
			<view class="pl39 pr39">
				<input type="text" placeholder="请输入举报的原因" :value="modea" @input="Indea" class="br10 h70 pl20 bcf7f6fa">
			</view>
			<view class="rowjbic pl39 pr39 pb20 mt20">
				<view class="w200 h80 bcf7f6fa c999 br20 rowjcic" @click="guanbi">
					取消
				</view>
				<view class=" c000 w200 h80 c000 br20 rowjcic"
					style="background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);" @click="jubao">
					举报
				</view>
			</view>
		</u-popup>
	</view>
</template>

<script>
	import {
		PurchasedInformation,
		report, addStat
	} from '@/api/publishdata.js'
	export default {
		mounted() {
			uni.getSystemInfo({
				success: (res) => {
					// console.log('高',res)
					this.Hight = res.safeArea.top
				}
			})
		},
		data() {
			return {
				showA: true,
				modea: '',
				Hight: '',
				show: false,
				list: [

				],
				pead: '',
			}
		},
		onLoad() {
	
		},
		onShow() {
			let token = uni.getStorageSync('token')
			if (!token) {
				this.showA = true
			} else {
				// 查询已购买信息列表
				PurchasedInformation().then(res => {
					 // console.log('列表', res)
					this.list = res.data

					if (this.list != []) {
						this.showA = false
					} else {
						this.showA = true
					}
					// console.log(this.list)
				})
			}
		},
		methods: {
			// 0-1普通，2-8白银，9-13黄金，14-16黑金
			formatLevel(val){
				if(val < 2){
					return 0
				}else if(val < 9){
					return 1
				}else if(val < 14){
					return 2
				}else{
					return 3
				}
			},
			formatLevelTxt(val){
				if(val < 2){
					return '普通用户'
				}else if(val < 9){
					return '白银会员'
				}else if(val < 14){
					return '黄金会员'
				}else{
					return '黑金会员'
				}
			},
			formatCity(val,index){
				if(val && val.indexOf('-') > -1){
					let arr = val.split('-')
					if(index == 1 && arr[index] == '市辖区'){
						return arr[0]
					}else{
						return arr[index]
					}
				}else{
					return ''
				}
			},
			fuphonde(item) {
				// console.log(item);
				let _this = this;
				uni.setClipboardData({
					data: item.phone,
					success: function(res) {
						// console.log(res.data)
						_this.handleStat('re_copy')
						uni.showToast({
							title: '复制联系方式成功',
							icon: 'none',
							duration: 2000
						})
					}
				})
			},

			// 监听输入框的内容
			Indea(e) {
				// console.log(e.detail.value)
				this.modea = e.detail.value
			},
			// 点击取消关闭
			guanbi() {
				this.show = false
			},
			jubao() {
				if (this.modea == '') {
					uni.showToast({
						title: '请输入举报原因',
						icon: 'none'
					})
				} else {
					report({
						"addBlacklist": true,
						"detail": this.modea,
						"reportedUid": this.pead.targetUid,
					}).then(re => {
						// console.log(re)
						setTimeout(() => {
							this.show = false
						}, 2000)
						uni.showToast({
							title: '举报申请中',
							icon: 'none',
							duration: 2000
						})
					})
				}
			},
			// 举报
			handleReport(item) {
				this.show = true
				this.pead = item
			},
			handleStat(eventType){
				var pages = getCurrentPages() // 获取栈实例
				let currentRoute = pages[pages.length - 1].route;
				if(eventType){
					addStat({ eventType: eventType, pageFrom: currentRoute }).then((res) => {

					})
				}
			},
		},
	}
</script>

<style>
	page {

		background: #F6F7FB;
	}

	.content {
		width: 100%;
		height: calc((100vh) - (100rpx));
	}
</style>
<style lang="less" scoped>
	.listCard{
		.itemGrade{
			display: flex;align-items: flex-start;justify-content: flex-start;
			padding-right: 30rpx;
			
			
			.btnBox{
				display: flex;align-items: center;justify-content: space-between;
				font-size: 24rpx;text-align: center;line-height: 57.5rpx;margin-top: 16rpx;
				position: relative;z-index: 111;
				.btnReport{
					background: url('@/static/image/card/btn_report.png') no-repeat center;
					background-size: 100%;
					color: #000;width: 170rpx;height: 57.5rpx;
				}
				.btnCopy{
					background: url('@/static/image/card/btn_copy.png') no-repeat center;
					background-size: 100%;
					color: #fff;width: 170rpx;height: 57.5rpx;
				}
			}
		}
		
	}
</style>
