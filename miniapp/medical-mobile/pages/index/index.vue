<template>
	<view>
		<!-- <u-navbar :is-back="false" title="从化人民医院" title-color="white" height=42 :background="background"></u-navbar> -->
		<!-- 轮播图组件 -->
		<u-swiper :list="imgheader" keyName="image" :title=true :autoplay="true" height=300 interval='2000' circular
			mode="none"></u-swiper>
		<!-- 公告栏 -->
		<view>
			<u-notice-bar type="error" :close-icon="true" mode="horizontal" :list="noticelist"></u-notice-bar>
		</view>
		<!-- 分类部分 -->
		<view class="cates">
			<view class="cate-item" v-for="(cateItem,cateIndex) in vaccine" :key="cateIndex" @click="get(cateIndex)">
				<image :src="cateItem.image"></image>
				<text>{{cateItem.title}}</text>
			</view>
		</view>

		<view class="cates">
			<view class="cate-item" v-for="(cateItem,cateIndex) in vaccine1" :key="cateIndex"
				@click="getTwo(cateIndex)">
				<image :src="cateItem.image"></image>
				<text>{{cateItem.title}}</text>
			</view>
		</view>
		<scroll-view class="scroll" scroll-x="true">
			<view class="re-me-ex">
				<view class="re-me-ex-view" @click="regMedex(0)">
					<text class="re-me-ex-title">每周准时开号</text>
					<text class="re-me-ex-lable">预约挂号</text>
					<image mode="widthFix"
						src="https://diancan-1252107261.cos.accelerate.myqcloud.com/yiliao/two-guahao.png"></image>
				</view>
				<view class="re-me-ex-view" @click="regMedex(1)">
					<text class="re-me-ex-title">当天出报告</text>
					<text class="re-me-ex-lable">健康体检</text>
					<image mode="widthFix"
						src="https://diancan-1252107261.cos.accelerate.myqcloud.com/yiliao/two-tijian.png"></image>
				</view>
			</view>
		</scroll-view>

		<!-- 热门挂号 -->
		<view class="online-title" style="margin-top: 10px;">
			<view>科普文章</view>
			<view class="online-More">
				<text style="font-size: 12px;">查看更多 ></text>
			</view>
		</view>


		<view class="wrap">
			<!-- <u-button @click="clear">清空列表</u-button> -->
			<u-waterfall v-model="flowList" ref="uWaterfall">
				<template v-slot:left="{leftList}">
					<view class="demo-warter" v-for="(item, index) in leftList" :key="index"
						@click="openArticle(item.id)">
						<!-- 警告：微信小程序中需要hx2.8.11版本才支持在template中结合其他组件，比如下方的lazy-load组件 -->
						<u-lazy-load border-radius="10" :image="item.image"
							:index="index"></u-lazy-load>
						<view class="demo-title">
							{{item.title}}
						</view>
						<view class="demo-price">
							&nbsp;&nbsp;{{item.introduce}}
						</view>
						<view class="demo-tag">
							<view class="demo-tag-owner">
								医疗
							</view>
							<view class="demo-tag-text">
								龙川县人民医院
							</view>
						</view>
						<view class="demo-shop">
							关键词：<u-tag :text="item.tag" type="success" size="mini" />
						</view>
						<u-icon name="close-circle-fill" color="#fa3534" size="34" class="u-close"
							@click="remove(item.id)"></u-icon>
					</view>
				</template>
				<template v-slot:right="{rightList}">
					<view class="demo-warter" v-for="(item, index) in rightList" :key="index"
						@click="openArticle(item.id)">
						<u-lazy-load border-radius="10" :image="item.image"
							:index="index"></u-lazy-load>
						<view class="demo-title">
							{{item.title}}
						</view>
						<view class="demo-price">
							{{item.introduce}}
						</view>
						<view class="demo-tag">
							<view class="demo-tag-owner">
								医疗
							</view>
							<view class="demo-tag-text">
								龙川县人民医院
							</view>
						</view>
						<view class="demo-shop">
							关键词：<u-tag :text="item.tag" type="warning" size="mini" />
						</view>
						<u-icon name="close-circle-fill" color="#fa3534" size="34" class="u-close"
							@click="remove(item.id)"></u-icon>
					</view>
				</template>
			</u-waterfall>
			<u-loadmore bg-color="rgb(240, 240, 240)" v-if="showLoadMore" :status="loadStatus" @loadmore="addRandomData"></u-loadmore>
			<div v-else style="text-align: center;margin: 10px 0;">没有更多数据了</div>
		</view>


	</view>
</template>

