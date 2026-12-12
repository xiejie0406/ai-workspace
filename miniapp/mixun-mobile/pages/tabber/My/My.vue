<template>
	<view class="myMain" :class="{'dark':isDark == 1}">

		<view class="content">
			<view class="h176 relative">
				<image src="/static/image/see/beijing3.png" mode="" class="w-100 h676"></image>
				<view class="fs36 fwb absolute top106 left339 relative">
				</view>
				
				<view class="w-100 absolute top106 rowjbic">
					<view class="pl30 pr30">
						<image :src="userInfo.icon" mode="" class="w146 h146 br-50 boxshadow" @click="modify">
						</image>
					</view>
					<view style="flex: 1;">
						<view class="fs36 nickname">{{userInfo.nickname}}</view>
						<view class="mt10" v-show="Lka">
							<u-button type="default" :custom-style="customStyle" size="mini" shape="circle" @click="toViewed">已被查看次数{{frequency}}</u-button>
						</view>
					</view>
					<view class="boxshadow w160 h60 rowjcic bcfff" style="border-radius: 30rpx 0 0 30rpx;" @click="qiandao">
						<image src="@/static/image/My/coin.png" mode="" class="w40 h40 mr22"></image>
						<text class="fs24">签到</text>
					</view>
				</view>
				<view class="absolute top290 left32 br31">
					<view class="w680 h169">
						<view class="rowjaic h169">
							<view class="w-100 rowic h169 bcfff br28 boxshadow" @click="member(2)">
								<image v-if="isDark == 1" src="@/static/image/black/icon_integral_n.png" mode="" class="w82 h82 br-50 mr32 ml32">
								</image>
								<image v-else src="@/static/image/white/icon_integral_n.png" mode="" class="w82 h82 br-50 mr32 ml32">
								</image>
								<view class="crowjbic">
									<text class="fs40" style="color: #8f60fc;">{{integral}}</text>
									<text class="mt10">我的积分</text>
								</view>
							</view>
							<!-- <view class="xian">
							</view> -->
							<view class="w-100 rowic h169 bcfff br28 boxshadow ml20" @click="member(0)">
								<image v-if="isDark == 1" src="@/static/image/black/icon_member_n.png" mode="" class="w82 h82 br-50 mr32 ml32">
								</image>
								<image v-else src="@/static/image/white/icon_member_n.png" mode="" class="w82 h82 br-50 mr32 ml32">
								</image>
								<view class="crowjbic">
									<text class="fs40" style="color: #8f60fc;">{{membership}}</text>
									<text class="mt10">会员等级</text>
								</view>
							</view>
						</view>
					</view>
				</view>
				<view class="w680" style="margin: -230rpx auto 0;padding-bottom: 20rpx;">
					<!-- <image src="../../../static/image/My/qiandao.png" mode="" class="w680 h135 br28 boxshadow" @click="qiandao">
					</image> -->
					<view class="redPackBox br28" @click="drawRed">
						<image src="../../../static/image/My/redbg.png" />
                        <view v-if="!wechatEnabled" class="supplierTip">微信红包封面（暂未启用）</view>
						<!-- <view class="cons tips">送你一个微信红包封面</view>
						<view class="cons btn" @click="drawRed">立即领取</view> -->
					</view>
					<view class="w680 br31 bcfff mt10 mb20 boxshadow">
						<view class="fs36 fwb pt30 pl40">我的工具</view>
						<view class="pt20 pb20 pl20 pr20" style="flex-wrap: wrap;display: flex;align-items: center;justify-content: flex-start;">
							<!-- #ifdef MP-WEIXIN || APP-PLUS || H5 -->
							<view class="lineItem" @click="invitation">
								<image v-if="isDark == 1" src="../../../static/image/black/icon_reward_n.png" mode="" class="w72 h72"></image>
								<image v-else src="../../../static/image/white/icon_reward_n.png" mode="" class="w72 h72"></image>
								<view class="fs26 label">邀请奖励</view>
							</view>
							<!-- #endif -->
							<!-- 1开放 0关闭 -->
							<view class="lineItem" v-if="user_status == 0" @click="Republish">
								<image v-if="isDark == 1" src="../../../static/image/black/icon_edit_n.png" mode="" class="w72 h72"></image>
								<image v-else src="../../../static/image/white/icon_edit_n.png" mode="" class="w72 h72"></image>
								<view class="fs26 label">重新发布信息</view>
							</view>
							<view class="lineItem" v-if="user_status == 1" @click="chexiao(list)">
								<image v-if="isDark == 1" src="../../../static/image/black/icon_edit_n.png" mode="" class="w72 h72"></image>
								<image v-else src="../../../static/image/white/icon_edit_n.png" mode="" class="w72 h72"></image>
								<view class="fs26 label">撤销发布信息</view>
							</view>
							<view class="lineItem" @click="news" style="position: relative;">
								<u-badge v-if="isUnRead" :is-dot="true" type="error" :absolute="true" :offset="[-5,0]"></u-badge>
								<image v-if="isDark == 1" src="../../../static/image/black/icon_message_n.png" mode="" class="w72 h72"></image>
								<image v-else src="../../../static/image/white/icon_message_n.png" mode="" class="w72 h72"></image>
								<view class="fs26 label">消息</view>
							</view>
							<!-- #ifdef MP-WEIXIN || APP-PLUS || H5 -->
							<view class="lineItem" @click="recharge(0)">
								<image v-if="isDark == 1" src="@/static/image/black/icon_recharge_n.png" mode="" class="w72 h72"></image>
								<image v-else src="@/static/image/white/icon_recharge_n.png" mode="" class="w72 h72"></image>
								<view class="fs26 label">充值中心</view>
							</view>
							<view class="lineItem" @click="question">
								<image v-if="isDark == 1" src="@/static/image/black/icon_interlocution_n.png" mode="" class="w72 h72"></image>
								<image v-else src="@/static/image/white/icon_interlocution_n.png" mode="" class="w72 h72"></image>
								<view class="fs26 label">问答设置</view>
							</view>
							<!-- #endif -->
							<!-- #ifdef MP-WEIXIN || APP-PLUS || H5 -->
							<view class="lineItem" @click="setting">
								<image v-if="isDark == 1" src="@/static/image/black/icon_setting_1.png" mode="" class="w72 h72"></image>
								<image v-else src="@/static/image/white/icon_setting_1.png" mode="" class="w72 h72"></image>
								<view class="fs26 label">设置</view>
							</view>
							<!-- #endif -->
						</view>
					</view>
				</view>
			</view>
		</view>
		
		<u-popup mode="center" v-model="isQRCode" :mask-close-able="false" :closeable="true" @close="closeQrcode">
			<view class="bcfff pt80 pl40 pr40 pb40 br20">
				<canvas v-show="!qrcodeUrl" id="qrcode" canvas-id="qrcode" :style="{ width: `${size}px`, height: `${size}px` }"></canvas>
				<img v-if="qrcodeUrl" 
					:show-menu-by-longpress="true"
					:src="qrcodeUrl" 
					:style="{ width: `${size}px`, height: `${size}px`}"
					>
				<view class="rowjc mt40" @click="saveQrcode" >
					<!-- #ifdef MP-WEIXIN -->
					长按二维码操作
					<!-- #endif -->
					<!-- #ifdef APP-PLUS -->
					保存图片
					<!-- #endif -->
				</view>
			</view>
		</u-popup>
		
		<u-modal v-model="showToViewed" 
			:content="contentViewed" 
			:mask-close-able="true"
			:show-cancel-button="true"
			@cancel="cancelViewed"
			@confirm="confirmViewed"
		></u-modal>
		
		<u-popup v-model="showLogin" mode="center" class="666" border-radius="32" @close="closeLogin">
			<!-- #ifdef MP-WEIXIN || H5 -->
			<loginPop v-if="showLogin" @loginSuccess="loginSuccess" />
			<!-- #endif -->
			<!-- #ifdef MP-TOUTIAO || APP-PLUS -->
			<telLoginPop v-if="showLogin" @loginSuccess="loginSuccess" />
			<!-- #endif -->
		</u-popup>
	</view>
