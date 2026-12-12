<!-- 
	智慧医疗小程序 - 我的页面
	功能：用户信息展示、功能菜单、个人中心管理
	设计：简洁医疗风格，完美自适应布局
-->
<template>
	<view class="my-container">
		<!-- ==================== 用户信息区域 (30%) ==================== -->
		<view class="user-header">
			<!-- 背景装饰 -->
			<view class="header-bg">
				<view class="bg-circle circle-1"></view>
				<view class="bg-circle circle-2"></view>
				<view class="bg-circle circle-3"></view>
			</view>

			<!-- 用户头像和信息 -->
			<view class="user-info">
				<view class="avatar-container">
					<image class="user-avatar"
						:src="user_data.avatarUrl == '' ? '/static/other/touxiang.svg.png' : user_data.avatarUrl"
						mode="aspectFill"></image>
					<view class="avatar-ring"></view>
				</view>
				<view class="user-details">
					<text class="user-name" :class="user_data.nickName == '' ? 'login-btn' : 'user-logged'"
						@click="handleLogin">
						{{ user_data.nickName == '' ? '点击登录' : user_data.nickName }}
					</text>
					<text class="user-desc" v-if="user_data.nickName != ''">智慧医疗用户</text>
				</view>
			</view>

			<!-- 统计信息卡片 -->
			<view class="stats-card">
				<view class="stats-item" v-for="(item, index) in information" :key="index"
					@click="handleStatsClick(index)">
					<text class="stats-number">{{ item.number }}</text>
					<text class="stats-label">{{ item.title }}</text>
				</view>
			</view>
		</view>

		<!-- ==================== 功能菜单区域 (70%) ==================== -->
		<view class="menu-section">
			<view class="section-header">
				<view class="section-title">
					<view class="title-icon">
						<text class="icon-text">🏥</text>
					</view>
					<text class="title-text">我的服务</text>
				</view>
				<view class="title-decoration"></view>
			</view>

			<view class="menu-container">
				<view class="menu-grid">
					<view class="menu-item" v-for="(item, index) in orderData" :key="index"
						@click="navigateToPage(item.path)">
						<view class="menu-icon-container">
							<image class="menu-icon" :src="item.icon" mode="aspectFit"></image>
							<view class="icon-glow"></view>
						</view>
						<text class="menu-title">{{ item.title }}</text>
					</view>
				</view>
			</view>
		</view>

		<!-- ==================== 底部安全区域 ==================== -->
		<view class="safe-bottom"></view>
	</view>
</template>

