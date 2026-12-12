<template>
	<view :class="{'dark':isDark == 1}">
		<view>
			<u-tabs-swiper ref="uTabs" active-color="#8f60fc" :list="list" :current="current" @change="tabsChange" :is-scroll="false"
			 :bg-color="isDark == 1 ? '#181818':'#fff'"
			 :inactive-color="isDark == 1 ? '#d2d2d2':'#303133'"
			 :active-color="'#8f60fc'"
			 swiperWidth="750"></u-tabs-swiper>
		</view>
		<swiper class="swiperBox" :current="swiperCurrent" @transition="transition" @animationfinish="animationfinish">
			<swiper-item class="swiper-item">
				<rechargepay ></rechargepay>
			</swiper-item>
			<swiper-item class="swiper-item">
				<cashout ></cashout>
			</swiper-item>
			<swiper-item class="swiper-item">
				<record ></record>
				
			</swiper-item>
		</swiper>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import rechargepay from '@/components/recharge/pay.vue'
	import cashout from '@/components/recharge/cashout.vue'
	import record from '@/components/recharge/record.vue'
	export default {
		components: { rechargepay, cashout, record },
		data() {
			return {
				list: [{
					name: '充值积分'
				}, {
					name: '提现积分'
				}, {
					name: '账户明细'
				}],
				current: 0,
				swiperCurrent: 0,
				dx: 0
			}
		},
		computed:{
			...mapGetters(['isDark'])
		},
		onLoad(params) {
			if(params && params.index){
				let _this = this
				let idx = parseInt(params.index)
				setTimeout(() => {
					_this.current = idx
					_this.swiperCurrent = idx
				},500)
			}
		},
		onShow() {
			this.$tools.setThemeStyle(this.isDark)
			// console.log(this.$refs.uTabs)
			// this.$nextTick(() => {
				// this.$refs.uTabs.init()
			// })
		},
		methods: {
			// tabs通知swiper切换
			tabsChange(index) {
				this.swiperCurrent = index;
			},
			// swiper-item左右移动，通知tabs的滑块跟随移动
			transition({ detail: { dx } }) {
				this.$refs.uTabs.setDx(dx);
			},
			// 由于swiper的内部机制问题，快速切换swiper不会触发dx的连续变化，需要在结束时重置状态
			// swiper滑动结束，分别设置tabs和swiper的状态
			animationfinish({ detail: { current } }) {
				this.$refs.uTabs.setFinishCurrent(current);
				this.swiperCurrent = current;
				this.current = current;
			},
			
		}
	}
</script>

<style lang="scss" scoped>
	.swiperBox{
		width: 100%;height: calc(100vh - 80rpx);
		.swiper-item{
			width: 100%;height: 100%;
		}
	}
	.dark{
		
	}
</style>