</template>

<script>
import { supplierEnabled, showSupplierDisabled } from '@/utils/runtime.js'
	// import {
	// 	GetMobileNumber,
	// 	AuthorizedLogin,
	// 	Getunionid
	// } from '../../../api/Lany.js'
	// import {
	// 	QueryMyInformation,
	// 	integral,
	// 	Viewed,
	// 	Withdrawal
	// } from '@/api/PublishPersonalInformation.js'
	import { mapGetters,mapState } from 'vuex'
	import loginPop from '@/components/login.vue'
	import telLoginPop from '@/components/telLogin.vue'
	import { login } from '@/api/login.js'
	import { unreadNearbyTalk } from '@/api/nearby.js'
	import { NewsList,QueryMyInformation, integralCheckin,getRedPack,Viewed,addStat } from '@/api/publishdata.js'
	import uQRCode from '../../../uni_modules/Sansnn-uQRCode/components/u-qrcode/common/u-qrcode.js';
	export default {
		components:{ loginPop, telLoginPop },
		data() {
			return {
				customStyle: {
					color: '#8f60fc',
					background: 'transparent',
					fontSize: '30rpx',
					padding: 0
				},
				userInfo: {},
				integral: 0, //我的积分
				membership: 0, //会员等级
				
				size: 200,
				uqrcode: null,
				QRCode: '111',
				ctx: null,
				isQRCode: false,
				qrcodeUrl:'',
				tempQrcode: '',
				Lka: false,
				order: 1,
				constellation: '', //星座
				city: '', //城市
				zodiac: '', //生肖
				sex: '', //性别

				phone: null,
				age: '', //年龄
				face_score: '', //自评
				height: '', //身高
				// 次数
				frequency: 0,
				lllla: true,
				code: '',
				avatarUrl: '',
				leaep: true,
				list: [],
				user_status: null,
				isUnRead: false,
				sysType: '',
				showToViewed: false,
				contentViewed: '需要花费10积分查看，是否继续？',
				showLogin: false,
				platformType: 'weixin',
				unreadNum: 0,
				timer: null
			}
		},
		computed:{
			...mapGetters(['isDark']),
            wechatEnabled() { return supplierEnabled('wechat') }
		},
		async onLoad() {
			// #ifdef MP-WEIXIN
            if (!supplierEnabled('wechat')) return
			const lores = await uni.login()

			this.code = lores.code || ''
			// #endif
		},
		onShow() {
			this.$tools.setThemeStyle(this.isDark)
			this.$store.dispatch('app/updateHideTabbar', 1);
			uni.showTabBar()
			this.sysType = uni.getSystemInfoSync().platform
			// #ifndef H5
			// this.wxLogin()
			// #endif
			
			if(!uni.getStorageSync('token')){
				// #ifdef APP-PLUS
					uni.navigateTo({
						url: "/pagesOnw/login/login"
					})
				// #endif
				// #ifndef APP-PLUS
					this.showLogin = true
					uni.hideTabBar()
					return false
				// #endif
			}else{
				this.getNews()
				this.getUserInfo()
			}
			// #ifndef APP-PLUS
			this.getPlatform()
			// #endif
		},
		onHide(){
			this.clearTimer()
		},
		watch:{
			isQRCode(val){
				this.qrcodeUrl = ''
			}
		},
		onReady() {
			this.ctx = uni.createCanvasContext('qrcode');
		},
		methods: {
			clearTimer(){
				clearInterval(this.timer)
				this.timer = null
			},
			setUnreadTimer(){
				let _this = this
				this.timer = setInterval(() => {
					_this.getUnreadNums()
				},1000)
			},
			getUnreadNums(){
				return this.$store.dispatch('chatMsg/refreshUnreadMsgnums').catch(() => {})
			},
			getNewsNum(){
				unreadNearbyTalk().then((res) => {
					this.unreadNum = res.data.unreadNum
					if(this.unreadNum > 0){
						uni.setTabBarBadge({
							index: 1,
							text: String(this.unreadNum)
						})
					}else{
						uni.removeTabBarBadge({
							index: 1
						})
					}
				}).catch(() => {})
			},
			getPlatform(){
				let _this = this
				uni.getProvider({
					service: 'oauth',
					success: function (res) {
						if (~res.provider.indexOf('toutiao')) {
							_this.platformType = 'toutiao'
						}else if(~res.provider.indexOf('weixin')){
							_this.platformType = 'weixin'
						}
					}
				});
			},
			previewImg(){
				uni.previewImage({
					urls: [this.qrcodeUrl]
				})
			},
			getPhoneNumber(e){
                if (!supplierEnabled('wechat')) { showSupplierDisabled(); return }
				let shareUid = uni.getStorageSync('shareUid')
				let obj = {
					code: this.code,
					encryptedData: e.detail.encryptedData,
					iv: e.detail.iv,
					shareUid: shareUid ? shareUid : 0//默认0
				}
				login(obj).then((res) => {
					uni.removeStorage({
						key: 'shareUid',
						success: function (res) {

						}
					});
					uni.setStorageSync("token", res.data.token)
					this.getUserInfo()
				})
				
			},
			closeLogin(){ uni.showTabBar() },
			loginSuccess(){
				this.showLogin = false
				uni.showTabBar()
				this.getUserInfo()
			},
			closeQrcode(){
				uni.showTabBar()
			},
			drawRed() {
                if (!supplierEnabled('wechat')) { uni.showToast({title:'微信红包封面暂未启用',icon:'none'}); return }
				// this.QRCode = 'https://support.weixin.qq.com/cgi-bin/mmsupport-bin/showredpacket?receiveuri=drwgHdPLtcR&check_type=2#wechat_redirect'
				this.QRCode = ''
				getRedPack().then(res => {

						this.QRCode = res.data.redPackUrl
						uni.hideTabBar()
						this.isQRCode = true
						this.uqrcode = new uQRCode(
							{
								text: this.QRCode,
								size: this.size,
								foreground: {
								  color: '#cb9c49' // 前景色
								}
							},
							this.ctx
						);
						this.uqrcode.make();
						this.uqrcode.draw();
						setTimeout(() => {
						    uni.canvasToTempFilePath(
						        {
						            canvasId: 'qrcode',
						            fileType: 'png',
						            width: 200,
						            height: 200,
						            success: res => {
										this.tempQrcode = res.tempFilePath
						            },
						            fail: err => {

						            }
						        }, 
						    );
						}, 1000);
				}).catch((err)=>{

				})
			},
			saveQrcode(){
				if(!this.tempQrcode){
					uni.showToast({
					  title: '操作失败，请稍后再试～',
					  icon: 'none',
					  duration: 2000
					})
					return false
				}
				// #ifdef MP-WEIXIN
				this.qrcodeUrl = this.tempQrcode
				// #endif
				// #ifdef APP-PLUS
				uni.saveImageToPhotosAlbum({
				      filePath: this.tempQrcode,
				      success: function () {
						  this.isQRCode = false;
				        uni.showToast({
				          title: '保存成功',
				          icon: 'success',
				          duration: 2000
				        })
				      },
				      fail: function (err) {
				        uni.showToast({
				          title: '保存失败',
				          icon: 'none',
				          duration: 2000
				        })

				      }
				    })
				// #endif
			},
			getNews(){
				NewsList().then(res => {
					this.isUnRead = res.data.isUnRead
				}).catch(()=>{})
			},
			wxLogin() {
                if (!supplierEnabled('wechat')) { showSupplierDisabled(); return }
				uni.login({
					success: (r) => {
						let obj = {
							code: r.code
						}
						// login(obj).then((res) => {
						// 	uni.setStorageSync("token", res.data.token)
						// 	this.getUserInfo()
						// }).catch(()=>{})
						// this.$tools.axios('POST', 'user/wxlogin', obj).then(res => {
						// 	if (res.code == 0) {

						// 		uni.setStorageSync("tokenA", res.data.token)
						// 		this.getUserInfo()
						// 	} else {
						// 		this.userInfo = {}
						// 		this.$tools.showtt(res.msg)
						// 	}
						// })
					}
				})


			},
			getUserInfo() {
				let obj = {}
				QueryMyInformation().then((res) => {
					const { phone,uid } = res.data.user
					const { userStatus,memberLevel,initialized } = res.data.userinfo
					uni.setStorageSync("phone", phone)
					uni.setStorageSync("uid", uid)
					this.phone = phone
					// this.user_status = res.data.userinfo.userStatus
					this.user_status = userStatus
					this.userInfo = res.data.userinfo
					this.integral = res.data.userWalletBalance.freePoints + res.data.userWalletBalance
						.rechargePoints
					// this.membership = res.data.userinfo.memberLevel
					this.membership = memberLevel
					this.$store.dispatch('user/setInfo', res.data.userinfo);
					this.$store.dispatch('app/updateInitialized', initialized);
					this.vaekla()
					this.getNewsNum()
					this.setUnreadTimer()
				}).catch(()=>{})
				// this.$tools.axios('POST', 'user/info/me', obj).then(res => {
				// 	if (res.code == 0) {
				// 		this.userInfo = res.data.userinfo
				// 		this.integral = res.data.userWalletBalance.freePoints + res.data.userWalletBalance
				// 			.rechargePoints
				// 		this.membership = res.data.userWalletBalance.memberLevel
				// 	} else {
				// 		this.userInfo = {}
				// 		this.$tools.showtt(res.msg)
				// 	}
				// })
			},





			// 重新发布
			Republish() {
				if (this.user_status == null) {
					uni.showToast({
						icon: 'none',
						title: '请先发布您的信息'
					})
					return
				}
				uni.navigateTo({
					url: '/pagesOnw/Mydeile/Republish'
				})
			},
			// 撤销发布
			chexiao(list) {

				uni.navigateTo({
					url: '/pagesOnw/Mydeile/opeia?item=' + encodeURIComponent(JSON.stringify(list))
				})
			},




			// 签到领积分
			qiandao() {
				let obj = {}
					
				// this.$tools.axios('POST', 'task/enroll', obj).then(res => {
				integralCheckin(obj).then((res) => {
					if (res.code == 0) {
						this.getUserInfo()
						this.$tools.showtt('签到成功')
					} else {
						this.$tools.showtt(res.msg)
					}
				}).catch(()=>{})


			},
			// 会员
			member(index) {
				// #ifdef MP-WEIXIN || APP-PLUS || H5
				this.recharge(index)
					// switch(uni.getSystemInfoSync().platform){
					// 	case 'android':    
					// 		this.recharge(index)
					// 		break;    
					// 	case 'ios':   
					// 		uni.showToast({
					// 			title: '小程序暂不支持会员开通',
					// 			icon: 'none'
					// 		})
					// 		break;    
					// 	default:   
					// 		this.recharge(index)
					// 		break;
					// }
				// #endif
			},
			// 邀请奖励
			invitation() {
				// #ifdef MP-WEIXIN || APP-PLUS || H5
				uni.navigateTo({
					url: '/pagesOnw/Mydeile/invitation/invitation'
				})
				// #endif
			},
			// 消息
			news() {
				uni.navigateTo({
					url: '/pagesOnw/Mydeile/news/news'
				})
			},
			// 充值中心
			recharge(val=0) {
				let eventType = ''
				if(val == 2){//我的积分
					eventType = 'my_coin'
				}
				if(val == 0){//会员等级
					eventType = 'my_level'
				}
				this.handleStat(eventType)
				uni.navigateTo({
					url: '/pagesOnw/recharge/index?index='+val
				})
			},
			handleStat(eventType){
				var pages = getCurrentPages() // 获取栈实例
				let currentRoute = pages[pages.length - 1].route;
				if(eventType){
					addStat({ eventType: eventType, pageFrom: currentRoute }).then((res) => {

					})
				}
			},
			// 问卷回答
			question() {
				this.handleStat('set_ask_page')
				uni.navigateTo({
					url: '/pagesOnw/question/index'
				})
			},
			// 设置
			setting(){
				uni.navigateTo({
					url: '/pagesOnw/setting/index'
				})
			},
			// 信息修改
			modify() {
				uni.navigateTo({
					url: '/pagesOnw/Mydeile/modify'
				})
			},
			// 查看的次数
			vaekla() {
				Viewed().then(res => {
					this.Lka = true
					this.frequency = res.data
				}).catch(()=>{})
			},
			toViewed(){
				this.showToViewed = true
				// uni.navigateTo({
				// 	url: '/pagesOnw/record/viewed'
				// })
			},
			confirmViewed(){
				this.showToViewed = false
				uni.navigateTo({
					url: '/pagesOnw/record/viewed'
				})
			},
			cancelViewed(){
				this.handleStat('can_pay_bechecked')
			}

		},

	}
