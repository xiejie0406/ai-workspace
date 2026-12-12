<template>
	<view>
		<view class="nucleic-top">
			<view class="nucleic-price">
				<image mode="aspectFill"
					src="https://diancan-1252107261.cos.accelerate.myqcloud.com/yiliao/hesuanjiance.webp"></image>
				<view class="pay-price">
					<text>标准通用--核酸检测</text>
					<text>￥{{price}}</text>
				</view>
			</view>
			<view class="nucleic-hint">
				<!-- <view v-for="(item,index) in nucleic.boon" :key="index">
					<icon class="icon-small" type="success" size="15"></icon>
					<text>{{item}}</text>
				</view> -->
				<view>
					<icon class="icon-small" type="success" size="15"></icon>
					<text>支持退改</text>
				</view>
				<view>
					<icon class="icon-small" type="success" size="15"></icon>
					<text>可开发票</text>
				</view>
				<view>
					<icon class="icon-small" type="success" size="15"></icon>
					<text>送健康分</text>
				</view>
			</view>
		</view>
		<!-- 地址 -->
		<view class="nucleic-address" >
			<view>
				<text>{{hospital}}</text>
				<text class="text-color">{{address}}</text>
			</view>
			<view @click="makePhoneCall()">
				<image mode="widthFix" src="/static/other/dianhua.svg.png"></image>
				<text class="text-color">电话</text>
			</view>
		</view>
		<!-- 表单 -->
		<view class="xinguan-view new-style">
			<view class="xinguan-flex">
				<text>真实姓名</text>
				<input placeholder="请输入真实姓名" v-model="submitData.name" placeholder-class="input-style" />
			</view>
			<view class="xinguan-flex">
				<text>手机号</text>
				<input placeholder="请输入手机号" v-model="submitData.phone" type="number" placeholder-class="input-style" />
			</view>
			<view class="xinguan-flex">
				<text>身份证</text>
				<input placeholder="请输入身份证" v-model="submitData.id_card" placeholder-class="input-style" />
			</view>
		</view>
		<!-- 预约时段 -->
		<view class="nucleic-time">
			<text class="nucleic-Title">请选择预约时段</text>
			<scroll-view scroll-x="true" class="scroll-view_H">
				<view class="nucleic-time-flex">
					<view v-for="(item,index) in nucleic.date" :key="index"
						:class="index == timeIndex ? 'checkstyle' : ''"
						@click="timeIndex = index; this.submitData.time = item.date;this.submitData.week = item.week;">
						<text>{{item.date}}</text>
						<text>{{item.week}}</text>
					</view>
				</view>
			</scroll-view>
		</view>
		<!-- 采样方式 -->
		<view class="nucleic-time">
			<text class="sam-Title">咽拭子采样方式</text>
			<view class="sam-content" v-for="(item,index) in nucleic.style" :key="index">
				<label>{{item.title}}</label>
				<text v-for="(item_a,index_a) in item.desc" :key="index_a">{{item_a}}</text>
			</view>
		</view>
		<!-- 提交 -->
		<view style="height:150px"></view>
		<view class="Total-view">
			<text>检测费用:{{price}}</text>
			<text @click="Submit">提交</text>
		</view>
	</view>

</template>

