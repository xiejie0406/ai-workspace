<template>

	<view class="shareMain">
		<!-- <view class="topNav">
			<view class="backIcon">
				<u-icon name="arrow-left" size="30"></u-icon>
			</view>
			<view class="tc">邀请奖励</view>
		</view> -->
		<u-navbar back-text="返回" title="邀请奖励"></u-navbar>
		<view class="shareBox" id="htmlCanvas">
			<image :src="shareBgImg" mode="widthFix" class="sharebg"></image>
			<view class="ruleIcon" v-if="!shareLoading">
				<u-icon name="question-circle" size="50" color="#fff"></u-icon>
			</view>
			<view class="userBox">
				<view class="avatar">
					<image :src="userInfo.icon" mode="" class="w80 h80 br-50 "></image>
				</view>
				<view class="titleName">{{userInfo.nickname}}</view>
				<view class="titleName white ml10">邀请你</view>
			</view>
			<view class="inviteMsg">
				<view class="titleName white">加入</view>
				<view class="titleName">{{groupName}}圈子</view>
				<view class="titleEn ml20">INVITES<br>YOU OVER</view>
			</view>
			<view class="shareMsg">{{description}}</view>
			<view class="codeBox">
				<image :src="qrcodeImg" mode="" class="w300 h300"></image>
				<!-- <image show-menu-by-longpress :src="Qcode" mode="" class="w300 h300" @click="imgPreview"></image> -->
			</view>
			<view class="countBox">
				<template v-if="!shareLoading">
					<view class="countItem">
						<view class="num"><view class="fs60 big">{{shareNumber}}</view>人</view>
						<view>已分享</view>
					</view>
					<view class="countItem">
						<view class="num"><view class="fs60 big">{{withdrawPoints}}</view>积分</view>
						<view>提现积分奖励</view>
					</view>
				</template>
				<template v-else>
					<view>快分享给你的好友吧～</view>
				</template>
			</view>
		</view>
		<view class="btnBox">
			<!-- #ifdef APP-PLUS || H5 -->
            <view class="shareBtn" @click="canvas.downImg">立即分享</view>
            <!-- #endif -->
            <!-- #ifdef MP-WEIXIN -->
            <view class="shareBtn" @click="shareWechatPoster">生成邀请海报</view>
            <canvas canvas-id="mixun-invite-canvas" style="position:absolute;left:-9999px;top:-9999px;width:600px;height:900px"></canvas>
            <!-- #endif -->
			<!-- <view class="withdrawBtn" @click="toWithdrawal">立即提现</view> -->
		</view>
	</view>

</template>

<script module="canvas" lang="renderjs">
	import html2canvas from "html2canvas"
	export default {
		data() {
			return {}
		},
		methods: {
			downImg(e, ownerVm){
				window.scrollTo(0,0)
				ownerVm.callMethod('showShare')
				setTimeout(() => {
					const dom = document.querySelector('#htmlCanvas')
					html2canvas(dom,{
						allowTaint: true,
						useCORS: true,
						width: dom.offsetWidth,
						height: dom.offsetHeight,
						scrollX: 0,
						scrollY: 0,
						x: 0,
						y: 0,
						foreignObjectRendering: false
					}).then((canvas) => {
						// const image = new Image();
						// image.setAttribute('crossorigin','anonymous')
						// const imgUrl = canvas.toDataURL('image/jpeg')
						// ownerVm.callMethod('receive',imgUrl)
						ownerVm.callMethod('receive',canvas.toDataURL('image/jpeg',1.0))
					}).catch((err)=>{
						ownerVm.callMethod('showToast',`生成图片失败，请重试，${err}`)

					})
				},500)
			}
		}
	}
</script>

