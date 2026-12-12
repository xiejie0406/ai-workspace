<template>
	<!-- 缘分交友 -->
	<view class="mainCard">
		<!-- 没有有缘对象时显示 -->
		<template v-if="showEmpty">
			
			<view>
				<view class="w702 h246 bcfff br14 rowjcic fs26 c999" style="margin: 34rpx auto 0;">
					<text>暂时没有找到有缘人</text>
				</view>
			</view>
		</template>
		<view style="position: relative;" v-else>
			<!-- 蒙版不是首次登录，支付积分前显示 -->
			<view class="_blur" v-if="showMask" @click="handleStat('touch_gaosi')"></view>
			<view class="playerBox" v-if="params">
				<view>
					<view class="w702  br14 mb20 paea  " style="margin: 0 auto 20rpx; ">
						<!-- <view class="pl25 pr22 pt24 pb20">
							<view class="rowjbic">
								<view class="rowa">
									<image :src="params.icon" mode="" class="w110 h110 br-50 mr29"></image>
									<view class="crow">
										<view class="rowa mb20">
											<text class="fs32 fwb mr10 ">{{params.nickname}}</text>
											<image src="/static/image/see/nv.png" mode="" class="w28 h28 "
												v-show="params.sex == 2"></image>
											<image src="/static/image/see/nan.png" mode="" class="w28 h28 "
												v-show="params.sex == 1"></image>
												
											<view class="pl13 pr13 ml3 rowic fs20 c999"
												style="background-color: #F3F3F3; height: 34rpx;">
												<text>{{params.age}}</text> · <text>{{params.city}}</text>
											</view>
										</view>
										<view class="rowic">
											<view class="pl12 pr12 h32 fs20 mr16"
												style="background: rgba(199,104,255,0.1); color: #7505B6;">
												<text>{{params.constellation}}</text>
											</view>
											<text class="fs24 c999">{{params.zodiac}}</text>
											<text class="ml28 fs24 c999">{{params.height}}</text>
										</view>
									</view>
								</view>
								<view class="fs20" style="color: #147AFF; display: flex;">
									<view>自评</view>
									<view>{{params.face_score}}</view>
								</view>
							</view>
							<view class="rowjcic mt34 pb20">
								<view class=" w214 h70 br35 rowjcic	"
									style="background: linear-gradient(180deg, #FFED4E 0%, #FFDF43 100%);"
									@click="copyPhone">
									点击复制
								</view>
							</view>
						</view> -->
						<view class="listCard" :class="'card'+formatLevel(params.memberLevel)">
						<!-- <view class="listCard card0"> -->
							<image v-if="formatLevel(params.memberLevel) == 0" class="boxbg" src="@/static/image/card/cardbg_grade0.png"></image>
							<image v-else-if="formatLevel(params.memberLevel) == 1" class="boxbg" :src="$resource('common/user_back/6.png')"></image>
							<image v-else-if="formatLevel(params.memberLevel) == 2" class="boxbg" :src="$resource('common/user_back/5.gif')"></image>
							<image v-else class="boxbg" :src="$resource('common/user_back/1.gif')"></image>
							<view class="rowic pl10 pr20">
								<view style="flex-shrink: 0;">
									<image :src="params.icon" mode="" class="w100 h100 br-50 mr29"></image>
								</view>
								<view class="rowic" style="width: 100%;">
									<view style="flex: 1;">
										<view class="txtName">
											<view :class="'textColor'+formatLevel(params.memberLevel)">{{params.nickname}}</view>
											<span :class="params.sex && params.sex == 1 ? 'men' : 'women'"><i></i>{{params.age}}</span>
										</view>
										<view class="txtGrade">
											<i v-if="formatLevel(params.memberLevel) > 0" :class="'iconGrade'+formatLevel(params.memberLevel)"></i>
											<text :class="'textColor0'+formatLevel(params.memberLevel)">
												{{formatLevelTxt(params.memberLevel)}}
											</text>
											<text class="ml32" :class="'textColor0'+formatLevel(params.memberLevel)">自评：{{params.faceScore}}</text>
										</view>
									</view>
									<view>
										<view class="btnCopy" @click="handleConnect">联系方式</view>
										<view class="fs20 tr" v-if="showPhone">{{ params.phone }}</view>
									</view>
								</view>
							</view>
							<view class="txtDes pl30 pr30 h40" :class="formatLevel(params.memberLevel) > 1 ? 'textColor'+formatLevel(params.memberLevel) : ''">
								<text v-if="formatCity(params.city,1)">城市：{{formatCity(params.city,1)}}</text>
								<text v-if="params.constellation">星座：{{params.constellation}}</text>
								<text v-if="params.height">身高：{{params.height}}CM</text>
							</view>
							
							<view class="conditions mt8 ml20 mr20" :class="params.sex && params.sex == 1 ? 'men' : 'women'">
								<view class="tabs txtDes h30" :class="params.sex && params.sex == 1 ? 'men' : 'women'">
									<view class="tabsItem" :class="tabMyinfo == 0 ? 'active' : ''" @click="tabMyinfo = 0">
										自我介绍
									</view>
									<view class="tabsItem" :class="tabMyinfo == 1 ? 'active' : ''" @click="tabMyinfo = 1">
										择友条件
									</view>
								</view>
								<template v-if="tabMyinfo == 1">
									<!-- <view>择友条件：</view> -->
									<view class="mt30">
										<text class="txt">性别：{{formatSex(params.conditions)}}</text>
										<text class="txt">星座：{{params.conditions.constellation?params.conditions.constellation:'不限'}}</text>
									</view>
									<view class="mt30">
										<text class="txt">年龄：{{params.conditions.age?params.conditions.age:'不限'}}</text>
										<text class="txt">身高：{{params.conditions.height?params.conditions.height+'CM':'不限'}}</text>
									</view>
								</template>
								<template v-else>
									<!-- <view>自我介绍：</view> -->
									<view class="mt16 u-line-4" :class="params.aboutMe ? '' : 'gray'">
										{{ params.aboutMe ? params.aboutMe : '该用户很神秘（很懒），未填介绍' }}
									</view>
								</template>
							</view>
							<view class="itemDes pl20 pr20" :class="formatLevel(params.memberLevel) > 1 ? 'textColor'+formatLevel(params.memberLevel) : ''">
								<text class="footShadow">发布时间：{{params.updateTime}}</text>
								<text class="footShadow" v-if="params.ipCity">IP：{{params.ipCity}}</text>
							</view>
						</view>
					</view>
				</view>
			</view>
		</view>
		
		<u-modal v-model="showTips" :show-cancel-button="true" @confirm="goPrivate" @cancel="copyPhone">
			<view class="ruleTips">
				<view>是否发起私聊？</view>
			</view>
		</u-modal>
	</view>
