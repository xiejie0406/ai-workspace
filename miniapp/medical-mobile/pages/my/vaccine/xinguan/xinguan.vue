<template>
	<view>
		<view class="xinguan-view" v-for="(item, index) in coronavirus" :key="index">

			<view class="head van-hairline--bottom">
				<img class="img"
					src="https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/%E5%8C%BB%E9%99%A2/%E5%8C%BB%E9%99%A2.png" />
				<p>南方医科大学第五附属医院</p>
			</view>

			<text class="name" style="text-align: center;">新冠疫苗接种记录</text>
			<view class="xinguan-order">
				<text>姓名:</text>
				<text>{{item.name}}</text>
			</view>
			<view class="xinguan-order">
				<text>接种地点:</text>
				<text>{{item.address}}</text>
			</view>
			<view class="xinguan-order">
				<text>详细地址:</text>
				<text>{{item.deAddress}}</text>
			</view>
			<view class="xinguan-order">
				<text>疫苗厂商:</text>
				<text>北京科兴中维</text>
			</view>
			<view class="xinguan-order">
				<text>接种时间:</text>
				<text>{{item.time}} {{item.timePeriod}}</text>
			</view>
			<view class="xinguan-order">
				<text>接种人群:</text>
				<text>{{item.crowdCategory}}</text>
			</view>
			<view class="xinguan-order">
				<text>身份证:</text>
				<text>{{item.idCard}}</text>
			</view>
			<view class="xinguan-order">
				<text>手机号:</text>
				<text>{{item.phone}}</text>
			</view>

			<view class="xinguan-order">
				<text>医院:</text>
				<text>{{item.hospital}}</text>
			</view>


			<!-- 取消预约 -->
			<view class="reg-cancel">
				<text :class="item.cancel ? 'prevent_style' : ''"
					@click="Cancel(item.id)">{{item.cancel ? '已取消预约' : '取消预约'}}</text>
			</view>
		</view>
		<!-- 提示组件 -->
		<point :show="show" />
		<view style="height:200rpx"></view>

	</view>

</template>

<script>
	export default {
		data() {
			return {
				coronavirus: [],
				show: true,
			}
		},
		onLoad() {

			this.getData();
		},
		methods: {
			// // 取消预约
			// async Cancel(id,index){
			//   const res = await RequestApi.CovidCancel({_id:id}) as {statusCode:number}
			//   if(res.statusCode == 200){
			//     order.value[index].cancel = false
			//   }
			// }
			async getData() {
				let res = await this.$u.api.getXinguan();
				if (res.code == 200) {
					this.coronavirus = res.data
				}
			},
			// 取消预约
			async Cancel(id) {
				const res = await this.$u.api.xinguanCancel({
					id: id,
					cancel: 1
				});
				if (res.code == 200) {
					this.coronavirus.cancel = 1;
					this.getData();
				}
			}
		},
		
	}
</script>


<style>
	@import url('../../../../common-style/vaccine.css');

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