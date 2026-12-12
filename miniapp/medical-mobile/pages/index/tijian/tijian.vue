<template>
	<div>
		<view class="">
			<!-- 筛选条件下拉菜单 -->
			<u-dropdown ref="uDropdown" @open="open" @close="close">
				<u-dropdown-item v-model="value1" title="全部" :options="options1" @change="change"></u-dropdown-item>
				<u-dropdown-item v-model="value2" title="销量" :options="options2" @change="change2"></u-dropdown-item>
				<u-dropdown-item v-model="value3" title="价格" :options="options3" @change="change3"></u-dropdown-item>
			</u-dropdown>
		</view>

		<!-- 列表
		 1、使用v-for遍历这个数组
		 2、展示数据到合适的位置 | {{}}
		 -->
		<view class="phy-exam-back" v-for="(item,index) in filteredList"
			:key="index" @click="phyDetail(item.id)">
			<text class="phy-exam-type">{{item.title}}</text>
			<view class="phy-exam-flex">
				<image :src="item.imageUrl" mode="aspectFill"></image>
				<view>
					<text class="phy-exam-title">{{item.applicablePeople}}</text>
					<text class="phy-exam-label">{{ item.description }}</text>
				</view>
			</view>
			<view class="phy-exam-price">
				<text>已约{{ item.reservedQuantity }}</text>
				<text>￥{{ item.price }}</text>
			</view>
		</view>
		<view style="height:300rpx"></view>
	</div>

</template>

<script>
	export default {
		data() {
			return {
				value1: 1,
				value2: 2,
				value3: 3,
				options1: [{
						label: '默认排序',
						value: 1,
					},
					{
						label: '老年',
						value: 2,
					},
					{
						label: '女性',
						value: 3,
					}
				],
				options2: [{
						label: '升序',
						value: 1,
					},
					{
						label: '降序',
						value: 2,
					},
				],
				options3: [{
						label: '升序',
						value: 1,
					},
					{
						label: '降序',
						value: 2,
					},
				],
				physicalExaminationData: '', // 用于存储获取到的物理检查数据 
				filteredList:'',
				// 显示或隐藏弹窗
				conview: false,


			};
		},
		methods: {

			async fetchPhysicalExaminationData() {
				let res = await this.$u.api.getPhysicalExamination()

				if (res.code === 200) {
					this.physicalExaminationData = res.data,
					this.filteredList= res.data
					
				} else {
					uni.showToast({
						title: '失败',
						content: res.message
					})
				}
			},

			// 到体检详情页
			phyDetail(id) {
				uni.navigateTo({
					url: "/pages/index/tijian/phydetail/phydetail?id=" + id
				})
			},

			open(index) {
				// 展开某个下来菜单时，先关闭原来的其他菜单的高亮
				// 同时内部会自动给当前展开项进行高亮
				this.$refs.uDropdown.highlight();
			},
			close(index) {
				// 关闭的时候，给当前项加上高亮
				// 当然，您也可以通过监听dropdown-item的@change事件进行处理
				this.$refs.uDropdown.highlight(index);
			},
			change(index) {

				if(index==1){
					this.filteredList=this.physicalExaminationData;
				}else if(index==2){
					this.filteredList=this.physicalExaminationData;
					this.filteredList = this.filteredList.filter(item => item.applicablePeople === "老年" || item.applicablePeople === "所有");
				}else if(index==3){
					this.filteredList=this.physicalExaminationData;
					this.filteredList = this.filteredList.filter(item => item.applicablePeople === "女性" || item.applicablePeople === "所有");
				}
			},
			change2(index) {
				if(index==1){
					this.filteredList.sort((a, b) => {  
					  if (a.reservedQuantity < b.reservedQuantity) {  
					    return -1;  
					  }  
					  if (a.reservedQuantity > b.reservedQuantity) {  
					    return 1;  
					  }  
					  return 0;  
					});
				}else{
					this.filteredList.sort((a, b) => {
					  if (a.reservedQuantity < b.reservedQuantity) {  
					    return 0;  
					  }  
					  if (a.reservedQuantity > b.reservedQuantity) {  
					    return -1;  
					  }  
					  return 0;  
					});
				}
			},
			change3(index) {
				if(index==1){
					this.filteredList.sort((a, b) => {  
					  if (a.price < b.price) {  
					    return -1;  
					  }  
					  if (a.price > b.price) {  
					    return 1;  
					  }  
					  return 0;  
					});
				}else{
					this.filteredList.sort((a, b) => {
					  if (a.price < b.price) {  
					    return 0;  
					  }  
					  if (a.price > b.price) {  
					    return -1;  
					  }  
					  return 0;  
					});
				}
			}

		},
		mounted() {
			this.fetchPhysicalExaminationData();
		},
		
	};
</script>

<style>
	page {
		background-color: #fafafa;
	}

	.Top-view {
		background-color: #ffffff;
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 0 50rpx;
		height: 100rpx;
		position: fixed;
		top: 0;
		right: 0;
		left: 0;
	}

	.Top-view view {
		display: flex;
		align-items: center;
	}

	.Top-view image {
		width: 20rpx;
		height: 20rpx;
		display: block;
		padding-left: 10rpx;
	}

	/* 筛选条件 */
	.mask-view {
		position: fixed;
		bottom: 0;
		left: 0;
		right: 0;
		top: 100rpx;
		background-color: rgba(0, 0, 0, 0.5);
	}

	.con-view {
		background-color: #ffffff;
		padding: 0 50rpx;
		position: fixed;
		top: 100rpx;
		left: 0;
		right: 0;
	}

	.con-view text {
		display: block;
		padding: 20rpx 0;
	}

	/* 体检套餐 */
	.phy-exam-back {
		background-color: #ffffff;
		padding: 20rpx;
		margin: 20rpx;
		border-radius: 10rpx;
	}

	.phy-exam-type {
		font-size: 35rpx;
		font-weight: bold;
	}

	.phy-exam-flex image {
		width: 200rpx;
		height: 200rpx;
		display: block;
	}

	.phy-exam-flex {
		display: flex;
		justify-content: center;
		padding: 20rpx 0;
		border-bottom: 1rpx solid #f6f6f6;
		/* font-family: 宋体; */

	}

	.phy-exam-flex view {
		flex: 1;
		padding-left: 20rpx;
	}

	.phy-exam-flex text {
		display: block;
	}

	.phy-exam-title {
		font-weight: bold;
		padding-bottom: 20rpx;
	}

	.phy-exam-label {
		color: #5555;
	}

	.phy-exam-price {
		display: flex;
		justify-content: space-between;
		padding-top: 20rpx;
		font-weight: bold;
		color: #ff5f2c;
	}
</style>