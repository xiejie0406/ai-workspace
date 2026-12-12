<template>
	<view class="u-wrap">
		<!-- <u-navbar :is-back="false" title="预约挂号" title-color="white" height=42 :background="background"></u-navbar> -->
		<!-- 左侧分类 -->
		<view class="u-menu-wrap">
			<scroll-view scroll-y scroll-with-animation class="u-tab-view menu-scroll-view" :scroll-top="scrollTop">
				<view v-for="(item, index) in depts" :key="index" class="u-tab-item"
					:class="[current==index ? 'u-tab-item-active' : '']" :data-current="index"
					@tap.stop="swichMenu(index,item.id)">
					<text class="u-line-1">{{item.name}}</text>
				</view>
			</scroll-view>
			<!-- 有测具体科室 -->
			<scroll-view scroll-y class="right-box">
				<view class="page-view">	
					<view v-if="deptLoading || !depts.length" class="empty-state">{{ deptLoading ? '正在加载科室…' : deptError || '暂无可预约科室' }}</view>
					<view v-else-if="detailLoading || !deptdetail.length" class="empty-state">{{ detailLoading ? '正在加载科室详情…' : detailError || '当前科室暂无预约入口' }}</view>
					<view class="class-item">
						<u-cell-group>
<!-- 							<u-cell-item v-for="item in deptdetail" :icon="item.icon" :key="item.id" :title="item.name"
								value="预约" @click="navigateToIndexPage(item.deptId)"></u-cell-item> -->
								
							<u-cell-item v-for="item in deptdetail" :key="item.id" :title="item.name"
								value="预约" @click="navigateToIndexPage(item.deptId)"></u-cell-item>
						</u-cell-group>
					</view>
				</view>
				
			</scroll-view>
		</view>
	</view>
</template>

<script>
	export default {
		data() {
			return {
				depts: [],
				deptdetail:[],
				deptLoading: true,
				detailLoading: false,
				deptError: '',
				detailError: '',
				selectedDeptId: null,
				scrollTop: 0, //tab标题的滚动条位置
				current: 0, // 预设当前项的值
				menuHeight: 0, // 左边菜单的高度
				menuItemHeight: 0, // 左边菜单item的高度
				// 导航栏背景
				background: {
					backgroundImage: 'linear-gradient(45deg, rgb(28, 187, 180), rgb(141, 198, 63))'
				},
			}
		},
		onLoad() {
			this.getDeptData();
		},
		computed: {

		},
		methods: {
			async getDeptData() {
				this.deptLoading = true
				this.deptError = ''
				try {
					const res = await this.$u.api.getDeptData()
					this.depts = (Array.isArray(res.data) ? res.data : []).filter(item => item && Number.isInteger(Number(item.id)) && Number(item.id) > 0)
					this.current = 0
					if (this.depts.length) await this.getDeptdetail(this.depts[0].id)
				} catch (error) {
					this.deptError = error.message || '科室加载失败，请稍后重试'
				} finally {
					this.deptLoading = false
				}
			},
			async getDeptdetail(id) {
				this.selectedDeptId = id
				this.deptdetail = []
				this.detailError = ''
				this.detailLoading = true
				try {
					const res = await this.$u.api.getDeptdetail({ id })
					if (this.selectedDeptId === id) this.deptdetail = Array.isArray(res.data) ? res.data : []
				} catch (error) {
					if (this.selectedDeptId === id) this.detailError = error.message || '科室详情加载失败，请稍后重试'
				} finally {
					if (this.selectedDeptId === id) this.detailLoading = false
				}
			},
			// 跳转到预约界面
			navigateToIndexPage(deptId) {
				// 保留当前页面，跳转到应用内的某个页面
				uni.navigateTo({
					url: '/pages/guahao/appointment/appointment?deptId=' + deptId
				});
			},
			
			// 点击左边的栏目切换
			async swichMenu(index,id) {
				if (index == this.current) return;
				this.current = index;
				this.getDeptdetail(id);
				// 如果为0，意味着尚未初始化
				if (this.menuHeight == 0 || this.menuItemHeight == 0) {
					await this.getElRect('menu-scroll-view', 'menuHeight');
					await this.getElRect('u-tab-item', 'menuItemHeight');
				}
				// 将菜单菜单活动item垂直居中
				this.scrollTop = index * this.menuItemHeight + this.menuItemHeight / 2 - this.menuHeight / 2;
				// 点击左侧，获取右边数据
			},
			
			
			
			// 获取一个目标元素的高度
			getElRect(elClass, dataVal) {
				new Promise((resolve, reject) => {
					const query = uni.createSelectorQuery().in(this);
					query.select('.' + elClass).fields({
						size: true
					}, res => {
						// 如果节点尚未生成，res值为null，循环调用执行
						if (!res) {
							setTimeout(() => {
								this.getElRect(elClass);
							}, 10);
							return;
						}
						this[dataVal] = res.height;
					}).exec();
				})
			}
		}
	}
</script>

<style lang="scss" scoped>
	.u-wrap {
		height: calc(100vh);
		/* #ifdef H5 */
		height: calc(100vh - var(--window-top));
		/* #endif */
		display: flex;
		flex-direction: column;
	}

	.u-search-box {
		padding: 18rpx 30rpx;
	}

	.u-menu-wrap {
		flex: 1;
		display: flex;
		overflow: hidden;
	}

	.u-search-inner {
		background-color: rgb(234, 234, 234);
		border-radius: 100rpx;
		display: flex;
		align-items: center;
		padding: 10rpx 16rpx;
	}

	.u-search-text {
		font-size: 26rpx;
		color: $u-tips-color;
		margin-left: 10rpx;
	}

	.u-tab-view {
		width: 200rpx;
		height: 100%;
	}

	.u-tab-item {
		height: 110rpx;
		background: #f6f6f6;
		box-sizing: border-box;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 26rpx;
		color: #444;
		font-weight: 400;
		line-height: 1;
	}

	.u-tab-item-active {
		position: relative;
		color: #000;
		font-size: 30rpx;
		font-weight: 600;
		background: #fff;
	}

	.u-tab-item-active::before {
		content: "";
		position: absolute;
		border-left: 4px solid $u-type-primary;
		height: 32rpx;
		left: 0;
		top: 39rpx;
	}

	.u-tab-view {
		height: 100%;
	}

	.right-box {
		background-color: rgb(250, 250, 250);
	}

	.page-view {
		padding: 16rpx;
	}
	.empty-state { padding: 36rpx 16rpx; color: #909399; line-height: 1.8; }

	.class-item {
		margin-bottom: 30rpx;
		background-color: #fff;
		padding: 16rpx;
		border-radius: 8rpx;
	}

	.item-title {
		font-size: 26rpx;
		color: $u-main-color;
		font-weight: bold;
	}

	.item-menu-name {
		font-weight: normal;
		font-size: 24rpx;
		color: $u-main-color;
	}

	.item-container {
		display: flex;
		flex-wrap: wrap;
	}

	.thumb-box {
		width: 33.333333%;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-direction: column;
		margin-top: 20rpx;
	}

	.item-menu-image {
		width: 120rpx;
		height: 120rpx;
	}
</style>