<script>
	export default {
		data() {
			return {
				showLoadMore: true,
				// 头部轮播图
				imgheader: [{
					image: 'https://movic-demo.oss-cn-shanghai.aliyuncs.com/static/index_img/8ff6d69bf3b3c7fece42f12c49aeff7.jpg',
					title: '预约挂号，便捷就医体验！'
				}, {
					image: 'https://movic-demo.oss-cn-shanghai.aliyuncs.com/static/index_img/cb5355d9678a2aecf3d926d3b6d13d2.jpg',
					title: '健康第一，勤洗手、戴口罩！'
				}, {
					image: 'https://movic-demo.oss-cn-shanghai.aliyuncs.com/static/index_img/e0d8d5143e06968ace44716525e70df.jpg',
					title: '关爱陪护，限制人数，保障安全就医！'
				}],
				// 通知公告数组
				noticelist: [
					'尊敬的患者及家属：请注意，本院已全面实行预约就诊制度，如需就医，请提前电话预约，谢谢配合。 重要通知：为确保医院安全，入院前须接受核酸检测，详询医护人员。温馨提示：为降低交叉感染风险，请尽量减少陪同人员，仅限一人陪护。 注意事项：进入医院请保持社交距离，戴口罩、勤洗手，共同营造安全就医环境。'
				],


				// 宫格数据
				vaccine: [{
						image: "https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/index/%E5%8C%BB%E7%94%9F.png",
						title: "医生介绍"
					},
					{
						image: "https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/index/HPV%E7%96%AB%E8%8B%97.png",
						title: "HPV疫苗"
					},
					{
						image: "https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/index/%E5%9C%B0%E5%9B%BE.png",
						title: "地图导航"
					},
					{
						image: "https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/index/%E5%9B%BE%E6%96%87%E5%92%A8%E8%AF%A2.png",
						title: "图文咨询"
					},

				],
				// 宫格数据
				vaccine1: [{
						image: "https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/index/%E6%96%B0%E5%86%A0%E7%96%AB%E8%8B%97%20%281%29.png",
						title: "新冠疫苗"
					},
					{
						image: "https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/index/%E6%A0%B8%E9%85%B8%E6%A3%80%E6%B5%8B%20%281%29.png",
						title: "核酸检测"
					},
					{
						image: "https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/my/%E6%B7%BB%E5%8A%A0%E5%B0%B1%E8%AF%8A%E4%BA%BA.png",
						title: "添加就诊人"
					},
					{
						image: "https://movic-demo.oss-cn-shanghai.aliyuncs.com/icon/my/%E4%BC%98%E6%83%A0%E5%88%B8%20%281%29.png",
						title: "优惠券"
					},

				],


				//瀑布流
				loadStatus: 'loadmore',
				flowList: [],
				list: [],
				page:1,
				// 导航栏背景
				background: {
					backgroundImage: 'linear-gradient(45deg, rgb(28, 187, 180), rgb(141, 198, 63))'
				}


			}
		},
		onLoad() {
			//瀑布流
			this.addRandomData();
		},
		//瀑布流
		onReachBottom() {
			this.loadStatus = 'loading';
			// 模拟数据加载
			setTimeout(() => {
				this.addRandomData();
				this.loadStatus = 'loadmore';
			}, 100)
		},
		methods: {
			openArticle(id) {
				let obj = JSON.stringify({
					id
				})
				// 切换的是导航栏外的其它页面（这里选这个）
				uni.navigateTo({
					url: '/pages/index/detail/detail?value=' + obj
				})
			},
			getImagePath(img) {
				// 如果使用require引用图片，需要使用正确的路径
				return require('@/static/' + img)
			},
			// 热门挂号
			regMedex(index) {
				switch (index) {
					case 0:
						// 切换的是导航栏
						uni.switchTab({
							url: '/pages/guahao/guahao'
						})
						break;
					case 1:
						// 切换的是导航栏外的其它页面（这里选这个）
						uni.navigateTo({
							url: "/pages/index/tijian/tijian"
						})
				}
			},
			// 瀑布流
			async addRandomData() {
				let res = await this.$u.api.getArticle({
					page: this.page,
					limit: 10
				})
				this.page++;

				if (res.code === 200) {
					if (res.data.records !== null && res.data.records.length > 0) {
					    // 如果res.data.records不为null或undefined，则执行下面的逻辑
					    this.list = res.data.records;	    
						for (let i = 0; i < this.list.length; i++) {
							let item = JSON.parse(JSON.stringify(this.list[i]))
							this.flowList.push(item);
						}
					} else {
						this.showLoadMore = false;
					    // uni.showToast({
					    // 	icon: "error",
					    // 	title: "没有更多数据了！！"
					    // })
					}
				} else {
					uni.showToast({
						title: '失败',
						content: res.message
					})
				}

				
			},
			remove(id) {
				this.$refs.uWaterfall.remove(id);
			},
			clear() {
				this.$refs.uWaterfall.clear();
			},
			// 点击跳转页面
			get(index) {

				switch (index) {
					case 0:
						uni.navigateTo({
							url: "/pages/index/doctor/doctor"
						});
						break;
					case 1:
						uni.navigateTo({
							url: "/pages/index/hpv/hpv"
						});
						break;
					case 2:
						uni.navigateTo({
							url: "/pages/index/map/map"
						});
						break;
					case 3:
						uni.navigateTo({
							url: "/pages/graphics/index"
						});
						break;
				}
			},
			getTwo(index) {

				switch (index) {
					case 0:
						uni.navigateTo({
							url: "/pages/vaccine/xinguan-vaccine/xinguan-vaccine"
						});
						break;
					case 1:
						uni.navigateTo({
							url: "/pages/vaccine/nucleic-acid/nucleic-acid"
						});
						break;
					case 2:
						uni.navigateTo({
							url: "/pages/my/my-patient/my-patient"
						});
						break;
					case 3:
						uni.navigateTo({
							url: "/pages/index/coupon/coupon"
						});
						break;
				}
			}
		}
	}