</script>

<style lang="scss" scoped>
	page {
		background: #F6F7FB;
	}
	:deep(.u-hairline-border::after) {
		border: 0px!important;
	}
	.content {
		width: 100%;
		height: 100vh;
	}

	.xian {
		width: 0px;
		height: 58rpx;
		opacity: 1;
		border: 5rpx solid #FBF7EE;
	}

	.butta {
		width: 300rpx;
		background-color: #fff;
		border-radius: 30rpx;
		height: 70rpx;
		line-height: 70rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 32rpx;
	}
	.boxshadow{
		box-shadow: 0rpx 5rpx 11rpx 2rpx rgba(255,109,154,0.08);
	}
	.lineItem{
		width: 25%;display: flex;align-items: flex-start;
		justify-content: center;flex-wrap:wrap;margin-bottom: 20rpx;margin-top: 20rpx;
		.label{
			width: 100%;text-align: center;height: 40rpx;line-height: 40rpx;margin-top: 10rpx;
		}
	}
	
	.redPackBox{
		width: 680rpx;margin: 20rpx auto 40rpx;border-radius: 20rpx;overflow: hidden;
		position: relative;font-size: 0;
		.supplierTip { position: absolute; right: 12rpx; bottom: 12rpx; font-size: 22rpx; color: #fff; background: rgba(0,0,0,.45); padding: 4rpx 12rpx; border-radius: 8rpx; }
		image{
			width: 680rpx!important;height: 156rpx!important;
		}
		// .cons{
		// 	position: absolute;left: 50%;top: 40%;
		// 	display: inline-block;
		// }
		// .tips{
		// 	font-size: 34rpx;color: #fff;
		// 	transform: translate(-50%,-100%);
		// }
		// .btn{
		// 	width: 220rpx;height: 80rpx;line-height: 80rpx;
		// 	text-align: center;transform: translate(-50%,30%);
		// 	font-size: 30rpx;color: #fff;background: #f05a49;border-radius: 8rpx;
		// }
	}
	.myMain{
		background: #FEFAFD;
		&.dark{
			background: rgba(51,51,51,0.9);
			.nickname{
				color: #fff;
			}
			.bcfff{
				background: rgba(51,51,51,0.9)!important;color: #fff;
			}
		}
	}
</style>
