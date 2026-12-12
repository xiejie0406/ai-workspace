<template>
	<div>
		<div class="card">
			<div class="profile">
				<img :src="doctor.image" alt="医生照片" class="doctor-image">
				<div class="info">
					<h3 class="name">{{ doctor.name }}</h3>
					<p class="description">{{ doctor.deptName }}</p>
					<!-- <p class="hospital"></p> -->
				</div>
			</div>
		</div>
		<div>
			<div class="card1">
				<strong>擅长</strong>
				<p1>{{doctor.detail}}</p1>
			</div>
			<div class="divider"></div>
			<div class="card1">
				<strong>详细介绍</strong>
				<p1>  {{doctor.introduction}}</p1>
			</div>
		</div>
	</div>
</template>

<script>
	export default {
		data() {
			return {
				doctor: ''
			}
		},
		methods: {

		},
		onShow() {
			this.doctor = uni.getStorageSync("doctorInfo");
		}
	}
</script>
</script>

<style>
	.card {
		background-color: #00BFA6;
		color: white;
		padding: 12px;
		background-image: url("https://movic-demo.oss-cn-shanghai.aliyuncs.com/images/2024/03/31/1711874962869.jpg");
		background-repeat: no-repeat;
		background-size: cover;
	}

	.card1 {
		background-color: #ffffff;
		color: #3b3b3b;
		padding: 20px;
		width: 100%;
		height: 100%;
		font-size: 30rpx;
		display: inline-block;
	}

	.profile {
		display: flex;
		align-items: center;
	}

	.doctor-image {
		border-radius: 10px;
		margin-right: 20px;
		width: 70px;
		height: 70px;
	}

	.info .name {
		margin: 0;
		font-size: 15px;
		font-weight: bold;
	}

	.info .description,
	.info .hospital {
		margin: 5px 0;
	}

	.divider {
		width: 100%;
		height: 1px;
		background-color: #ccc;
	}

	strong {
		font-weight: bold;
		font-size: 35rpx;
	}

	p {
		font-size: 13px;
	}

	p1 {
		color: #8c8c8c;
	}
</style>