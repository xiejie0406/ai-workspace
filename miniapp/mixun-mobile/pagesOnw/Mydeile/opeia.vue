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
						<view class="pl58 pr26 mt40">
							<template v-if="lepa == 0">
								<myinfo :isDisabled="true"></myinfo>
							</template>
							<template v-else>
								<likeinfo :isDisabled="true"></likeinfo>
							</template>
						</view>

						<view class="maesa">
							<text>您的信息越完善，越容易被别人发现和查看哦</text>
						</view>
					</view>
					<view class="mt61">
						<view class="Loanda" @click="releaseAll" v-if="lepa == 0">
							<text>撤回</text>
						</view>
						<!-- <view class="Loanda" @click="release" v-show="lepa == 0">
							<text>撤回我的条件</text>
						</view>
						<view class="Loanda" @click="releaseA" v-show="lepa == 1">
							<text>撤回择友条件</text>
						</view> -->
					</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script>
	import {
		Withdrawal,MateSelection
	} from '@/api/publishdata.js'
	import myinfo from '@/components/release/myinfo.vue'
	import likeinfo from '@/components/release/likeinfo.vue'
	export default {
		components:{
			myinfo, likeinfo
		},
		data() {
			return {
				order: 2,
				phone: '', //手机号
				lena: true,
				lepa: 0,
				uead: false,
				zeoea: [],
				releaseNum: 0
			}
		},
		methods: {
			// 返回
			fanh() {
				uni.navigateBack(1)
			},
			dianji(e) {
				this.lepa = e
			},
			// 用户协议
			qufan() {
				this.lena = !this.lena
			},
			// 一起撤销
			releaseAll(){
				this.releaseNum = 0
				this.release()
			},
			//撤销 发布
			release() { 
				let _this = this
				Withdrawal({ userStatus: 0,isPublish: false }).then(res => {
					_this.releaseA()
					uni.removeStorage({
						key: 'userinfo',
						success: function (res) {
							// _this.releaseNum ++
							// if(_this.releaseNum == 2){
							// 	_this.$tools.goBack(1)
							// }
							// uni.navigateBack({
							// 	delta:1
							// })
							
						}
					});
					
				}).catch((err)=>{

				})
			},
			//撤销 择偶条件
			releaseA(){
				let _this = this
				MateSelection({
					"city":'',
					"sex": '',
					"age": '',
					"constellation": '',
					"height": '',
					"zodiac": '',
				}).then((res) => {
					uni.showToast({
						title: '撤回成功',
						icon: 'none',
						duration: 1000
					})
						uni.removeStorage({
							key: 'likeinfo',
							success: function (res) {
								
							}
						});
					setTimeout(() => {
						_this.$tools.goBack(1)
					}, 850)
				}).catch((err)=>{

				})
			}

		},
		onLoad(data) {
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