</template>

<script>
import { runtime, localResource } from '@/utils/runtime.js'

	import { getOtherCondition } from '@/api/publishdata.js'
	export default {
		props: ['spendObj','isEmpty','mask'],
		data() {
			return {
				params: {},
				showEmpty : true,
				showMask: true,
				showPhone: false,
				showTips: false,
				tabMyinfo: 0//0自我介绍，1择友条件
			};
		},
		created() {
			
		},
		watch:{
			isEmpty:{
				handler(newVal,oldVal){
					this.showEmpty = newVal
				},
				immediate: true,
				deep: true
			},
			mask:{
				handler(newVal,oldVal){
					this.showMask = newVal
				},
				immediate: true,
				deep: true
			},
			spendObj:{
				handler(newVal,oldVal){
					this.params = Object.assign({},newVal)
					if(newVal.uid){
						getOtherCondition({ uid:newVal.uid }).then((res) => {
							this.params.conditions = res.data
						}).catch(() => {})
					}
				},
				immediate: true,
				deep: true
			},
		},
		methods:{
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
			formatSex(val){
				if(val && val.sex == 1){
					return '男'
				}else if(val && val.sex == 2){
					return '女'
				}else{
					return '不限'
				}
			},
			goPrivate(){
				let name = this.params.remarkName || this.params.nickname
				uni.navigateTo({
					url: '/pages/tabber/chat/privateChat?id='+this.params.uid+'&name='+name
				})
			},
			handleConnect(){
				this.showTips = true
			},
			copyPhone(){
				let _this = this
				uni.setClipboardData({
					data: this.params.phone,
					success: function(res) {
						// console.log(res.data)
						_this.showPhone = true
						uni.showToast({
							title: '复制联系方式成功',
							icon: 'none',
							duration: 2000
						})
					}
				})
			},
			handleStat(val){
				this.$emit('handleStat',val)
			}
		}
	}