<script>
export default {
	// ==================== 页面数据定义 ====================
	data() {
		return {
			// 导航栏背景（保留原有配置）
			background: {
				backgroundImage: 'linear-gradient(45deg, rgb(28, 187, 180), rgb(141, 198, 63))'
			},

			// 用户数据
			user_data: {
				avatarUrl: '',
				nickName: ''
			},

			// 统计信息
			information: [{
				number: '—',
				title: '健康分'
			}, {
				number: '—',
				title: '优惠券'
			}, {
				number: '—',
				title: '消息'
			}],

			// 功能菜单数据
			orderData: [{
				icon: '/static/mine/jiuzhenren.svg.png',
				title: '我的信息',
				path: '/pages/my/my-patient/my-patient'
			}, {
				icon: '/static/mine/guahao.svg.png',
				title: '我的挂号',
				path: '/pages/my/my-registration/my-registration'
			}, {
				icon: '/static/mine/xinguanyimiao.svg.png',
				title: '医疗记录',
				path: '/pages/my/medicalscord/medicalscord'
			}, {
				icon: 'https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/my/%E6%94%B6%E9%93%B6%E5%8C%BA.png',
				title: '看诊费用',
				path: '/pages/my/medicalexpense/medicalexpense'
			}, {
				icon: 'https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/my/%E4%BD%8F%E9%99%A2%E4%BF%A1%E6%81%AF.png',
				title: '住院信息',
				path: '/pages/my/hospitalization/hospitalization'
			}, {
				icon: 'https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/my/%E6%88%91%E7%9A%84%E4%BD%93%E6%A3%80.png',
				title: '我的体检',
				path: '/pages/my/physicalexamination/physicalexamination'
			}, {
				icon: 'https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/my/HPV.png',
				title: 'HPV查询',
				path: '/pages/my/hpv-view/hpv-view'
			}, {
				icon: 'https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/index/%E9%A2%84%E9%98%B2%E6%8E%A5%E7%A7%8D.png',
				title: '新冠接种',
				path: '/pages/my/vaccine/xinguan/xinguan'
			}, {
				icon: 'https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/index/icon%EF%BC%8F%E6%A0%B8%E9%85%B8%E6%A3%80%E6%B5%8B%E7%82%B9.png',
				title: '核酸记录',
				path: '/pages/my/vaccine/nucleic-acid/nucleic-acid'
			}, {
				icon: 'https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/my/%E8%AE%BE%E7%BD%AE.png',
				title: '设置',
				path: '/pages/my/logout/logout'
			}]
		}
	},

	// ==================== 页面生命周期 ====================
	onShow() {
		this.loadUserData();
	},

	// ==================== 页面方法定义 ====================
	methods: {
		/**
		 * ==================== 数据处理方法 ====================
		 */

		/**
		 * 加载用户数据
		 */
		loadUserData() {
			try {
				// 从本地存储中获取用户数据
				const user = uni.getStorageSync('medicalUser');

				if (!user) {
					// 未登录状态
					this.user_data.avatarUrl = '';
					this.user_data.nickName = '';
				} else {
					// 已登录状态
					this.user_data.avatarUrl = user.avatar || '';
					this.user_data.nickName = user.name || user.nickName || user.userName || '';

				}
			} catch (error) {

				this.user_data.avatarUrl = '';
				this.user_data.nickName = '';
			}
		},

		/**
		 * ==================== 交互处理方法 ====================
		 */

		/**
		 * 处理登录点击
		 */
		handleLogin() {
			if (this.user_data.nickName == '') {
				uni.navigateTo({
					url: "/pages/login/login"
				});
			}
		},

		/**
		 * 处理统计信息点击
		 */
		handleStatsClick(index) {
			switch (index) {
				case 0:
					// 健康分功能
					uni.showToast({
						title: '健康分功能开发中',
						icon: 'none'
					});
					break;
				case 1:
					// 优惠券
					uni.navigateTo({
						url: "/pages/my/coupon/coupon"
					});
					break;
				case 2:
					// 消息功能
					uni.showToast({
						title: '消息功能开发中',
						icon: 'none'
					});
					break;
			}
		},

		/**
		 * 页面导航
		 */
		navigateToPage(path) {
			if (!path) {
				uni.showToast({
					title: '页面开发中',
					icon: 'none'
				});
				return;
			}

			try {
				uni.navigateTo({
					url: path
				});
			} catch (error) {

				uni.showToast({
					title: '页面跳转失败',
					icon: 'none'
				});
			}
		}
	}
}
</script>

<!-- ==================== 页面样式定义 ==================== -->
<style scoped>
/* ==================== 全局样式 ==================== */
page {
	background-color: #f8faff;
}

.my-container {
	min-height: 100vh;
	display: flex;
	flex-direction: column;
	background-color: #f8faff;
}

/* ==================== 用户信息区域 (30%) ==================== */
.user-header {
	height: 30vh;
	position: relative;
	background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
	padding: 40rpx 30rpx 30rpx;
	display: flex;
	flex-direction: column;
	justify-content: space-between;
	overflow: hidden;
}

/* 背景装饰 */
.header-bg {
	position: absolute;
	top: 0;
	left: 0;
	right: 0;
	bottom: 0;
	overflow: hidden;
}

.bg-circle {
	position: absolute;
	border-radius: 50%;
	background: rgba(255, 255, 255, 0.1);
}

.circle-1 {
	width: 200rpx;
	height: 200rpx;
	top: -100rpx;
	right: -50rpx;
	animation: float1 6s ease-in-out infinite;
}

