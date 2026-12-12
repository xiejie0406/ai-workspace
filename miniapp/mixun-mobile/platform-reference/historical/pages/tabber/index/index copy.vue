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
				<view class="absolute top190 left25">
				<!-- #endif -->
				<!-- #ifdef MP-TOUTIAO -->
				<view class="absolute top120 left25">
				<!-- #endif -->
					<view class="relative">
						<image src="../../../static/image/index/beijing2.png" mode="" class="w702 h286"></image>
						<view class="absolute top78 left146">
							<text class="fs24 cfff">发布你的信息，试试你与另一半的缘分</text>
							<view class="w390 h86 br54 rowjcic mt34 cfff" style="background: rgba(255,255,255,0.2);"
								v-if="user_status==1" @click="chehui">
								已发布消息
							</view>
							<view class="w390 h86 br54 rowjcic mt34" style="background-color: #FFDF43; "
								@click="wancheng" v-else>
								发布消息
							</view>

						</view>
					</view>
				</view>
				<view class="absolute w702 rowjbic top500 left0" style="padding: 0 30rpx; width: 750rpx;">
					<view :class="show == 0 ? '_ta':'_tb'" @click="dianji(0)">
						
						<text>缘分交友</text>
					</view>
					<view :class="show == 1 ? '_ta':'_tb'" @click="dianji(1)">
					
						<text class="absolute">高级搜索</text>
					</view>
				</view>
				
				<view class="w702 h62 br14" style="margin: -34rpx auto 34rpx;">
					<view class="pl16 pr15 pb10 c999 crowic fs26">
						<!-- <text>密询仅提供信息,对方是否通过好友验证不可预知</text>
						<text>请在申请好友时备注来自密询。已消耗积分不做退回</text> -->
						<text>请不要随意向陌生人透露个人财产收入等信息，谨防诈骗</text>
					</view>
				</view>
				
				<view class="w-100 rowjcic mb20">
					<text class="fwb fs42" v-show="show == 0">缘分对象</text>
					<text class="fwb fs42" v-show="show == 1">精准筛选</text>
				</view>
				
				<randomFriend :spendObj="spendObj" :isEmpty="isEmpty" :mask="mask" @handleStat="handleStat"></randomFriend>
				<view v-if="show == 1">
					<searchFilter ref="queryFilters" :clickNum="clickNum" @querys="setQuerys"></searchFilter>
				</view>
				
				<template v-if="!isEmpty">
					<view class="w530 h98 rowjcic br49" v-if="show == 0 && ckantwo == 1"
						style="margin: 100rpx auto 0; background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);">
						<text @click="twoquery()">查看下一位</text>
					</view>
					<view class="w530 h98 rowjcic br49" v-if="show == 0 && ckantwo == 0"
						style="margin: 100rpx auto 0; background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);">
						<text @click="openAnswer(20)">消耗20积分查看资料</text>
					</view>
					<view class="w530 h98 rowjcic br49" v-show="show == 1 && ckanfive==0"
						style="margin: 100rpx auto 0; background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);">
						<text @click="openAnswer(50)">消耗50积分查看资料</text>
					</view>
					<view class="w530 h98 rowjcic br49" v-show="show == 1 && ckanfive==1"
						style="margin: 100rpx auto 0; background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);">
						<text @click="fivequery">查看下一位</text>
					</view>

					<view class="w-100 rowjcic mt18 fs26 c999" v-show="show == 0">
						<text>消耗20积分查看用户资料</text>
					</view>
					<view class="w-100 rowjcic mt18 fs26 c999" v-show="show == 1">
						<text>50积分查看高级筛选用户</text>
					</view>
				</template>
			</view>
		</view>
		
		<answer v-if="showAnswer" 
			:show="showAnswer" 
			:uid="answerUid" 
			:type="answerType"
			@jumpQues="jumpUserInfo"
			@showUserInfo="showUserInfo"
			@closeAnswer="closeAnswer" />
		<!-- #ifdef APP-PLUS -->
		<u-popup v-model="showPrivacy" mode="center" border-radius="32">
			<view class="pt48 pb30 pl40 pr40 w680">
				<view class="fs36 tc fwb">用户协议与隐私政策</view>
				<view class="mt30" style="width: 100%;">
					欢迎来到密询</br>
					我们非常重视您的隐私和个人信息保护。
					在您使用密询App的过程中，我们会对您的部分个人信息进行收集和使用。</br>
					1.在您同意App隐私政策后，我们将进行收集SDK的初始化工作，会收集您的设备信息、网络信息、IP、IMSI、IMEI、设备序列号、MAC地址以保障App正常数据统计和安全风控。</br>
					2.未经您的同意，我们不会从第三方获取、共享或对外提供您的信息。</br>
					3.您可以访问、更正、删除您的个人信息，我们也将提供注销、投诉方式。
				</view>
				<view class="mt20 fwb">
					您可以阅读完整版
					<view @click="toUserPrivacy" style="color: #8f60fc;display: inline-block;">《用户协议》</view>和
					<view @click="toPrivacy" style="color: #8f60fc;display: inline-block;">《隐私政策》</view>
					来了解详细信息。
				</view>
				<view class="mt36 mb20">
					<button class="pt24 pb24 br10" style="background: #8f60fc;color: #fff;"
						type="default" 
						@click="init"
					>同意</button>
					<button class="pt20 pb20 br10" style="background: transparent;color: #8f60fc;"
						type="default" 
						@click="quitApp"
					>拒绝</button>
				</view>
				
			</view>
		</u-popup>
		<!-- #endif -->
		<!-- <u-modal v-model="showLogin" content="请先登录" @confirm="wxlogin"></u-modal> -->
	</view>
