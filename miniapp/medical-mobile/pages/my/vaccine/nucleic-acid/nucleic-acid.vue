<template>
	<view>
		<view class="xinguan-view" v-for="(item, index) in nucleic" :key="index" style="margin: 30rpx;">
			<view class="head van-hairline--bottom">
				<img class="img" src="https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/%E5%8C%BB%E9%99%A2/%E5%8C%BB%E9%99%A2%20%281%29.png" />
				<p>南方医科大学第五附属医院</p>
			</view>
			
			<text class="name" style="text-align: center;">核酸检测记录</text>
			<!-- 			<view class="xinguan-order">
				<text>检测人:</text>
				<text>{{item.name}}</text>
			</view> -->
			<u-cell-group>
				<u-cell-item icon="gift" title="姓名" :arrow="false" :value="item.name"></u-cell-item>
				<u-cell-item icon="email" title="医院" :arrow="false" :value="item.hospital"></u-cell-item>
				<u-cell-item icon="integral-fill" title="检测类型" :arrow="false" :value="item.type || '未提供'"></u-cell-item>
				<u-cell-item icon="lock-fill" title="检测地点" :arrow="false" :value="item.address"></u-cell-item>
				<u-cell-item icon="checkmark-circle" title="检测时间" :arrow="false" :value="item.time"></u-cell-item>
				<u-cell-item icon="star-fill" title="星期" :arrow="false" :value="item.week"></u-cell-item>
				<u-cell-item icon="star-fill" title="身份证" :arrow="false" :value="item.idCard"></u-cell-item>
				<u-cell-item icon="hourglass" title="手机号" :arrow="false" :value="item.phone"></u-cell-item>
			</u-cell-group>
			<view class="reg-price"><text>{{item.price === null || item.price === undefined || item.price === '' ? '费用待确认' : '¥' + item.price}}</text></view>
			<!-- 取消预约 -->
			<view class="reg-cancel">
				<text :class="item.cancel ? 'prevent_style' : ''"
					@click="Cancel(item.id)">{{item.cancel ? '已取消预约' : '取消预约'}}</text>
				<button class="mini-btn" type="warn" size="mini" @click="DeleteById(item.id)">删除</button>
			</view>
		</view>
	</view>

</template>

<script>
	export default {
		data() {
			return {
				nucleic: []
			}
		},
		onLoad() {
			this.getData();
		},
		methods: {
			// 取消预约
			async Cancel(id) {
				const res = await this.$u.api.NuataCancel({
					id: id,
					cancel: 1
				});
				if (res.code == 200) {
					this.nucleic.cancel = 1;
					this.getData();
				}
			},
			async DeleteById(id) {
				const res = await this.$u.api.delete({
					id: id,
				});
				if (res.code == 200) {
					uni.showToast({
						icon: 'success',
						title: '删除成功'
					})
					this.getData();
				}
			},
			async getData() {
				let res = await this.$u.api.getNucleic();
				if (res.code == 200) {
					this.nucleic = res.data
				}
			}

		}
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
