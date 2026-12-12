<template>
	<view>

		<view class="details-Top">
			<image :src="physicalExamination.imageUrl" mode="aspectFill"></image>
			<view class="details-price">
				<text>{{ physicalExamination.price }}</text>
				<text>已约{{ physicalExamination.reservedQuantity }}</text>
			</view>
		</view>


		<uni-section class="hideOnPc" title="体检时间选择" type="line"></uni-section>
		<view class="box">
			<scroll-view scroll-x="true">
				<block v-for="(item, index) in dayList" :key="index">
					<view class="dayTitle" :class="current == index ? 'select' : ''" @click="timeSelectd(index)">
						<view
							style="display: flex;flex-direction: column;justify-content: center;width: 100%;height: 100%;">
							<view>{{ item.day }}</view>
							<view v-if="index == 0" style="font-size: 25upx;">今天</view>
							<view v-else style="font-size: 25upx;">星期{{ item.week }}</view>
						</view>
					</view>
				</block>
			</scroll-view>
		</view>

		<!-- 适用人群 -->
		<view class="nucleic-time">
			<uni-section class="hideOnPc" title="适用人群" type="line"></uni-section>


			<view class="nucleic-crowd" style="margin: 8px;">
				<u-tag :text="physicalExamination.applicablePeople" shape="circle" />
			</view>
		</view>


		<uni-section class="hideOnPc" title="详情" type="line"></uni-section>
		<view class="container">
			<u-table>
				<u-tr>
					<view style="width: 30%">
						<u-th>项目名</u-th>
					</view>
					<u-th>描述</u-th>

				</u-tr>
				<u-tr v-for="(item, index) in str" :key="index">
					<view style="width: 30%">
						<u-td>{{ item.slice(0,item.indexOf("：")) }}</u-td>
					</view>
					<u-td style="text-align: left;">{{ item.slice(item.indexOf("：")+1,-1) }}</u-td>
				</u-tr>
			</u-table>

			<!-- 选择就诊人 -->
			<view class="graphics-back">
				<text class="graphics-Title">选择就诊人</text>
				<view class="patient-view">
					<image src="/static/other/touxiang.svg.png" mode="widthFix"></image>
					<text>{{name}}</text>
					<text @click="choosePatient">{{name == '' ? '选择就诊人' : '重新选择'}}</text>
				</view>
			</view>

			<!-- 提交 -->
			<view style="height:300rpx"></view>
			<view class="Total-view">
				<text>检测费用:￥ {{ physicalExamination.price }}</text>
				<text @click="addApp">提交预约</text>
			</view>

		</view>

	</view>
</template>

<script>
	import common from "../../../../common/common.js"
	export default {
		data() {
			return {
				id: 0,
				physicalExamination: {

				},
				isShow: false,
				current: 0,
				dayList: [],
				xzTime: common.GetNowTime(new Date()),
				artical: "",
				str: [],
				// 选择就诊人数据
				li: '',
				allpages: '',
				name: '',
				pid: '',
			}
		},
		onShow() {
			this.allpages = getCurrentPages();

			this.li = this.allpages[this.allpages.length - 1]
			if ("idd" in this.li) {
				this.name = this.li.idd.name

				this.pid = this.li.idd.id


			}
		},

		methods: {
			onLoad(option) {

				this.id = option.id;
				this.dayList = common.weekDate().dayList;
			},
			async fetchPhysicalExaminationDataById() {
				let res = await this.$u.api.getPhysicalExaminationById({
					id: this.id
				})

				if (res.code === 200) {
					this.physicalExamination = res.data,
						this.artical = this.physicalExamination.detail.replaceAll("\r\n\r\n", "\r\n"),
						this.str = this.artical.split("\r\n");
				} else {
					uni.showToast({
						title: '失败',
						content: res.message
					})
				}
			},
			// 日期选择
			timeSelectd(index) {
				this.current = index;
				let date = this.dayList[index].year + '-' + this.dayList[index].month + '-' + this.dayList[index].day;
				date = common.GetNowTime(new Date(date));
				this.xzTime = date;

			},
			choosePatient() {
				uni.navigateTo({
					url: "/pages/my/my-patient/my-patient"
				})
			},
			async addApp() {
				let res = await this.$u.api.addAppointment({
					time: this.xzTime,
					name: this.name,
					pid: this.pid,
					imageUrl:this.physicalExamination.imageUrl,
					price:this.physicalExamination.price,
					applicablePeople:this.physicalExamination.applicablePeople,
					examinationId:this.id,
					paymentStatus:'未支付'
	
				})

				if (res.code === 200) {
					uni.showToast({
						title: '预约成功'
					})
					
					uni.navigateTo({
						url: '/pages/my/physicalexamination/physicalexamination'
					});
				}

			}

		},
		mounted() {
			this.fetchPhysicalExaminationDataById()
		},

	}
</script>

<style>
	/* 选择就诊人 */
	.graphics-back {
		background-color: #ffffff;
		margin: 20rpx;
		padding: 20rpx;
		border-radius: 10rpx;
	}

	.graphics-Title {
		font-size: 35rpx;
		font-weight: bold;
		display: block;
		padding-bottom: 20rpx;
	}

	.patient-view {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.patient-view image {
		width: 120rpx;
		height: 120rpx;
	}

	.patient-view text:nth-child(2) {
		flex: 1;
		padding: 0 50rpx;
		font-weight: bold;
	}

	.patient-view text:nth-child(3) {
		color: #2c76ef;
	}

	/* 顶部 */
	.details-Top {
		background-color: #ffffff;
	}

	.details-Top image {
		width: 100%;
		height: 400rpx;
		display: block;
	}

	.details-price {
		display: flex;
		justify-content: space-between;
		align-items: center;
		padding: 20rpx;
	}

	.details-price text:nth-child(1) {
		font-size: 35rpx;
		font-weight: bold;
		color: #ff5f2c;
	}

	/* 适用人群 */
	.nucleic-crowd {
		display: flex;
		justify-content: space-between;
		padding-top: 20rpx;
	}

	.nucleic-crowd text {
		display: flex;
		flex-direction: column;
		align-items: center;
	}

	/* .nucleic-crowd image{
	    width: 100rpx;
	    height: 100rpx;
	    display: block;
	    margin-bottom: 10rpx;
	    border-radius: 10rpx;
	  } */

	.box {
		padding: 30upx;
	}

	scroll-view {
		padding: 20upx 0;
		width: 100%;
		white-space: nowrap;
	}

	.dayTitle {
		width: 120upx;
		height: 120upx;
		border-radius: 60upx;
		margin-left: 20upx;
		text-align: center;
		display: inline-block;
	}

	.select {
		color: #ffffff;
		background-color: #83cbac;
	}

	.container {
		font-family: Arial, sans-serif;
		margin: 20rpx;
	}

	.content {
		border-collapse: collapse;
		width: 100%;
	}

	td {
		border: 1px solid #ddd;
		padding: 10rpx;
		font-size: 28rpx;
	}

	/* ---------提交按钮：合计价格-------- */
	.Total-view {
		background-color: #ffffff;
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 30rpx 20rpx 30rpx 20rpx;
		position: fixed;
		bottom: 0;
		left: 0;
		right: 0;
	}

	.Total-view text:nth-child(1) {
		font-weight: bold;
		color: #ff5f2c;
	}

	.Total-view text:nth-child(2) {
		background-color: #0176ff;
		padding: 15rpx 50rpx;
		color: #ffffff;
		border-radius: 10rpx;
	}
</style>