</script>

<style lang="scss">
._blur {
	width: 100%;
	height: calc(100% + 80rpx);
	position: absolute;
	z-index: 10;
	// box-shadow: 0 1rpx 4rpx 0 rgba(0,0,0,.16);
	top: -20rpx;
	left: 0;
	backdrop-filter: blur(30rpx);
}
</style>
<style lang="less" scoped>
	.ruleTips{
		padding: 20rpx 32rpx;font-size: 30rpx;box-sizing: border-box;text-align: center;
	}
.mainCard{
	.tabs{
		justify-content: flex-start;
		.tabsItem{
			color: gray;opacity: 0.7;transition: 0.3s;border-radius: 8rpx;
			background: rgba(255,255,255,0.6);padding: 4rpx 12rpx;
			// box-shadow: 2rpx 2rpx 1rpx #ccc;
			&.active{
				opacity: 1;
			}
		}
		.tabsItem + .tabsItem{
			margin-left: 20rpx;
		}
		&.men{
			.active{
				color: #218DFF;
			}
		}
		&.women{
			.active{
				color: #FF4C83;
			}
		}
	}
	.conditions{
		width: calc(100% - 40rpx);padding: 16rpx 36rpx 0;box-sizing: border-box;height: 210rpx;
		background: url('@/static/image/card/card_des0.png') no-repeat top;
		background-size: 100%;border-radius: 10rpx;
		font-size: 24rpx;line-height: 28rpx;
		.txt{
			display: inline-block;width: 50%;text-align: left;
		}
		&.men{
			color: #218DFF;
			.txt{
				color: #218DFF;
			}
		}
		&.women{
			color: #FF4C83;
			.txt{
				color: #FF4C83;
			}
		}
		.gray{
			color: gray;opacity: 0.7;
		}
	}
	.boxbg{
		position: absolute;left: 0;top: 0;
		width: 100%;z-index: -1;height: 100%;
		background-color: #fff;border-radius: 10rpx;
	}
	.card0{
		background: none;
		&::before{ top: -8rpx; }
		&::after{ bottom: -4rpx; }
	}
	.card1{
		background: none;
		&::before{ top: -12rpx;width: 469rpx;height: 320rpx; }
		&::after{ bottom: 12rpx; }
		.conditions{
			background: url('@/static/image/card/card_des1.png') no-repeat top;
			background-size: 100%;
		}
	}
	.card2{
		background: none;
		&::before{ top: -16rpx;left:-16rpx;width: 469rpx;height: 320rpx; }
		&::after{ bottom: 6rpx;right: -16rpx;width: 206rpx;height: 194rpx; }
	}
	.card3{
		background: none;
		&::before{ top: -16rpx;left:-16rpx;width: 428rpx;height: 291rpx; }
		&::after{ bottom: 6rpx;right:-16rpx;width: 163rpx;height: 152rpx; }
	}
	.txt{
		font-size: 24rpx;color: #000;text-align: right;
	}
	.btnCopy{
		width: 135rpx;height: 57rpx;line-height: 50rpx;
		color: #fff;text-align: center;font-size: 24rpx;
		background: url('@/static/image/card/copy_bg.png') no-repeat center;
		background-size: 100%;
	}
}	
</style>