.circle-2 {
	width: 150rpx;
	height: 150rpx;
	bottom: -75rpx;
	left: -30rpx;
	animation: float2 8s ease-in-out infinite;
}

.circle-3 {
	width: 100rpx;
	height: 100rpx;
	top: 50%;
	right: 20rpx;
	animation: float3 7s ease-in-out infinite;
}

@keyframes float1 {

	0%,
	100% {
		transform: translateY(0px) rotate(0deg);
	}

	50% {
		transform: translateY(-20rpx) rotate(180deg);
	}
}

@keyframes float2 {

	0%,
	100% {
		transform: translateY(0px) rotate(0deg);
	}

	50% {
		transform: translateY(-15rpx) rotate(-180deg);
	}
}

@keyframes float3 {

	0%,
	100% {
		transform: translateY(0px) scale(1);
	}

	50% {
		transform: translateY(-10rpx) scale(1.1);
	}
}

/* 用户信息 */
.user-info {
	position: relative;
	z-index: 2;
	display: flex;
	align-items: center;
	margin-bottom: 20rpx;
}

.avatar-container {
	position: relative;
	margin-right: 30rpx;
}

.user-avatar {
	width: 100rpx;
	height: 100rpx;
	border-radius: 50%;
	border: 3rpx solid rgba(255, 255, 255, 0.8);
	box-shadow: 0 8rpx 25rpx rgba(0, 0, 0, 0.15);
}

.avatar-ring {
	position: absolute;
	top: -8rpx;
	left: -8rpx;
	right: -8rpx;
	bottom: -8rpx;
	border: 2rpx solid rgba(255, 255, 255, 0.3);
	border-radius: 50%;
	animation: pulse 2s infinite;
}

@keyframes pulse {
	0% {
		transform: scale(1);
		opacity: 1;
	}

	100% {
		transform: scale(1.1);
		opacity: 0;
	}
}

.user-details {
	flex: 1;
	display: flex;
	flex-direction: column;
}

.user-name {
	font-size: 32rpx;
	font-weight: bold;
	margin-bottom: 8rpx;
	color: #fff;
}

.login-btn {
	background: rgba(255, 255, 255, 0.25);
	padding: 12rpx 24rpx;
	border-radius: 40rpx;
	text-align: center;
	border: 2rpx solid rgba(255, 255, 255, 0.4);
	transition: all 0.3s ease;
	width: 160rpx;
	backdrop-filter: blur(10rpx);
}

.login-btn:active {
	background: rgba(255, 255, 255, 0.35);
	transform: scale(0.95);
}

.user-logged {
	pointer-events: none;
}

.user-desc {
	font-size: 22rpx;
	color: rgba(255, 255, 255, 0.8);
}

/* 统计信息卡片 */
.stats-card {
	position: relative;
	z-index: 2;
	background: rgba(255, 255, 255, 0.95);
	border-radius: 16rpx;
	padding: 25rpx 15rpx;
	display: flex;
	justify-content: space-around;
	box-shadow: 0 8rpx 30rpx rgba(0, 0, 0, 0.1);
	backdrop-filter: blur(10rpx);
}

.stats-item {
	display: flex;
	flex-direction: column;
	align-items: center;
	flex: 1;
	cursor: pointer;
	transition: transform 0.2s ease;
	border-radius: 12rpx;
	padding: 10rpx;
}

.stats-item:active {
	transform: scale(0.95);
	background: rgba(102, 126, 234, 0.1);
}

.stats-number {
	font-size: 36rpx;
	font-weight: bold;
	color: #5677fc;
	margin-bottom: 6rpx;
}

.stats-label {
	font-size: 22rpx;
	color: #666;
	font-weight: 500;
}

/* ==================== 功能菜单区域 (70%) ==================== */
.menu-section {
	flex: 1;
	min-height: 70vh;
	background-color: #f8faff;
	padding: 30rpx 30rpx 0;
}

.section-header {
	margin-bottom: 25rpx;
}

