<template>
	<view :class="{'dark':isDark == 1}">
		<view class="light bgBox">
			<image class="bgtop" src="/static/image/nearby/icon_01bj.png"></image>
			<image class="bgbottom" src="/static/image/nearby/icon_02bj.png"></image>
		</view>
		<view class="content">
			<view class="headNav">
				<searchFilter ref="queryFilters" :clickNum="clickNum" @querys="setQuerys"></searchFilter>
				<view class="releaseBtn disable" v-if="user_status==1" @click="chehui">
					<image src="/static/image/index/release-btn.png" mode="" class="w30 h30 mr16"></image>
					<text>已发布信息</text>
				</view>
				<view class="releaseBtn" v-else @click="wancheng">
					<image src="/static/image/index/release-btn.png" mode="" class="w30 h30 mr16"></image>
					<text>发布信息</text>
				</view>
			</view>
			<view class="friendBox">
				<view class="title fs42 fwb">缘分交友</view>
				<view class="describe fs24 mt5">
					请不要随意向陌生人透露个人财产收入等信息，谨防诈骗
					<template v-if="user_status != 1"><br><view class="fwb tc w-100">您未填写资料，系统将不分性别推荐用户</view></template>
				</view>
				<view class="friendList" v-if="randomFriendList.length > 0">
					<template v-for="(item,index) in randomFriendList" :key="index">
<view class="friendItem" 
							:class="{'men':item.sex == 1,'women':item.sex == 2}"
							@click="handleQuery(item)"
						>
							<image :src="'/static/image/index/level_'+item.level+'.png'" mode="" class="w145 h145" :class="{'animateImgs':item.uid == spendObj.uid}"></image>
							<view class="desc">
								<view class="tag">{{item.year}}</view>
								<view class="tag" v-if="item.constellation">{{item.constellation}}</view>
							</view>
						</view>
					</template>
				</view>
				<view class="w-100 tc mt100 mb100" v-else>没有找到匹配的用户</view>
			</view>
			<!-- <view class="mt40" style="z-index: 9;position: relative;" v-if="!moreQuery"> -->
				<!-- <randomFriend :spendObj="spendObj" :isEmpty="isEmpty" :mask="mask" @handleStat="handleStat"></randomFriend>
				<view class="w530 h98 rowjcic br49" v-if="show == 0 && ckantwo == 0"
					style="margin: 100rpx auto 0; background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);">
					<text @click="openAnswer(20)">消耗20积分查看资料</text>
				</view>
				<view class="w530 h98 rowjcic br49" v-show="show == 1 && ckanfive==0"
					style="margin: 100rpx auto 0; background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);">
					<text @click="openAnswer(50)">消耗50积分查看资料</text>
				</view>
				<view class="w-100 rowjcic mt18 fs26 c333" @click="moreQuery = true">
					<text>返回</text>
				</view> -->
				<!-- <view class="w-100 rowjcic mt18 fs26 c999" v-show="show == 0">
					<text>消耗20积分查看用户资料</text>
				</view>
				<view class="w-100 rowjcic mt18 fs26 c999" v-show="show == 1">
					<text>50积分查看高级筛选用户</text>
				</view> -->
			<!-- </view> -->
		</view>
		
		<answer v-if="showAnswer" 
			:show="showAnswer" 
			:uid="answerUid" 
			:type="answerType"
			@jumpQues="jumpUserInfo"
			@showUserInfo="showUserInfo"
			@closeAnswer="closeAnswer" />
		<!-- #ifdef APP-PLUS || MP-WEIXIN || H5 -->
		<!-- 消耗积分提示 -->
		<!-- <u-popup v-model="showCostConfirm" mode="center" border-radius="32">
			<view class="pt48 pb30 pl40 pr40 w680">
				<view class="fs36 tc fwb">提示</view>
				<view class="mt30 mb30" style="width: 100%;">
					是否确认消耗20积分查看资料？
				</view>
				<view class="mt36 mb20" style="display: flex;align-items: center;justify-content: space-between;">
					<button class="pt16 pb16 br36" style="background: #8f60fc;color: #fff;width: 48%;"
						type="default" 
						@click="costConfirm"
					>确定</button>
					<button class="pt16 pb16 br36" style="background: transparent;color: #8f60fc;width: 48%;border:2rpx solid #8f60fc;box-sizing: border-box;display: block;"
						type="default" 
						@click="cancelConfirm"
					>取消</button>
				</view>
				
			</view>
		</u-popup> -->
		<u-modal ref="uModal" 
			:async-close="true" 
			:show-cancel-button="true"
			confirm-color="#8f60fc"
			v-model="showCostConfirm" 
			@confirm="costConfirm"
			@cancel="cancelConfirm"
			:content="'是否确认消耗'+formatCoin(show)+'积分查看资料？'"
		>
		</u-modal>
		<u-mask :show="showResult">
			<view v-if="!mask" class="resultCon">
				<randomFriend :spendObj="spendObj" :isEmpty="isEmpty" :mask="mask" @handleStat="handleStat"></randomFriend>
				<view class="closeBtn" @click="closeResult">关闭</view>
			</view>
			<view v-else class="animateBox">
				<image :src="'/static/image/index/level_'+spendObj.level+'.png'" class="w300 h300 animateImg"></image>
			</view>
		</u-mask>
		<!-- #endif -->
		<!-- <u-modal v-model="showLogin" content="请先登录" @confirm="wxlogin"></u-modal> -->
	</view>
