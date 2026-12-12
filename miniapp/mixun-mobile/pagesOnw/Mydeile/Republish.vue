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
						<text class="fs36 fwb">重新发布信息</text>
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
						<view class="pl58 pr26 mt40">
							<template v-if="lepa == 0">
								<myinfo :myinfoTips="myinfoTips" @editParams="editParams"></myinfo>
							</template>
							<template v-else>
								<likeinfo @editParams="editOtherParams"></likeinfo>
							</template>
						</view>

						<view class="maesa">
							<text>您的信息越完善，越容易被别人发现和查看哦</text>
						</view>
					</view>
					<view class="mt61">
						<view class="rowjcic" v-if="lepa == 0">
							<image src="../../static/image/index/no.png" mode="" class="w32 h32" v-if="lena"
								@click="qufan"></image>
							<image src="../../static/image/index/yes.png" mode="" class="w32 h32" v-else @click="qufan">
							</image>
							<text>发布即表示阅读并同意</text><text class="" style="color: #ffd102;" @click="yonghui">《用户协议》</text>
						</view>
						<view class="Loanda" @click="releaseAll" v-if="lepa == 0">
							<text>重新发布</text>
						</view>
						<!-- <view class="Loanda" @click="release" v-show="lepa == 0">
							<text>重新发布信息</text>
						</view>
						<view class="Loanda" @click="releaseA" v-show="lepa == 1">
							<text>重新发布信息</text>
						</view> -->
					</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
	import myinfo from '@/components/release/myinfo.vue'
	import likeinfo from '@/components/release/likeinfo.vue'
	import {
		PublishPersonalInformation, MateSelection
	} from '@/api/publishdata.js'
	export default {
		components:{
			myinfo, likeinfo
		},
		data() {
			return {
				lena: true,//是否勾选用户协议
				lepa: 0,//0我的条件，1择偶条件
				myinfoParams: {},//我的条件
				likeinfoParams: {},//择偶条件
				releaseNum:0,
				myinfoTips: ''
			}
		},
		methods: {
			// 用户协议
			yonghui() {
				uni.navigateTo({
					url: '/pagesOnw/home/home'
				})
			},
			
			// 返回
			fanh() {
				// this.tools.goBack(1)
				uni.navigateBack(1)
			},
			dianji(e) {
				this.lepa = e
			},
			editParams(params){
				this.myinfoParams = Object.assign({},params)
				uni.setStorageSync('userinfo',JSON.stringify(this.myinfoParams))
			},
			editOtherParams(params){
				this.likeinfoParams = Object.assign({},params)
				uni.setStorageSync('likeinfo',JSON.stringify(this.likeinfoParams))
			},
			// 用户协议
			qufan() {
				this.lena = !this.lena
			},
			// 一起发布
			releaseAll(){
				this.releaseNum = 0
				this.release()
			},
			// 发布
			release() {
				if (this.lena == true) {
					uni.showToast({
						title: '请勾选用户协议',
						icon: 'none'
					})
					return
				} 
				const { city,sex,age,phone,smsCode } = this.myinfoParams
				if (!city) {
					this.$u.toast('请选择您的城市');
					return false
				}
				if (!sex) {
					this.$u.toast('请选择您的性别');
					return false
				}
				if (!age) {
					this.$u.toast('请选择您的年龄');
					return false
				} 
				if (!phone) {
					this.$u.toast('请输入您的手机号');
					return false
				}
				if (!this.$tools.isPhone(phone)) {
					return false
				}
				if (!smsCode) {
					this.$u.toast('请输入短信验证码');
					return false
				} 
				let args = {
					isPublish: true,
					...this.myinfoParams
				}
				PublishPersonalInformation(args).then((res) => {
					this.myinfoTips = ''
					uni.removeStorageSync('myinfoTips')
					let _this = this
					_this.releaseA()
					// setTimeout(() => {
						uni.removeStorage({
							key: 'userinfo',
							success: function (res) {
								// _this.releaseNum ++
								// if(_this.releaseNum == 2){
								// 	_this.$tools.goBack(1)
								// }
							}
						});
					// }, 650)
				}).catch((err)=>{
					if(err.msg){
						this.myinfoTips = err.msg
						uni.setStorageSync('myinfoTips',err.msg)
					}
				})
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
				MateSelection(this.likeinfoParams).then((res) => {
					let _this = this
					uni.showToast({
						title: '发布成功',
						icon: 'none',
						duration: 1000
					})
						uni.removeStorage({
							key: 'likeinfo',
							success: function (res) {
								// _this.releaseNum ++
								// if(_this.releaseNum == 2){
								// }
							}
						});
					setTimeout(() => {
						_this.$tools.goBack(1)
					}, 850)
				}).catch(()=>{})
			}
		},
		onLoad() {
			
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
