<template>
	<view class="detail">
		<view class="title">{{detail.title}}</view>
		<view class="info">
			<view class="author">编辑：{{detail.author}}</view>
			<view class="time">发布日期：{{detail.posttime}}</view>
		</view>
		<view class="content">
			<rich-text :nodes="detail.content"></rich-text>
		</view>
		<view class="description">
			声明：本站的内容均采集与腾讯新闻，如果侵权请联系管理（513894357@qq.com）进行整改删除，本站进行了内容采集不代表本站及作者观点，若有侵犯请及时联系管理员，谢谢您的支持。
		</view>
	</view>
</template>

<script>
	import {
		parseTime
	} from "@/utils/tool.js"

	export default {
		data() {
			return {
				options: null,
				detail: {},
				nextData: {}
			};
		},
		onLoad(e) {

			try {
				this.nextData = JSON.parse(e.value || '{}');
			} catch (error) {
				uni.showToast({ title: '文章参数无效', icon: 'none' });
				return;
			}

			// this.options = e;
			this.getDetail();
		},
		methods: {
			async getDetail() {
				let res = await this.$u.api.getByArticleId({
					id: this.nextData.id
				});
				if (res.code == 200) {



					res.data.posttime = parseTime(res.data.posttime)
					res.data.content = String(res.data.content || '').replace(/<img/gi, '<img style="max-width:100%"')
					this.detail = res.data

					uni.setNavigationBarTitle({
						title: this.detail.title
					})
				}
			},
		}
	}
</script>

<style lang="scss">
	.detail {
		padding: 30rpx;

		.title {
			font-size: 46rpx;
			color: #333;
		}

		.info {
			background: #e5e5e5;
			padding: 20rpx;
			font-size: 25rpx;
			color: #666;
			display: flex;
			justify-content: space-between;
			margin: 40rpx 0;
		}

		.content {
			padding-bottom: 50rpx;
		}

		.description {
			background: #FEF0F0;
			font-size: 26rpx;
			padding: 20rpx;
			color: #F89898;
			line-height: 1.8em;
		}
	}
</style>
