<template>
	<view>
		<!-- <u-navbar title="消息" :border-bottom="false" :background="background" title-color="#fff" back-icon-color="#fff"></u-navbar> -->
		<view class="contena relative">
			<view class=" h176">
				<image src="../../../static/image/My/beijing5.png" mode="" class="w-100" style="height: 100vh;">
				</image>
				<view class="absolute top106 left30">
					<view class="fixed top106 left30 z-99">
						<image src="../../../static/image/index/fh.png" mode="" class="w36 h36 mr240" @click="fanh">
						</image>
						<text class="cfff fs36 fwb">邀请奖励</text>
					</view>
					<view class="w678 h200 bcfff mt74">
						<view class="pl62 pr30 rowjb">
							<view class="pt28">
								<image src="../../../static/image/My/wx.png" mode="" class="w142 h142 br-50 "></image>
							</view>
							<view class="pt76" @click="handleList">
								<text class="fs32 c444">已分享：</text>
								<text class="fs48 mr15" style="color: #4F60FF;">{{share_number}}</text>
								<text class="fs32 c444">人</text>
							</view>
							<view class="pt30" @click="dianji">
								<image src="../../../static/image/My/wenhao.png" mode="" class="w38 h38"></image>
							</view>
						</view>
					</view>
					<view class="mt40 w678  bcfff relative">
						<view class="absolute" style="top: -20rpx;">
							<image src="../../../static/image/index/title.png" mode="" class="h51 ml25"></image>
						</view>
						<view class="crowic">
							<view class="rowic mt84 mb55">
								<text class="fs32">提现积分奖励：</text>
								<text class="fs48" style="color: #4F60FF;">{{withdraw_points}}</text>
								<text class="fs32" style="color: #4F60FF;">积分</text>
							</view>
							<view class="crowic pb27">
								<text style="text-align: center;">邀请用户，可获得对方充值消耗的最多20%奖励。该奖励长期有效。如有变动，另行通知</text>
							</view>
						</view>
					</view>
					<view class="fenxiang" @click="opeart" v-show="!Lenp">
						分享
					</view>
					<view class="w678 " v-show="Lenp" style="margin: 20rpx auto 0;">
						<view class="w400 h400" style="margin: 40rpx auto 0;">
							<!-- <image :src="Qcode" mode="" class="w400 h400" ></image> -->
							<image show-menu-by-longpress :src="Qcode" mode="" class="w400 h400" @click="enlarge">
							</image>
						</view>
					</view>
				</view>

				<view class="absolute bottom61 left185 fs24 cfff">
					<view class="asih mb31" @click="Withdrawal">
						<text>提现</text>
					</view>
					更多操作请登陆官网www.mixun.vip
				</view>
			</view>
			<u-popup v-model="show" mode="center" :closeable="true" close-icon="close-circle" width="588rpx"
				close-icon-size="34rpx">
				<view class="pt32 mb36 rowjcic">
					<text>提现规则</text>
				</view>
				<view class="pl39 pr39 pb62 fs28">
					<!-- <web-view :src="ruleUrl" :fullscreen="false"></web-view> -->
					<!-- <iframe src="https://www.baidu.com" frameborder="0" style="width:100%;height: 300rpx;" scrolling="no"></iframe> -->
					<!-- <u-parse :html="rule"></u-parse> -->
					<!-- <text>1.首次仅20积分即可提现，仅一次
						2.消耗相应的积分即可兑换相应的金额
						3.积分来源自分享的进来的人充值后你可获得相应的20%积分
						4提现需登陆官网操作</text> -->
				</view>
			</u-popup>

			<!-- 分享 -->
			<!-- 			<u-popup v-model="Lenp" mode="bottom" height="415rpx" close-icon-size="34rpx">
				<view class="crowic iosSafe">

					<view class="fs30 pt23 mb65">
						<text>分享得分成</text>
					</view>
					<view class="mb49">
						<button class="w102 h102 br-50" >
							<image src="../../../static/image/My/wx.png" mode="" class="w102 h102 br-50"></image>
						</button>
					</view>
					<view class="w390 h98 br49 rowjcic c999" style="background-color: #ebebeb;" @click="guanbi">
						取消
					</view>
				</view>
			</u-popup> -->
			<!-- 			<u-popup v-model="leng" :mask-close-able="false" mode="center" :closeable="true" close-icon="close-circle"
				width="588rpx" close-icon-size="34rpx">
				<view class="pt32 mb36 rowjcic">
					<text>请到此网址提现</text>
				</view>
				<view class="pl39 pr39 pb62 fs28">
					<text class="fs30 huanhang">{{money}}</text>
					<view class="w-100 rowjcic" style="margin: 40rpx auto 0">
						<view class="w200 h60 br20 rowjcic" style="background-color: #FFDF43; color: 000;"
							@click="copy">
							<text>复制</text>
						</view>
					</view>

				</view>

			</u-popup> -->
			<!-- 	<u-popup v-model="saeale"  mode="center" :closeable="false" close-icon="close-circle" width="588rpx"
				close-icon-size="34rpx">
				<view class="w400 h400" style="margin: 40rpx auto 0;">
					<image :src="Qcode" mode="" class="w400 h400" @click="enlarge"></image>
				</view>
			</u-popup> -->

			<u-popup v-model="Lopen" :mask-close-able="false" mode="center" :closeable="true" close-icon="close-circle"
				width="588rpx" close-icon-size="34rpx">
				<view class="pt32 mb36 rowjcic">
					<text>是否提现成功</text>
				</view>
				<view class="pl39 pr39 pb62 fs28 rowjbic">
					<view class="w200 h60 br15 rowjcic" style="background: gainsboro ; color: #999;" @click="fail">
						提现失败
					</view>
					<view class="w200 h60 br15 rowjcic" style="background: #FFDF43; color: #000;" @click="succeeded">
						提现成功
					</view>
				</view>
			</u-popup>
			<u-popup v-model="showList" mode="center" width="588rpx" border-radius="20">
				<view style="padding: 20rpx 36rpx;">
					<view class="fs32 tc">每日邀请人数</view>
					<scroll-view scroll-y="true" style="height: 300rpx;margin-top: 20rpx;" v-if="inviteNumList.length > 0">
						<u-table>
							<u-tr class="u-tr">
								<u-th class="u-th">日期</u-th>
								<u-th class="u-th">邀请人数</u-th>
							</u-tr>
							<u-tr class="u-tr" v-for="(item,index) in inviteNumList" :key="index">
								<u-td class="u-td">{{item.date}}</u-td>
								<u-td class="u-td">{{item.inviteUserSum}}</u-td>
							</u-tr>
						</u-table>
					</scroll-view>
					<view class="fs24 tc mt60 mb60" v-else>
						暂无数据
					</view>
				</view>
			</u-popup>
		</view>
	</view>
