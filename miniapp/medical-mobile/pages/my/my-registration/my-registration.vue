<template>
	<view>
		<u-subsection :list="suoyinlist" active-color="#ff9900" @change="sectionChange"
			:current="currentIndex"></u-subsection>

		<view class="reg-view" v-for="(item,index) in applist" :key="index" style="padding: 25px ;">
			<div class="consult-item">
				<div class="head van-hairline--bottom">
					<img class="img" src="/static/mine/expense/medicalexpense.svg.png" />
					<p>南方医科大学第五附属医院</p>
				</div>
			</div>
			<view class="reg-doctor">
				<image :src="item.image" mode="aspectFill"></image>
				<view>
					<text>医生姓名： {{item.doctor}}</text>
					<text>简介：{{item.detail}}</text>
				</view>
			</view>

			<view class="reg-order">
				<text>就诊人</text>
				<text>{{item.name}}</text>
			</view>
			<view class="reg-order">
				<text>就诊时间</text>
				<text>{{item.time}}</text>
			</view>
			<view class="reg-order">
				<text>科室</text>
				<text>{{item.dept}}</text>
			</view>
			<view class="reg-order">
				<text>预约人数</text>
				<text>{{item.number}}</text>
			</view>
			<view class="reg-order">
				<text>预约类型</text>
				<text>{{item.type}}</text>
			</view>
			<view class="reg-order">
				<text>预约医生</text>
				<text>{{item.doctor}}</text>
			</view>

			<view class="reg-order">
				<text>挂号费用</text>
				<text>{{item.money}}</text>
			</view>


			<view style="margin-top: 10px;">
				<u-line color="red" />
			</view>

			<view style="display: flex;margin-top: 20px;">
				<view v-if="item.status">
					<button class="mini-btn" type="primary" size="mini" @click="Cancel(item.id,0)">取消预约</button>
				</view>
				<view v-else>
					<button class="mini-btn" type="default" size="mini" @click="Cancel(item.id,1)">再次预约</button>
				</view>
				<button class="mini-btn" type="warn" size="mini" @click="DeleteById(item.id)">删除</button>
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
				applist: [],
				show: false,
				suoyinlist: [{
						name: '全部预约'
					},
					{
						name: '今天'
					},
					{
						name: '明天'
					}
				],
				currentIndex: 0,
				showDel: true,
			}
		},
		async onLoad() {
			this.getData();
		},
		methods: {
			async getData() {
				let res = await this.$u.api.getAppointment_info({
					id: uni.getStorageSync("medicalUser").id,
					index: 0
				})

				if (res.code === 200) {
					this.applist = res.data
				} else {
					uni.showToast({
						title: '不存在',
						content: res.message
					})
				}
			},
			async sectionChange(index) {

				switch (index) {
					case 0:
						let res = await this.$u.api.getAppointment_info({
							id: uni.getStorageSync("medicalUser").id,
							index: 0
						})

						if (res.code === 200) {
							this.applist = res.data
						}
						break;
					case 1:
						let res1 = await this.$u.api.getAppointment_info({
							id: uni.getStorageSync("medicalUser").id,
							index: 1
						})

						if (res1.code === 200) {
							this.applist = res1.data
						}
						break;
					case 2:
						let res2 = await this.$u.api.getAppointment_info({
							id: uni.getStorageSync("medicalUser").id,
							index: 2
						})

						if (res2.code === 200) {
							this.applist = res2.data
						}
						break;
				}
			},
			// 取消预约
			async Cancel(id, status) {
				const res = await this.$u.api.CancelGuaHao({
					id: id,
					status: status
				});
				if (res.code == 200) {
					this.applist.status = status;
					this.getData();
				}
			},
			DeleteById(id) {

				uni.showModal({
					content: '确认删除预约记录？删除记录不会发起退款。',
					success: (op) => {
						if (op.confirm) {
							(async () => {
								const res = await this.$u.api.DeleteByIdGuaHao({
									id: id,
								});
								if (res.code == 200) {
									uni.showToast({
										icon: 'success',
										title: '删除成功'
									})
									this.getData();
								}
							})();
						}
					}
				});

			},
		}
	}
</script>


<style scoped>
	page {
		background-color: #f6f6f6;
	}


	.img {
		width: 40px;
		height: 40px;
		margin-right: 10px;
	}

	.head {
		display: flex;
		align-items: center;
		margin-bottom: 10px;
	}

	.consult-item {
		border: 1px solid #d66464;
		border-radius: 8px;
		margin: 10px;
		padding: 15px;
		/* background-color: #f9f9f9; */
	}

	.reg-view {
		background-color: #ffffff;
		border-radius: 15rpx;
		margin: 20rpx;
		padding: 20rpx;
	}

	.reg-doctor image {
		width: 150rpx;
		height: 150rpx;
		border-radius: 50%;
		margin-right: 20rpx;
	}

	.reg-doctor {
		display: flex;
		align-items: center;
		/* padding-bottom: 30rpx; */
		padding: 20rpx 30rpx;

	}

	.reg-doctor view {
		display: flex;
		flex-direction: column;
	}

	.reg-doctor view text:nth-child(1) {
		font-weight: bold;
	}

	.reg-doctor view text:nth-child(2) {
		font-size: 27rpx;
		padding-top: 10rpx;
	}

	.reg-order {
		display: flex;
		justify-content: space-between;
		align-items: center;
		padding: 20rpx 0;
	}

	.reg-cancel {
		display: flex;
		justify-content: flex-end;
		padding-top: 20rpx;
	}

	.reg-cancel text {
		color: #0176ff;
		border: 1rpx solid #0176ff;
		padding: 15rpx 30rpx;
		display: inline-block;
		border-radius: 15rpx;
	}
</style>