</script>

<style lang="scss">
	// 宫格数据
	.cates {
		width: 100%;
		height: 150rpx;
		background-color: #fff;
		display: flex;
		align-items: center;
		justify-content: space-around;

		.cate-item {
			width: 20%;
			height: 140rpx;
			display: flex;
			flex-direction: column;
			align-items: center;
			justify-content: space-around;

			image {
				width: 70rpx;
				height: 70rpx;
			}
		}
	}

	// 预约、体检图片
	.re-me-ex {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 0 10rpx;
	}

	.re-me-ex-view {
		position: relative;
		height: 200rpx;
		width: 48%;
	}

	.re-me-ex-view image {
		width: 150rpx;
		display: block;
		position: absolute;
		bottom: 0;
		right: 20rpx;
	}

	.re-me-ex view:nth-child(1) text:nth-child(1) {
		color: #0042ff;
	}

	.re-me-ex view:nth-child(2) text:nth-child(1) {
		color: #dc6200;
	}

	.re-me-ex view:nth-child(1) {
		background-image: linear-gradient(to right, #d7dfff 10%, #5a9fff 100%);
		border-radius: 20rpx;
	}

	.re-me-ex view:nth-child(2) {
		background-image: linear-gradient(to right, #ffdbb4 10%, #ffc56b 100%);
		border-radius: 20rpx;
	}

	.re-me-ex-title {
		position: absolute;
		top: 20rpx;
		left: 20rpx;
		font-size: 40rpx;
	}

	.re-me-ex-lable {
		font-size: 30rpx;
		color: #ffffff;
		position: absolute;
		top: 90rpx;
		left: 20rpx;
	}

	/* 在线挂号 */
	.online-title {
		display: flex;
		justify-content: space-between;
		align-items: center;
		padding: 20rpx 10rpx 10rpx 10rpx;
		font-weight: bold;
	}

	.online-title view:nth-child(1) {
		font-size: 35rpx;
	}

	.online-More {
		display: flex;
		align-items: center;
	}

	.online-More image {
		width: 40rpx;
		height: 40rpx;
		display: block;
		margin-left: 10rpx;
	}

	.online-reg {
		display: flex;
		justify-content: space-around;
		flex-wrap: wrap;
		margin: 10rpx 0;
	}

	.online-reg image {
		width: 50rpx;
		height: 70rpx;
	}

	.online-reg view {
		width: calc(33% - 30rpx*2);
		margin: 10rpx;
		padding: 20rpx;
		display: flex;
		align-items: center;
		font-size: 28rpx;
		justify-content: space-between;
		border-radius: 10rpx;
	}

	/* 瀑布流 */
	.demo-warter {
		border-radius: 8px;
		margin: 5px;
		background-color: #ffffff;
		padding: 8px;
		position: relative;
	}

	.u-close {
		position: absolute;
		top: 32rpx;
		right: 32rpx;
	}

	.demo-image {
		width: 100%;
		border-radius: 4px;
	}

	.demo-title {
		font-size: 30rpx;
		margin-top: 5px;
		color: $u-main-color;
	}

	.demo-tag {
		display: flex;
		margin-top: 5px;
	}

	.demo-tag-owner {
		background-color: $u-type-error;
		color: #FFFFFF;
		display: flex;
		align-items: center;
		padding: 4rpx 14rpx;
		border-radius: 50rpx;
		font-size: 20rpx;
		line-height: 1;
	}

	.demo-tag-text {
		border: 1px solid $u-type-primary;
		color: $u-type-primary;
		margin-left: 10px;
		border-radius: 50rpx;
		line-height: 1;
		padding: 4rpx 14rpx;
		display: flex;
		align-items: center;
		border-radius: 50rpx;
		font-size: 20rpx;
	}

	.demo-price {
		font-size: 25rpx;
		/* 以 rpx 为单位设置字体大小 */
		color: black;
		margin-top: 5px;
		text-indent: 15px;
		/* 设置首行缩进为 20 像素，你可以根据需要调整这个值 */
	}

	.demo-shop {
		font-size: 22rpx;
		color: $u-tips-color;
		margin-top: 5px;
	}
</style>