</template>

<script>
import { supplierEnabled } from '@/utils/runtime.js'
	import { mapGetters,mapState } from 'vuex'
	import answer from '@/components/answer.vue'
	import randomFriend from '@/components/find/random.vue'
	import searchFilter from '@/components/find/filtersearch.vue'
	import aylottery from '@/components/ay-lottery/ay-lottery.vue';
	import { login } from '@/api/login.js'
	import { unreadNearbyTalk } from '@/api/nearby.js'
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
		addStat,
		recommendList,
		searchList
	} from '@/api/publishdata.js'
	export default {
		components: {
			aylottery,answer,randomFriend,searchFilter
		},
		data() {
			return {
				searchContent: '',
				randomFriendList: [],
				moreQuery: true,//是否显示多瓶子
				showCostConfirm: false,
				showResult: false,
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
				integral: 0,//我的积分
				unreadNum: 0,//附近说未读数量
			}
		},
		computed:{
			...mapGetters(['isDark'])
		},
		watch:{
			isDark: {
				handler(newVal,oldValue){
					if(newVal){
						this.$tools.setThemeStyle(newVal)
					}
				},
				deep: true,
				immediate: true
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
			if(uni.getStorageSync('filterparams')){
				this.getSearchList()
			}else{
				this.getRecommendList()
			}
			// this.randomFriendList = this.getRandomArr()
			if(uni.getStorageSync('token')){
				this.init()
			}
		},
		methods: {
			formatCoin(val){
				return val == 0 ? 20 : 50
			},
			handleQuery(item){
				// if(this.user_status != 1){//1已发布
				// 	this.$u.toast('请先发布信息～');
				// 	return false
				// }
				if(this.show == 1){//高级搜索
					this.openfive = item.uid
				}else{
					this.opentwo = item.uid
				}
				this.spendObj = Object.assign({},item)
				uni.hideTabBar()
				this.showCostConfirm = true
			},
			costConfirm(){
				this.showCostConfirm = false
				
				if(this.show == 1){//高级搜索
					this.openAnswer(50)
					// this.fiveYuan()
				}else{
					this.openAnswer(20)
					// this.Two()
				}
			},
			cancelConfirm(){
				uni.showTabBar()
				this.showCostConfirm = false
				this.clear()
			},
			closeResult(){
				this.showResult = false
				this.cancelConfirm()
			},
			clear(){ 
				this.mask = true
				this.opentwo = null
				this.openfive = null
				this.spendObj = {}
				if(this.show == 1){//高级搜索
					this.getSearchList()
				}else{
					this.getRecommendList()
				}
			},
			getRandomArr(arr){
				//取[min, max)之间的随机整数
				// Math.floor(Math.random() * (max - min) ) + min
				let max = this.show == 1 ? 9 : 5
				let min = this.show == 1 ? 5 : 1
				let date = new Date()
				arr.forEach((item) => {
					let level = Math.floor(Math.random() * (max - min)) + min
					let year = date.getFullYear()
					item.level = level
					item.year = year - Number(item.age)
				})
				return arr
			},
			getRecommendList(){
				this.show = 0
				recommendList().then((res) => {
					this.randomFriendList = this.getRandomArr(res.data)
					this.isEmpty = false
				}).catch(() => {
					this.randomFriendList = []
					this.isEmpty = true
				})
			},
			getSearchList(){
				let querys = Object.values(this.queryParams)
				this.show = querys.length == 0 ? 0 : 1
				searchList(this.queryParams).then((res) => {

					this.randomFriendList = this.getRandomArr(res.data)
					this.isEmpty = false
				}).catch((err) => {

					this.randomFriendList = []
					this.isEmpty = true
				})
			},
			addFilters(){
				uni.navigateTo({
					url: '/pagesOnw/choice/choice'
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
			// quitApp(){
			// 	switch (uni.getSystemInfoSync().platform) {
			// 	    case 'android':
			// 	        plus.runtime.quit();
			// 	    break;
			// 	    case 'ios':
			// 	        plus.ios.import('UIApplication').sharedApplication().performSelector('exit');
			// 	    break;
			// 	}
			// 	console.log('退出登录')
			// },
			init(){
				this.showLogin = false
				this.showCostConfirm = false
				uni.showTabBar()
				this.Mycomahe()
			},
			async load() {
                if (!supplierEnabled('wechat')) { this.showLogin = true; return }
				const lores = await uni.login()

				this.code = lores.code || ''
				this.showLogin = true
			},
			// wxlogin(){
			// 	uni.login({
			// 		success: (r) => {
			// 			let obj = {
			// 				code: r.code
			// 			}
			// 			// login(obj).then((res) => {
			// 			// 	uni.setStorageSync("token", res.data.token)
			// 			// 	this.isFristLogin = res.data.regFlag
			// 			// 	this.init()
			// 			// })
			// 		}
			// 	})
			// },
			// getPhoneNumber(e){
			// 	let obj = {
			// 		code: this.code,
			// 		encryptedData: e.detail.encryptedData,
			// 		iv: e.detail.iv
			// 	}
			// 	login(obj).then((res) => {
			// 		uni.setStorageSync("token", res.data.token)
			// 		this.isFristLogin = res.data.regFlag
			// 		this.init()
			// 	})
				
			// },
			// // 隐私政策用户协议
			// toPrivacy(){
			// 	uni.navigateTo({
			// 		url: '/pagesOnw/home/privacy'
			// 	})
			// },
			// // 用户协议
			// toUserPrivacy(){
			// 	uni.navigateTo({
			// 		url: '/pagesOnw/home/home'
			// 	})
			// },
			//问答关闭回调
			closeAnswer(val){
				this.showAnswer = false;
				this.answerUid = null;
				if(val === 50){
					// this.fivequery();
					this.getSearchList()
				}else{
					this.getRecommendList()
					// this.twoquery();
				}
				uni.showTabBar()
			},
			//开启问答
			openAnswer(val){

				if(this.integral < val){
					this.$u.toast('积分不足，请先获取积分');
					uni.showTabBar()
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
				// this.fivequery()
				this.getSearchList()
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
				let _this = this
				fiveView({ targetUid: this.openfive }).then(res => {
					// console.log(res)
					_this.showResult = true
					setTimeout(() => {
						_this.spendObj = res.data.userinfo
						_this.spendObj.conditions = res.data.userSpouseConfig
						_this.mask = false
					},1800)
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
				let _this = this
				twoView({ targetUid: this.opentwo }).then((res) => {
				// 	console.log(res)
					_this.showResult = true
					setTimeout(() => {
						_this.spendObj = res.data.userinfo
						_this.spendObj.conditions = res.data.userSpouseConfig
						_this.mask = false
					},1800)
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
					// this.twoquery()
					this.getRecommendList()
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
					// this.getRandomArr()
					this.$refs.queryFilters.getFilters()
				}
			},
			// 个人信息
			Mycomahe() {
				QueryMyInformation().then(res => {
					if (res.data.userinfo) {
						this.getNewsNum()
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

<style scoped lang="scss">
	page {
		background: #F6F7FB;
	}
	.dark{
		background: rgba(51,51,51,1);height: 100vh;
		.content{
			.friendBox{
				background: rgba(51,51,51,0.9);border: 2rpx solid #898587;
				.describe{
					color: #999;
				}
			}
		}
	}
	$bgPreUrl: '@/static/image/gifs/';
	@mixin setMoveStyle() {
	  background-size: 80%;
	  background-repeat: no-repeat;
	  background-position: center;
	}
	.animateBox{
		width: 680rpx;height: 680rpx;
		position: absolute;top: 50%;left: 50%;
		transform: translate(-50%,-50%);
		display: flex;align-items: center;justify-content: center;
		background: url('@/static/image/gifs/1.png');
		@include setMoveStyle();
		animation: loading_gif 1.8s steps(10) 0s infinite both;
		@keyframes loading_gif {
		    $len: 10; //逐帧动画画面自由10张图
		    @for $i from 1 through $len {
		      #{10 * $i}% {
		        background-image: url(#{$bgPreUrl}#{$i}.png);
		        @include setMoveStyle();
		      }
		    }
		}
		@keyframes loading_img {
			0% {
				transform: scale(0);
			}
			50% {
				transform: scale(1) rotate(0deg);
			}
			60% {
				transform: scale(1) rotate(15deg);
			}
			70% {
				transform: scale(1) rotate(0deg);
			}
			80% {
				transform: scale(1) rotate(-15deg);
			}
			90% {
				transform: scale(1) rotate(0deg);
			}
			100% {
				transform: scale(1) rotate(15deg);
			}
		}
		@keyframes loading_imgs {
			0% {
				transform: scale(1) rotate(0deg);
			}
			33% {
				transform: scale(1) rotate(-15deg);
			}
			66% {
				transform: scale(1) rotate(15deg);
			}
			99% {
				transform: scale(1) rotate(0deg);
			}
			100% {
				transform: scale(1) rotate(0deg);
			}
		}
		.animateImg{
			animation: loading_img 1.8s infinite both;
		}
		.animateImgs{
			animation: loading_imgs 1.8s infinite both;
		}
	}
	.resultCon{
		position: absolute;top: 50%;left: 50%;
		transform: translate(-50%,-50%);
		.closeBtn{
			width: 160rpx;height: 80rpx;line-height: 80rpx;text-align: center;
			margin: 50rpx auto;
			background: url('@/static/image/btns/btn_bg_white.png') no-repeat center;
			background-size: 100%;
		}
	}
	.content {
		width: 750rpx;
		height: calc((100vh) - (100rpx));
		.headNav{
			.searchBox{
				margin-left: 0;margin-right: 20rpx;
			}
			.releaseBtn{
				width: 240rpx;height: 68rpx;border-radius: 34rpx;
				background: #9A06F0;color: #fff;flex-shrink: 0;
				display: flex;align-items: center;justify-content: center;
				&.disable{
					background: rgba(154, 6, 240, 0.05);
				}
			}
		}
		.friendBox{
			background: #fff;position: relative;z-index: 9;
			width: 92%;margin: 26rpx auto;padding: 32rpx 24rpx;box-sizing: border-box;
			border-radius: 20rpx;
			.title{
				color: #9A06F0;
			}
			.describe{
				color: #7B8192;
			}
			.friendList{
				width: 100%;display: flex;align-items: center;flex-wrap: wrap;
				.friendItem{
					width: 145rpx;height:145rpx;margin: 21rpx 21rpx 0 0;position: relative;
					display: flex;align-items: center;justify-content: center;
					.desc{
						position: absolute;top: 4rpx;right: 12rpx;
						font-size: 20rpx;display: flex;flex-wrap: wrap;
						.tag{
							width: 100%;text-align: right;
						}
					}
					&:nth-child(4n){
						margin-right: 0;
					}
					&.men{
						background: url('@/static/image/index/levelbg_men.png') no-repeat center;
						background-size: 100%;
					}
					&.women{
						background: url('@/static/image/index/levelbg_women.png') no-repeat center;
						background-size: 100%;
					}
				}
			}
		}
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