</template>

<script>
	import {
		QuerySharing,
		share,
		QRCode,
		intarl,
		tixianguizhe,
		shareInviteList
	} from '@/api/publishdata.js'
	// import {
	// 	QuerySharing,
	// 	share,
	// 	QRCode,
	// 	intarl,
	// 	tixianguizhe
	// } from '@/api/PublishPersonalInformation.js'
	export default {
		data() {
			return {
				Lenp: false,
				showA: 99,
				Qcode: '',
				// code:"https://t7.baidu.com/it/u=4273336377,2981498573&fm=193&f=GIF",
				money: '',
				leng: false,
				withdraw_points: 0,
				share_number: 0,
				opeadn: '',
				show: false,
				Lenp: false,
				Lopen: false,
				saeale: false,
				lisaA: [{
						integral: 20,
						money: 2,
						sta: 0
					},
					{
						integral: 100,
						money: 10,
						sta: 1
					},
					{
						integral: 500,
						money: 50,
						sta: 2
					},
					{
						integral: 1000,
						money: 100,
						sta: 3
					}
				],
				mneadt: '',
				moead: '',
				rule: '',
				ruleUrl: 'http://127.0.0.1:8096/mixun/api//common/withdrawAgreement.htm',
				showList: false,
				inviteNumList: []
			}
		},
		methods: {
			handleList(){
				uni.showLoading({
					title:'正在加载中...'
				})
				shareInviteList().then((res) => {
					uni.hideLoading()
					this.showList = true
					this.inviteNumList = res.data
				}).catch(()=>{})
			},
			uqea(item) {
				console.log(item)
				this.mneadt = item
				this.showA = item.sta
			},
			// 图片预览
			enlarge() {
				const arr = []
				arr.push(this.Qcode)
				// console.log(arr)
				uni.previewImage({
					urls: arr,
					longPressActions: {
						itemList: ['保存图片'],
						success(res) {
							console.log('adasdadad', res)
							uni.downloadFile({
								url: this.Qcode,
								success(open) {
									console.log('下载', open)
								}
							})
						},
					}
				})
			},
			//获取提现规则
			getrule() {
				tixianguizhe().then(res => {
					console.log(res);
					this.rule = res.data.data[0].notice_content
				}).catch(() => {})
			},
			// 点击打开
			opeart() {
				let _this = this
				uni.getProvider({
					service: 'oauth',
					success: function (res) {
						if (~res.provider.indexOf('toutiao')) {
							uni.showToast({
								icon: 'none',
								title: '暂未开放'
							})
						}else if(~res.provider.indexOf('weixin')){
							_this.openWxQrcode()
						}
					}
				});
					
			},
			openWxQrcode(){
				uni.showToast({
					icon: 'none',
					title: '长按图片分享好友'
				})
				this.Lenp = true
				let openid = uni.getStorageSync('openid')
				QRCode().then(res => {
					// console.log('aa', res.data.memberQrcode)
					this.Qcode = res.data.qrcode
					// var op = []
					// op.push(res.data.memberQrcode)
					// console.log(op)
					// this.Qcode = op
					console.log('image', this.Qcode)
				}).catch(() => {})
			},

			// 提现失败
			fail() {
				this.Lopen = false
			},

			// 提现成功
			succeeded() {
				let openid = uni.getStorageSync('openid')
				intarl({
					"openid": openid,
					"money": this.mneadt.money
				}).then(rea => {
					console.log('提现成功', rea)
					if (rea.data.money == this.moead - this.mneadt.money) {
						console.log('aaa')
						setTimeout(() => {
							this.Lopen = false
						}, 1000)
						uni.showToast({
							title: '提现成功',
							duration: 1000,
						})

					} else {
						setTimeout(() => {
							this.Lopen = false
						}, 1000)
						uni.showToast({
							title: '提现失败'
						}, 1000)
					}
					this.Moneat()
				})
			},

			copy() {
				setTimeout(() => {
					this.leng = false
				}, 2000)
				setTimeout(() => {
					this.Lopen = true
				}, 5000)
				uni.setClipboardData({
					data: this.money,
					success: function(res) {
						// console.log(res.data)
						uni.showToast({
							title: '复制成功,请去浏览器进行提现',
							icon: 'none',
							duration: 2000
						})
					}
				})
			},
			// 提现
			Withdrawal() {
				let _this = this
				uni.getProvider({
					service: 'oauth',
					success: function (res) {
						if (~res.provider.indexOf('toutiao')) {
							uni.showToast({
								icon: 'none',
								title: '暂未开放'
							})
						}else if(~res.provider.indexOf('weixin')){
							_this.toWithdrawal()
						}
					}
				});
			},
			toWithdrawal(){
				switch(uni.getSystemInfoSync().platform){
					case 'android':    
						uni.navigateTo({
							url: '/pagesOnw/recharge/index'
						})
						break;    
					case 'ios':      
						uni.showToast({
							title: '请前往公众号或官网个人中心操作',
							icon: 'none'
						})
						break;    
					default:      
						uni.navigateTo({
							url: '/pagesOnw/recharge/index'
						})
						break;
				}
			},
			// Withdrawal() {
			// 	if (this.showA == 99) {
			// 		uni.showToast({
			// 			title: '请选择提现金额'
			// 		})
			// 	} else {
			// 		let openid = uni.getStorageSync('openid')
			// 		CashWithdrawal({
			// 			"money": this.mneadt.money,
			// 			"openid": openid
			// 		}).then(rs => {
			// 			console.log(rs)
			// 			this.moead = rs.data.money

			// 			if (rs.data.first) {
			// 				console.log('啊啊啊啊')
			// 				if (this.mneadt.money > 2) {
			// 					console.log('mmmmmmmmm')
			// 					uni.showToast({
			// 						title: '第一次提现只能提2￥',
			// 						icon: 'none'
			// 					})
			// 				}else if(this.mneadt.money = 2) {
			// 					this.leng = true
			// 					this.money = rs.data.url
			// 				}
			// 			} else if (this.withdraw_points < this.mneadt.integral) {
			// 				uni.showToast({
			// 					title: '提现积分不足'
			// 				})
			// 			} else {
			// 				this.leng = true
			// 				this.money = rs.data.url
			// 			}
			// 		})
			// 	}

			// },
			// 规则
			dianji() {
				uni.navigateTo({
					url: '/pagesOnw/home/cashout'
				})
				// this.show = true
				// this.getrule()
			},
			// 分享
			feas() {
				this.Lenp = true
				let openid = uni.getStorageSync('openid')
				QRCode().then(res => {
					// console.log('aa', res.data.memberQrcode)
					this.Qcode = res.data.qrcode
					// var op = []
					// op.push(res.data.memberQrcode)
					// console.log(op)
					// this.Qcode = op
					console.log('image', this.Qcode)
				}).catch(() => {})
			},
			//关闭
			guanbi() {
				this.Lenp = false
			},
			// 返回
			fanh() {
				uni.navigateBack(1)
			},
			Moneat() {
				let openid = uni.getStorageSync('openid')
				QuerySharing().then(res => {
					// console.log('aa', res)
					this.withdraw_points = res.data.revenuePoints
					this.share_number = res.data.shareUserCount
				}).catch(() => {})
			},
		},
		onShow() {
			this.Moneat()
		},
		onLoad() {
			
		}
	}
</script>

<style>
	.contena {
		width: 100%;
		height: 100vh;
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

	.asih {
		width: 380rpx;
		height: 102rpx;
		background: rgba(0, 0, 0, 0.26);
		border-radius: 8rpx;
		opacity: 1;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 32rpx;
		font-family: PingFang SC-Bold, PingFang SC;
		font-weight: bold;
		color: #FFFFFF;
	}

	.Box {
		width: 200rpx;
		height: 80rpx;
		border-radius: 44rpx;
		margin: 20rpx 20rpx 0 0;
		background-color: antiquewhite;
	}

	.BoxA {
		width: 200rpx;
		height: 80rpx;
		border-radius: 44rpx;
		margin: 20rpx 20rpx 0 0;
		background-color: #FFDF43;
	}
</style>
