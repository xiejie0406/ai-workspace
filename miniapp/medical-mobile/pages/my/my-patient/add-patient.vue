<template>
	<div>
		<view class="xinguan-view">
			<view class="xinguan-flex">
				<text>真实姓名</text>
				<input placeholder="请输入姓名" v-model="submitData.opatientName" placeholder-class="input-style" />
			</view>
			<view class="xinguan-flex">
				<text>身份证</text>
				<input placeholder="请输入身份证号" v-model="submitData.idCard" placeholder-class="input-style" />
			</view>
			<view class="xinguan-flex">
				<text>性别</text>
				<picker mode="selector" :range="['男','女']" class="flex-left" @change="changeSex">
					<view>
						<text>{{submitData.ogender === "0" ? "女":"男"}}</text>
						<image src="/static/other/gengduo.svg.png"></image>
					</view>
				</picker>
			</view>
			<view class="xinguan-flex">
				<text>出生日期</text>
				<picker mode="date" class="flex-left" @change="changeDate">
					<view>
						<text>{{submitData.odateOfBirth == '' ? '请选择出生日期' : submitData.odateOfBirth}}</text>
						<image src="/static/other/gengduo.svg.png"></image>
					</view>
				</picker>
			</view>
			<!-- <view class="xinguan-flex">
		    <text>成员关系</text>
		    <picker mode="selector" @change="changeRelation" :range="['自己','父母','其他']" class="flex-left">
		      <view>
		        <text>{{submitData.relation == '' ? '请选择成员关系' : submitData.relation}}</text>
		        <image src="/static/other/gengduo.svg.png"></image>
		      </view>
		    </picker>
		  </view> -->
			<!--  <view class="xinguan-flex">
		    <text>身份证</text>
		    <input placeholder="请输入身份证" v-model="submitData.id_card" placeholder-class="input-style" />
		  </view> -->
			<view class="xinguan-flex">
				<text>手机号</text>
				<input placeholder="请输入手机号" v-model="submitData.ocontactNumber" type="number" placeholder-class="input-style" />
			</view>
		</view>
		<view style="height:200rpx"></view>
		<view class="submit">
			<text @click="canCel">取消</text>
			<text @click="addMit">确认添加</text>
		</view>
	</div>
</template>

<script>
	export default {
		data() {
			return {
				submitData: {
					opatientName: '',
					odateOfBirth: '',
					ocontactNumber: '',
					ogender: '1',
					idCard: '',
					id:'',
				},
			}
		},
		methods: {
			canCel() {
				uni.navigateBack({
					delta: 1
				})
			},
			async addMit() {
				this.submitData.id = uni.getStorageSync('medicalUser').id
				//添加数据
				//发送请求(submitData)
				let res = await this.$u.api.addPatient(this.submitData)

				if (res.code == 200) {
					uni.showToast({
						title: '成功',
						content: res.message
					})
				} else {
					uni.showToast({
						title: '失败',
						content: res.message
					})
				}


				uni.navigateBack({
					delta: 1,
				});
			},
			changeDate(event) {
				this.submitData.odateOfBirth = event.detail.value
			},
			// changeRelation(event) {
			// 	this.submitData.relation = res == '0' ? '自己' : res == '1' ? '父母' : '其他'
			// },
			changeSex(event) {
				this.submitData.ogender = Number(event.detail.value) === 0 ? '1' : '0'
			}
		}
	}
</script>

<style>
	@import url('../../../common-style/form.css');

	page {
		background-color: #f6f6f6;
	}

	.AI-card {
		display: flex;
		align-items: center;
		background-color: #ffffff;
		font-size: 35rpx;
		border-radius: 15rpx;
		padding: 30rpx 20rpx;
		margin: 20rpx 20rpx 50rpx 20rpx;
	}

	.AI-card image {
		width: 80rpx;
		height: 80rpx;
		margin-right: 20rpx;
		display: block;
	}
</style>