</template>

<script>
	import answer from '@/components/answer.vue'
	import randomFriend from '@/components/find/random.vue'
	import searchFilter from '@/components/find/filter.vue'
	import aylottery from '@/components/ay-lottery/ay-lottery.vue';
	import { login } from '@/api/login.js'
	import {
		ConditionsHaveBeenAdded,
		RandomMatching,
		RechargePurchase,
		OrderSucceeded,
		AdvancedSearch,
		QueryMyInformation,
		succese,
		MateSelection,
		fiveView,
		twoView,
		jumpView,
		addStat
	} from '@/api/publishdata.js'
	export default {
		components: {
			aylottery,answer,randomFriend,searchFilter
		},
		data() {
			return {
				showPrivacy: false,
				spendObj: {},//随机拿到的用户信息
				user_status: 0, //是否发布信息1是开放，0是关闭
				opentwo: null, //2元查询到的用户openid
				openfive: null, //5元查询到的用户openid
				ckantwo: 0, //20积分按钮
				ckanfive: 0, //50积分按钮
				
				age: '', //年龄
				city: '', //地址
				constellation: '', //星座
				height: '', //身高
				sex: '', //性别
				zodiac: '', //生肖
				
				show: 0,//0缘分交友，1高级查询
				Hight: '',
				
				showAnswer: false,//答题界面
				answerUid: null,//问答所属uid
				answerType: 0,//用户查看的是50积分还是20积分
				showLogin: false,
				isEmpty: true,//是否是空的
				mask: true,//蒙版
				isFristLogin: null,//首次登录 1-代表新注册
				queryParams: {},//高级查询择偶条件
				clickNum: 0,
				isAgree: null,
				code: '',
				integral: 0//我的积分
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
		onLoad(options) {
			
			if(options.scene){
				uni.setStorageSync("shareUid", options.scene)
			}
			if(!uni.getStorageSync('token')){
				// #ifdef APP-PLUS
					// this.showPrivacy = true
					// uni.hideTabBar()
				// #endif
				// this.load()
				return false
			}else{
				// this.init()
			}
		},
		onShow() {
			if(uni.getStorageSync('token')){
				this.init()
			}
		},
		methods: {
			handleStat(eventType){
				var pages = getCurrentPages() // 获取栈实例
				let currentRoute = pages[pages.length - 1].route;
				if(eventType){
					addStat({ eventType: eventType, pageFrom: currentRoute }).then((res) => {
						console.log(res)
					})
				}
			},
			quitApp(){
				switch (uni.getSystemInfoSync().platform) {
				    case 'android':
				        plus.runtime.quit();
				    break;
				    case 'ios':
				        plus.ios.import('UIApplication').sharedApplication().performSelector('exit');
				    break;
				}
				console.log('退出登录')
			},
			init(){
				this.showLogin = false
				this.showPrivacy = false
				uni.showTabBar()
				this.Mycomahe()
			},
			async load() {
				const lores = await uni.login()
				console.log(lores)
				this.code = lores[1].code
				this.showLogin = true
			},
			wxlogin(){
				uni.login({
					success: (r) => {
						let obj = {
							code: r.code
						}
						// login(obj).then((res) => {
						// 	uni.setStorageSync("token", res.data.token)
						// 	this.isFristLogin = res.data.regFlag
						// 	this.init()
						// })
					}
				})
			},
			getPhoneNumber(e){
				let obj = {
					code: this.code,
					encryptedData: e.detail.encryptedData,
					iv: e.detail.iv
				}
				login(obj).then((res) => {
					uni.setStorageSync("token", res.data.token)
					this.isFristLogin = res.data.regFlag
					this.init()
				})
				
			},
			// 隐私政策用户协议
			toPrivacy(){
				uni.navigateTo({
					url: '/pagesOnw/home/privacy'
				})
			},
			// 用户协议
			toUserPrivacy(){
				uni.navigateTo({
					url: '/pagesOnw/home/home'
				})
			},
			//问答关闭回调
			closeAnswer(val){
				this.showAnswer = false;
				this.answerUid = null;
				if(val === 50){
					this.fivequery();
				}else{
					this.twoquery();
				}
				uni.showTabBar()
			},
			//开启问答
			openAnswer(val){
				if(this.integral < val){
					this.$u.toast('积分不足，请先获取积分');
					return false
				}
				if(val === 50){
					this.answerUid = this.openfive;
				}else{
					this.answerUid = this.opentwo;
				}
				this.showAnswer = true;
				this.answerType = val;
			},
			//问答正确或无问答回调：消费积分查看信息
			showUserInfo(val){
				if(val === 50){
					this.fiveYuan();
				}else{
					this.Two();
				}
				this.showAnswer = false;
				this.answerUid = null;
				uni.showTabBar()
			},
			//跳过问答处理
			jumpUserInfo(val){
				let targetUid = null
				if(val === 50){
					targetUid = this.openfive
				}else{
					targetUid = this.opentwo
				}
				if(targetUid){
					jumpView({ targetUid: targetUid }).then((res) => {
						this.spendObj = res.data.userinfo
						this.mask = false
						if(val == 50){
							this.ckanfive = 1
						}else{
							this.ckantwo = 1
						}
					}).catch((res) => {
						this.spendObj = {}
						this.mask = true
						if(val == 50){
							this.ckanfive = 0
						}else{
							this.ckantwo = 0
						}
					})
				}
				this.showAnswer = false;
				this.answerUid = null;
				uni.showTabBar()
			},
			setQuerys(args){
				this.queryParams = args
				this.fivequery()
				// if(this.user_status == 1 || this.isFristLogin == 1){
				// 	this.fivequery()
				// }else{
				// 	uni.showToast({
				// 		title: '需发布自己的信息才可以查看其他用户',
				// 		icon: 'none'
				// 	})
				// }
			},
			//50积分查看(花积分)
			fiveYuan() {
				fiveView({ targetUid: this.openfive }).then(res => {
					this.spendObj = res.data.userinfo
					this.spendObj.conditions = res.data.userSpouseConfig
					this.mask = false
					this.ckanfive = 1
				}).catch(() => {
					this.spendObj = {}
					this.mask = true
					this.ckanfive = 0
				})
			},
			//50积分查询
			fivequery() {
				AdvancedSearch(this.queryParams).then((res) => {
					// 1是开放，0是关闭
					if(res.data.userStatus == 1){
						this.spendObj = res.data
						this.openfive = res.data.uid
						
						this.ckanfive = 0
						this.mask = true
					}else{
						this.spendObj = {}
						this.mask = false
						this.ckanfive = 1
						uni.showToast({
							title: res.msg,
							icon: 'none'
						})
					}
					this.isEmpty = false
				}).catch(() => {
					this.isEmpty = true
					this.spendObj = {}
				})
			},
			//20积分查询
			twoquery() {
				var that = this
				RandomMatching().then(res => {
					if(res.data.userStatus == 1){
						this.spendObj = res.data
						that.opentwo = res.data.uid
						that.ckantwo = 0
						that.mask = true
					}else{
						this.spendObj = {}
						that.ckantwo = 1
						uni.showToast({
							title: res.msg,
							icon: 'none'
						})
					}
					this.isEmpty = false
				}).catch(() => {
					this.isEmpty = true
					this.spendObj = {}
				})
			},
			// 花费20积分
			Two() {
				twoView({ targetUid: this.opentwo }).then((res) => {
					this.spendObj = res.data.userinfo
					this.spendObj.conditions = res.data.userSpouseConfig
					this.mask = false
					this.ckantwo = 1
				}).catch(() => {
					this.spendObj = {}
					this.mask = true
					this.ckantwo = 0
				})
			},
			// 匹配和高级搜索切换
			dianji(e) {
				this.show = e
				if(this.show == 0){
					this.twoquery()
					// if(this.user_status == 1 || this.isFristLogin == 1){
					// 	this.twoquery()
					// }else{
					// 	uni.showToast({
					// 		title: '需发布自己的信息才可以查看其他用户',
					// 		icon: 'none'
					// 	})
					// }
				}else{
					this.clickNum ++ 
				}
				// if (this.show == 1) {
				// 	this.fivequery()
				// } else {
				// 	this.twoquery()
				// }
			},
			getValue(val){
				if(val){
					this.$refs.queryFilters.getFilters()
				}
			},
			// 个人信息
			Mycomahe() {
				QueryMyInformation().then(res => {
					if (res.data.userinfo) {
						this.user_status = res.data.userinfo.userStatus
						this.integral = res.data.userWalletBalance.freePoints + res.data.userWalletBalance
							.rechargePoints
						if(this.user_status == 1){//1是开放，0是关闭
							if(this.show == 0){
								// this.twoquery()
							}else{
								// this.fivequery()
							}
						}else{
							if(this.isFristLogin == 1){
								// this.twoquery()
							}else{
								// uni.showToast({
								// 	title: '需发布自己的信息才可以查看其他用户',
								// 	icon: 'none'
								// })
								this.isEmpty = true
								this.spendObj = {}
							}
						}
					}
				}).catch(() => {})
			},

			// 发布
			wancheng() {
				this.handleStat('main_send_page')
				uni.navigateTo({
					url: '/pagesOnw/PublishInformation/PublishInformation'
				})
			},
			//撤回
			chehui(){
				uni.navigateTo({
					url: '/pagesOnw/Mydeile/opeia'
				})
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

	._ta {
		width: 200rpx;
		height: 80rpx;
		background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);
		display: flex;
		border-radius: 80rpx;
		justify-content: center;
		align-items: center;
		// border: 2rpx solid #ccc;
		font-weight: bold;
		font-size: 30rpx;
	}

	._tb {
		width: 200rpx;
		height: 80rpx;
		display: flex;
		border-radius: 80rpx;
		justify-content: center;
		align-items: center;
		border: 2rpx solid #ccc;
		font-weight: bold;
		font-style: 30rpx;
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
		margin-right: 20rpx;
		// margin: 0 10rpx 20rpx 10rpx;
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

	// ._blur {
	// 	width: 100%;
	// 	height: 100%;
	// 	position: absolute;
	// 	z-index: 10;
	// 	// box-shadow: 0 1rpx 4rpx 0 rgba(0,0,0,.16);
	// 	top: 0;
	// 	left: 0;
	// 	backdrop-filter: blur(30rpx);
	// }
	._qingkong{
		width: 106rpx;
		height: 66rpx;
		background: #FFDF43;
		border-radius: 33rpx;
		display: flex;
		justify-content: center;
		align-items: center;
		margin-left: 20rpx;
		font-size: 28rpx;
		font-family: PingFang SC-Bold, PingFang SC;
		font-weight: bold;
		color: #000000;
	}
</style>
