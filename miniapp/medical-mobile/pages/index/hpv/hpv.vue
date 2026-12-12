<template>
	<view>
		<view class="hpv-img">
			<image src="https://qita-1252107261.cos.ap-chengdu.myqcloud.com/yiliao/gongjinai.jpg" mode="aspectFill">
			</image>
		</view>
		<!-- 筛选导航 -->
		<view class="tab-view">
			<view class="tab-toggle" v-for="(item,index) in hpv_select" :key="index" @click="toggle(item.id,index)">
				<text>{{item.name}}</text>
				<text :class="index == checked ? 'checked' : ''"></text>
			</view>
		</view>
		<!-- 疫苗列表 -->
		<view class="hpv-list" v-for="(item,index) in hpv_all" :key="index">
			<view>
				<view class="hpv-type">{{item.name}}</view>
				<view class="hpv-age">
					<text>{{item.description1}}</text>
					<text>{{item.description2}}</text>
				</view>
				<view class="hpv-price">¥{{item.price}}</view>
			</view>
			<view class="hpv-reserve" @click="toReserve(item.id, item.name, item.price, item.description1,item.description2)">去预约</view>
		</view>
		<!-- 高度 -->
		<view style="height:300rpx"></view>
	</view>

</template>


<script>
	export default {
		data() {
			return {
				checked: 0,
				hpv_select: [],
				hpv_list: [],
				hpv_all: [],

			}
		},
		async onLoad() {
			let res = await this.$u.api.getHpvCategory()

			this.hpv_select = res.data

			let hpv = await this.$u.api.getHpv()

			this.hpv_list = hpv.data
			// 初始化显示全部
			this.toggle(1, 0)
		},
		methods: {
			toggle(id, index) {
				let res = this.hpv_list.filter(item => item.cid === id)

				this.checked = index
				if (id === 1) {
					this.hpv_all = [...this.hpv_list]
				} else {
					this.hpv_all = [...res]
				}
			},

			toReserve(id, name, price, description1,description2) {
				let obj = JSON.stringify({
					id,
					name,
					price,
					description1,
					description2
				})
				uni.navigateTo({
					url:'/pages/index/hpv-buy/hpv-buy?value=' + obj
				})
			}
		},
		mounted() {

		}
	}
</script>


<style>
	page {
		background-color: #fafafa;
	}

	.hpv-img {
		height: 350rpx;
	}

	.hpv-img image {
		height: 350rpx;
		width: 100%;
		display: block;
	}

	/* tab切换 */
	.tab-view {
		display: flex;
		align-items: center;
		justify-content: space-around;
		background-color: #ffffff;
	}

	.tab-toggle {
		display: flex;
		flex-direction: column;
		align-items: center;
		height: 100rpx;
		justify-content: center;
		position: relative;
	}

	.checked {
		width: 50rpx;
		height: 8rpx;
		background-color: #0d7cff;
		position: absolute;
		bottom: 0;
	}

	/* 疫苗列表 */
	.hpv-list {
		background-color: #ffffff;
		margin: 20rpx;
		padding: 20rpx;
		display: flex;
		justify-content: space-between;
		border-radius: 20rpx;
	}

	.hpv-type {
		font-size: 35rpx;
	}

	.hpv-age {
		display: flex;
		align-items: center;
	}

	.hpv-age text {
		background-color: #f4f6fa;
		padding: 7rpx;
		font-size: 25rpx;
		margin: 10rpx 10rpx 10rpx 0;
	}

	.hpv-price {
		font-weight: bold;
		color: #ff5f2c;
	}

	.hpv-reserve {
		align-self: flex-end;
		background-color: #0d7cff;
		padding: 15rpx 30rpx;
		border-radius: 40rpx;
		color: #ffffff;
	}
</style>