.section-title {
	display: flex;
	align-items: center;
	margin-bottom: 15rpx;
}

.title-icon {
	width: 50rpx;
	height: 50rpx;
	background: linear-gradient(135deg, #5677fc 0%, #764ba2 100%);
	border-radius: 12rpx;
	display: flex;
	align-items: center;
	justify-content: center;
	margin-right: 15rpx;
	box-shadow: 0 4rpx 15rpx rgba(86, 119, 252, 0.3);
}

.icon-text {
	font-size: 24rpx;
	color: #fff;
}

.title-text {
	font-size: 30rpx;
	font-weight: bold;
	color: #333;
}

.title-decoration {
	height: 3rpx;
	background: linear-gradient(90deg, #5677fc 0%, transparent 100%);
	border-radius: 2rpx;
	width: 100rpx;
}

.menu-container {
	background: #fff;
	border-radius: 20rpx;
	box-shadow: 0 6rpx 30rpx rgba(0, 0, 0, 0.08);
	overflow: hidden;
}

.menu-grid {
	padding: 25rpx 20rpx;
	/* 使用 Grid 布局实现完美的 4 列自适应 */
	display: grid;
	grid-template-columns: repeat(4, 1fr);
	gap: 25rpx 15rpx;
}

.menu-item {
	display: flex;
	flex-direction: column;
	align-items: center;
	padding: 15rpx 8rpx;
	border-radius: 12rpx;
	transition: all 0.3s ease;
	cursor: pointer;
	position: relative;
}

.menu-item:active {
	background: linear-gradient(135deg, #f8f9ff 0%, #e8f2ff 100%);
	transform: translateY(-3rpx);
}

.menu-icon-container {
	position: relative;
	width: 65rpx;
	height: 65rpx;
	display: flex;
	align-items: center;
	justify-content: center;
	background: linear-gradient(135deg, #f8f9ff 0%, #e8f2ff 100%);
	border-radius: 16rpx;
	margin-bottom: 12rpx;
	box-shadow: 0 3rpx 12rpx rgba(86, 119, 252, 0.15);
	overflow: hidden;
}

.menu-icon {
	width: 40rpx;
	height: 40rpx;
	z-index: 2;
}

.icon-glow {
	position: absolute;
	top: 50%;
	left: 50%;
	width: 30rpx;
	height: 30rpx;
	background: radial-gradient(circle, rgba(86, 119, 252, 0.3) 0%, transparent 70%);
	border-radius: 50%;
	transform: translate(-50%, -50%);
	animation: glow 3s ease-in-out infinite;
}

@keyframes glow {

	0%,
	100% {
		opacity: 0.5;
		transform: translate(-50%, -50%) scale(1);
	}

	50% {
		opacity: 1;
		transform: translate(-50%, -50%) scale(1.2);
	}
}

.menu-title {
	font-size: 22rpx;
	color: #333;
	text-align: center;
	line-height: 1.2;
	font-weight: 500;
	max-width: 100%;
	overflow: hidden;
	text-overflow: ellipsis;
	white-space: nowrap;
}

/* ==================== 底部安全区域 ==================== */
.safe-bottom {
	height: 30rpx;
	background-color: #f8faff;
}

/* ==================== 响应式适配 ==================== */

/* 小屏幕适配 */
@media screen and (max-width: 375px) {
	.menu-grid {
		gap: 20rpx 12rpx;
		padding: 20rpx 15rpx;
	}

	.menu-icon-container {
		width: 60rpx;
		height: 60rpx;
	}

	.menu-icon {
		width: 36rpx;
		height: 36rpx;
	}

	.menu-title {
		font-size: 20rpx;
	}
}

/* 大屏幕适配 */
@media screen and (min-width: 414px) {
	.menu-grid {
		gap: 30rpx 18rpx;
		padding: 30rpx 25rpx;
	}

	.menu-icon-container {
		width: 70rpx;
		height: 70rpx;
	}

	.menu-icon {
		width: 44rpx;
		height: 44rpx;
	}

	.menu-title {
		font-size: 24rpx;
	}
}
</style>