<script>
	export default {
		data() {
			return {
				timeIndex: -1,
				submitData: {
					name: '',
					phone: '',
					id_card: '',
					time: '',
					weeek:'',
					
				},
				hospital:'南方医科大学第五附属医院',
				address:'广东省广州市从化区从城大道566号 ',
				price: 20,
				
				nucleic: {
					"date": [{
							"date": "2024-04-08",
							"week": "星期一"
						},
						{
							"date": "2024-04-09",
							"week": "星期二"
						},
						{
							"date": "2024-04-10",
							"week": "星期三"
						},
						{
							"date": "2024-04-11",
							"week": "星期四"
						},
						{
							"date": "2024-04-12",
							"week": "星期五"
						},
						{
							"date": "2024-04-13",
							"week": "星期六"
						},
						{
							"date": "2024-04-08",
							"week": "星期日"
						}
					],
					"style": [{
							"desc": [
								"目前主要采集方法为口咽拭子，操作相 对简单，刺激性小。"
							],
							"title": "采集方式"
						},
						{
							"desc": [
								"头部微仰，嘴张大，并发“啊”音，露出两侧咽扁桃体",
								"用拭子擦拭两侧咽扁桃体及咽壁",
								"将拭子头保存在采样管中，注明个人信息"
							],
							"title": "采集方法"
						}
					]
				},
			}
		},
		mounted() {
			// 发送请求，获取数据
			// const res: any = await RequestApi.NuataGet()
			// console.log(res);
			// nucleic-acid = res.data.data[0]
		},
		methods: {
			// 拨打电话
			makePhoneCall(phone) {
				uni.makePhoneCall({
					phoneNumber: 'phone' //仅为示例，并非真实的电话号码
				})
			},

			// 提交预约
			async Submit() {
				// console.log(submitData);
				let res = await this.$u.api.addNucleic({
					name:this.submitData.name,
					phone:this.submitData.phone,
					idCard:this.submitData.id_card,
					time:this.submitData.time,
					week:this.submitData.week,
					
					hospital:this.hospital,
					address: this.address,
					price:this.price
					
				});
				if (res.code == 200) {
					uni.showToast({
						icon:"success",
						title:"预约成功"
					})
					// 跳转订单页
					uni.navigateTo({
						url: '/pages/vaccine/nucleic-acid/nucleic-acid'
					})
				}
			}
		}
	}
</script>

<style>
	/* 表单提交 */
	@import url('../../../common-style/form.css');
	@import url('../../../common-style/nucleic-time.css');

	page {
		background-color: #fafafa;
	}

	.nucleic-top {
		background-color: #ffffff;
		padding: 20rpx;
	}

	.nucleic-price {
		display: flex;
		align-items: center;
	}

	.nucleic-price image {
		width: 100rpx;
		height: 100rpx;
		display: block;
	}

	.nucleic-price text {
		display: block;
		padding: 10rpx;
	}

	.pay-price text:nth-child(1) {
		font-size: 35rpx;
	}

	.pay-price text:nth-child(2) {
		font-weight: bold;
		color: #ff5f2c;
	}

	/* 提示 */
	.nucleic-hint {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding-top: 20rpx;
		font-size: 24rpx;
	}

	.nucleic-hint view {
		display: flex;
		align-items: center;
	}

	.nucleic-hint text {
		padding-left: 10rpx;
	}

	/* 地址 */
	.nucleic-address {
		display: flex;
		align-items: center;
		justify-content: space-between;
		background-color: #ffffff;
		padding: 30rpx;
		margin: 20rpx;
		border-radius: 20rpx;
	}

	.nucleic-address text {
		display: block;
	}

	.nucleic-address image {
		width: 40rpx;
		height: 40rpx;
	}

	.nucleic-address view:nth-child(2) {
		display: flex;
		flex-direction: column;
		align-items: center;
	}

	.text-color {
		font-size: 25rpx;
		padding-top: 20rpx;
	}

	/* 个人信息 */
	.new-style {
		margin: 20rpx;
		border-radius: 20rpx;
	}

	/* 采样 */
	.sam-Title {
		font-weight: bold;
	}

	.sam-content {
		margin-top: 20rpx;
	}

	.sam-content label {
		background-color: #0176ff;
		color: #ffffff;
		border-radius: 10rpx;
		padding: 5rpx 10rpx;
		font-size: 28rpx;
		display: inline-block;
	}

	.sam-content text {
		display: block;
		padding: 10rpx 0;
		line-height: 1.5;
		font-size: 28rpx;
	}

	/* 选中加上样式 */
	.checkstyle {
		background-color: #2c76ef !important;
		color: #ffffff !important;
	}
</style>