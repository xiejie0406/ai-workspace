<template>
	<view class="">
		<view class="xinguan-view" v-for="(item, index) in hpv_detail" :key="index">
			
			<view class="head van-hairline--bottom">
				<img class="img" src="https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/%E5%8C%BB%E9%99%A2/%E5%8C%BB%E9%99%A2%20%282%29.png" />
				<p>南方医科大学第五附属医院</p>
			</view>
			
			<text class="name" style="text-align: center;">hpv接种记录</text>
			<!-- <view style="text-align: center;size: 45rpx;color: #0055ff;margin-top: 10px;">hpv接种记录</view> -->
			
			<view class="xinguan-order">
				<text>接种人:</text>
				<text>{{item.name}}</text>
			</view>
			
			<view class="xinguan-order">
				<text>疫苗名称:</text>
				<text>{{item.hpvname}}</text>
			</view>
			
			<view class="xinguan-order">
				<text>手机号:</text>
				<text>{{item.phone}}</text>
			</view>
			<view class="xinguan-order">
				<text>接种时间:</text>
				<text>{{item.time}} </text>
			</view>
			<view class="xinguan-order">
				<text>{{item.number ? '订单编号:' : '预约编号:'}}</text>
				<text>{{item.number || item.id}}</text>
			</view>
			<view class="reg-price"><text>¥{{item.money}}</text></view>
			<!-- 取消预约 -->
			<view class="reg-cancel">
				<text :class="item.status ? '' : 'prevent_style'"
					@click="Cancel(item.id)">{{item.status ? '取消预约' : '已取消预约'}}</text>
			</view>
		</view>
	</view>

</template>

<script>
	export default {
		data() {
			return {
				hpv_detail: []
			}
		},
		onLoad() {
			this.getData();
		},
		methods: {
			// onShow(async()=>{
			//   const res = await RequestApi.HpvuserOrder() as {data:{data:[]}}
			//   // console.log(res);

			//   order.value = res.data.data
			//   if(res.data.data.length == 0){
			//     show.value = true
			//   }
			// })
			async getData(){
				let res = await this.$u.api.getHpv_info()

				if (res.code === 200) {
					this.hpv_detail = res.data
				} else {
					uni.showToast({
						title: '不存在',
						content: res.message
					})
				}
			},
			// 取消预约
			async Cancel(id) {
				const res = await this.$u.api.HpvCancel({
					id: id,
					status: 0
				});
				if (res.code == 200) {
					uni.showToast({
						icon:"success",
						title:"已取消！"
					})
					this.hpv_detail.status = 0;
					this.getData();
				}
			},

		}
	}
</script>


<style scoped>
	@import url('../../../common-style/vaccine.css');
	.head {
		display: flex;
		align-items: center;
		margin-bottom: 10px;
	}
	
	.img {
		width: 40px;
		height: 40px;
		margin-right: 10px;
	}
</style>