<script>
import { runtime, localResource } from '@/utils/runtime.js'
import { createWechatPoster } from '@/utils/share-poster.js'

	import {
		QuerySharing,
		share,
		QRCode,
		intarl,
		tixianguizhe,
		shareInviteList,
		QueryMyInformation
	} from '@/api/publishdata.js'
	import { base64ToPath } from "image-tools"
	export default {
		data() {

			return {
				Qcode: null,

				ruleUrl: runtime.apiBase + 'common/withdrawAgreement.htm',
				showList: false,
				inviteNumList: [],
				userInfo: {},
				groupId: 0,
				groupName: '',
				description: '',
				withdrawPoints: 0,
				shareNumber: 0,
				imgUrl: '',
				shareBgImg: localResource('api/profile/upload/2023/12/06/%E5%BE%AE%E4%BF%A1%E5%9B%BE%E7%89%87_20231206113044_20231206113157A001.jpg'),//require('@/static/image/My/sharebg.jpg'),
				qrcodeImg: localResource('api/profile/upload/2023/12/06/%E5%BE%AE%E4%BF%A1%E5%9B%BE%E7%89%87_20231206113055_20231206113247A002.png'),//require('@/static/image/My/downloadQrcode.jpg'),
				shareLoading: false
			}

		},

		methods: {
            async shareWechatPoster() {
                if (this.shareLoading) return
                this.shareLoading = true
                try { this.saveImage(await createWechatPoster(this)) }
                catch (_) { this.shareLoading = false; this.showToast('海报资源未就绪或生成失败，请配置资源后重试') }
            },
			showShare(callback){
				this.shareLoading = true
				this.showToast('图片正在生成中...')
				callback()
			},
			showToast(content){
				uni.showToast({
					title: content,
					icon: 'none',
					duration: 2000
				})
			},
			receive(val){
				let _this = this
				this.imgUrl = val.replace(/[\r\n]/g,'')
				setTimeout(() => {
					const url = _this.imgUrl
					base64ToPath(url).then(path => {
						_this.saveImage(path)
					}).catch(error => {
						_this.shareLoading = false
						console.error('图片临时路径转换出错了：'+error)
					})
				}, 500);
			},
			saveImage(path){
				let _this = this
				uni.saveImageToPhotosAlbum({
					filePath: path,
					success() {
						_this.showToast('保存图片到本地相册成功')
						_this.shareLoading = false

					},
					fail() {
						_this.showToast('保存图片到本地相册失败')
						_this.shareLoading = false

					}
				})
			},
			getUserInfo() {
				QuerySharing().then(res => {
					this.withdrawPoints = res.data.revenuePoints
					this.shareNumber = res.data.shareUserCount
				}).catch(() => {})
				QueryMyInformation().then((res) => {
					this.userInfo = res.data.userinfo

				}).catch(()=>{})
			},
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

			// 图片预览

			imgPreview() {

				const arr = []

				arr.push(this.Qcode)

				// console.log(arr)

				uni.previewImage({

					urls: arr,

					longPressActions: {

						itemList: ['保存图片'],

						success(res) {

							uni.downloadFile({

								url: this.Qcode,

								success(open) {

								}

							})

						},

					}

				})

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
				// uni.showToast({
				// 	icon: 'none',
				// 	title: '长按图片分享好友'
				// })
				// this.Lenp = true
				// let openid = uni.getStorageSync('openid')
				QRCode().then(res => {
					// console.log('aa', res.data.memberQrcode)
					this.Qcode = res.data.qrcode
					// var op = []
					// op.push(res.data.memberQrcode)
					// console.log(op)
					// this.Qcode = op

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

					if (rea.data.money == this.moead - this.mneadt.money) {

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

			// 规则

			dianji() {
				uni.navigateTo({
					url: '/pagesOnw/home/cashout'
				})

			},

			// 分享

			feas() {

				// this.Lenp = true

				// QRCode().then(res => {

				// 	this.Qcode = res.data.qrcode

				// 	console.log('image', this.Qcode)

				// }).catch(() => {})

			},

			// 返回

			back() {

				uni.navigateBack(1)

			},

		},

		onShow() {
			this.openWxQrcode()
			this.getUserInfo()

		},

		onLoad(e) {

			this.groupId = e.id
			this.groupName = e.name
			this.description = e.description

		}

	}

</script>



<style lang="scss" scoped>

	.shareMain{
		background: rgba(0,0,0,0.5);
		width: 100%;min-height: 100vh;
		.titleName{
			font-weight: 800;font-size: 48rpx;
			font-style: italic;
			position: relative;
			color: #FFD1FC;
			text-shadow: 0rpx 6rpx 0rpx #000000;
			-webkit-text-stroke: 0.6rpx #000000;
			text-stroke: 0.6rpx #000000;
			&::before{
				content: attr(text);position: absolute;z-index: 10;
				color: #FAD0C6;
				// background: linear-gradient(55deg, #FFD1FC 0%, #FAD0C6 100%);
				-webkit-background-clip: text;
				-webkit-text-fill-color: transparent;
				text-shadow: none;
			}
			&.white{
				color: #fff;
			}
		}
		.titleEn{
			font-size: 30rpx;
			font-weight: 800;
			font-style: italic;
			color: #FFC427;
			text-shadow: 0rpx 6rpx 0rpx #6140D5;
		}
		.topNav{
			position: relative;color: #fff;height: 60rpx;
			.backIcon{
				position: absolute;left: 0;top: 0;
			}
		}
		.shareBox{
			background: #fff;position: relative;
			width: 680rpx;margin: 0 auto;border-radius: 30rpx;
			overflow: hidden;height: 1120rpx;
			.sharebg{
				width: 100%;position: absolute;left: 0;top: 0;z-index: 1;
			}
			.ruleIcon,.userBox,.inviteMsg,.shareMsg,.codeBox,.countBox{
				position: absolute;z-index: 2;color: #fff;
			}
			.ruleIcon{
				right: 30rpx;top: 28rpx;
			}
			.userBox{
				top: 40rpx;left: 30rpx;height: 80rpx;width: 100%;
				display: flex;align-items: center;justify-content: flex-start;
				.avatar{
					margin-right: 20rpx;border-radius: 100%;
					border: 1px solid #6140D5;font-size: 0;
				}
				
			}
			.inviteMsg{
				top: 100rpx;left: 30rpx;height: 120rpx;
				display: flex;align-items: center;justify-content: flex-start;
				.titleName{
					flex-shrink: 0;display: flex-wrap;max-width: 320rpx;
					overflow: hidden;white-space: nowrap;text-overflow: ellipsis;
				}
			}
			.shareMsg{
				top: 220rpx;left: 30rpx;
				width: calc(100% - 60rpx);
			}
			.codeBox{
				bottom: 206rpx;left: 30rpx;
			}
			.countBox{
				bottom: 0;left: 0;height: 200rpx;color: #000;
				display: flex;align-items: center;justify-content: flex-start;
				padding: 20rpx 30rpx;width: 100%;box-sizing: border-box;
				.countItem{
					font-size: 24rpx;color: #ABABB8;
					.num{
						display: flex;align-items: center;justify-content: flex-start;
						color: #363A53;
						.big{
							color: #6C53DB;margin-right: 10rpx;font-weight: 500;
						}
					}
				}
				.countItem + .countItem{
					margin-left: 40rpx;
				}
			}
		}
		.btnBox{
			width: 100%;line-height:114rpx;font-size: 32rpx;color: #fff;text-align: center;
			margin-top: 53rpx;padding-bottom: 20rpx;
			.shareBtn{
				width: 440rpx;height: 114rpx;margin: 0 auto;
				background: url('@/static/image/My/shareBtnbg.png') no-repeat;
				background-size: 100%;font-weight: 600;
			}
			.withdrawBtn{
				text-decoration: underline;
			}
		}
	}

</style>
