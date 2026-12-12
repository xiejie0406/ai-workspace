<template>
	<u-card :title="title" :sub-title="subTitle" :border="false" padding="30">
		<view class="" slot="body">
			<!-- 医生信息列表项 -->
			<view v-show="isShow" v-for="(doctor, index) in doctorList" :key="index"
				class="u-body-item u-flex u-border-bottom u-col-between u-p-t-0" @click="checkedData(doctor)">
				<image :src="doctor.image" mode="aspectFill"></image>
				<view class="u-body-item-content">
					<text class="u-body-item-title">{{ doctor.name }}</text><br />
					<!-- 其他信息换行显示 -->
					<text style="white-space: normal;">姓名：{{ doctor.name }}</text><br />
					<text style="white-space: normal;">科室：{{ doctor.deptName }}</text><br />
					<text style="white-space: normal;">介绍：{{ doctor.introduction }}</text><br />
				</view>
			</view>
			<view v-show="!isShow" class="u-body-item u-flex u-border-bottom u-col-between u-p-t-0">
				<view class="u-body-item-content">
					<text>暂无医生</text>
				</view>
			</view>
		</view>
	</u-card>
</template>

<script>
	export default {
		data() {
			return {
				title: '医生列表',
				deptName: '',
				isShow: true,
				doctorList: []
			}
		},
		methods: {
			async getDoctorInfo() {
				let res = await this.$u.api.getDoctorInfo(this.deptName)
				if (res.code == 200) {
					this.doctorList = res.data
				}
				this.changeShow()
			},
			changeShow() {
				if (this.doctorList.length === 0) {
					this.isShow = false;
				} else {
					this.isShow = true;
				}

				// console.log(this.isShow)
			},
			// 跳转到医生介绍
			checkedData(doctor) {
				uni.setStorageSync("doctorInfo", doctor);
				uni.navigateTo({
					url: '/pages/index/doctor/doctorIntroduce/doctorIntroduce'
				});
			}
		},
		onShow() {
			this.deptName = uni.getStorageSync("deptName")
			this.getDoctorInfo()
		}
	};
</script>

<style scoped lang="scss">
	.u-card-wrap {
		background-color: $u-bg-color;
		padding: 1px;
	}

	.u-body-item {
		font-size: 32rpx;
		color: #333;
	}

	.u-body-item image {
		width: 200rpx;
		flex: 0 0 150rpx;
		height: 200rpx;
		border-radius: 8rpx;
		margin-left: 12rpx;
	}

	.u-body-item-content {
		flex-grow: 1;
		/* 让内容占据剩余空间 */
		margin-left: 15px;
	}

	.u-body-item-title {
		font-weight: bold;
		font-size: 28rpx;
	}
</style>