<template>
	<view>
		<view class="nav">
			<text :class="{active: selectedFilter === 'all'}" @click="filterData('all')">全部</text>
			<text :class="{active: selectedFilter === 'Pending'}" @click="filterData('Pending')">待支付</text>
			<text :class="{active: selectedFilter === 'Paid'}" @click="filterData('Paid')">已支付</text>
		</view>


		<div class="consult-item" v-for="(item,index) in filteredList">
			<div class="head van-hairline--bottom">
				<img class="img" src="/static/mine/expense/medicalexpense.svg.png" />
				<p>看诊费用</p>
			</div>
			<div class="divider"></div>
			<div class="body">
				<div class="body-row">
					<div class="body-label">费用类型</div>
					<div class="body-value">{{item.type}}</div>
				</div>
				<div class="body-row">
					<div class="body-label">价格</div>
					<div class="body-value">{{item.amount}}</div>
				</div>
				<div class="body-row">
					<div class="body-label">创建时间</div>
					<div class="body-value tip">{{item.createTime}}</div>
				</div>
			</div>
			<div class="divider"></div>
			<div class="foot" style="text-align: right;">
				<u-button type="error" size="mini" @click="deleteData(item.id)"
					style="margin-right: 10px;">删除记录</u-button>
				<u-button type="success" size="mini" @click="handlePay(item)"
					v-if="item.paymentStatus === 'Pending'">立即支付</u-button>
				<u-button type="success" size="mini" v-else-if="item.paymentStatus === 'Paid'">已支付</u-button>
				<u-button type="info" size="mini" v-else :disabled="true">支付状态待确认</u-button>
			</div>
		</div>
	</view>
</template>

<script>
	// import SnowflakeId from 'snowflake-id';
	// const snowflake = new SnowflakeId({
	// 	mid: 42,
	// 	offset: (2019 - 1970) * 31536000 * 1000 + (31536000 * 400)
	// });

	export default {
		data() {
			return {
				// traceNo: snowflake.generate(),
				currentFilter: 'all',
				selectedFilter: 'all',
				expenseList:[]

			}
		},
		methods: {
			async deleteData(id) {
                const confirmed = await new Promise(resolve => uni.showModal({
                    content: '删除费用记录不会发起退款，是否继续？',
                    success: result => resolve(result.confirm),
                    fail: () => resolve(false)
                }))
                if (!confirmed) return
                try {
                    await this.$u.api.removeMedicalExpense({ id })
                    uni.showToast({ title: '删除成功', icon: 'success' })
                    await this.fleshData()
                } catch (error) { /* 请求边界已显示业务错误。 */ }
            },

			handlePay(item) {

				uni.navigateTo({
					url: `/pages/my/medicalexpense/pay/pay?subject=${item.type}&traceNo=${item.id}&totalAmount=${item.amount}`,
				})
			},

			async fleshData() {
				let res = await this.$u.api.getMedicalExpense()

				if (res.code === 200) {
					this.expenseList = res.data
				} else {
					uni.showToast({
						title: '失败',
						content: res.message
					})
				}

			},
			filterData(filter) {
				this.currentFilter = filter;
				this.selectedFilter = filter;
			}



		},
		mounted() {
			this.fleshData()
		},
		computed: {
			filteredList() {
				if (this.currentFilter === 'all') {
					return this.expenseList;
				} else {
					return this.expenseList.filter(item => item.paymentStatus === this.currentFilter);
				}
			}
		}


	}
</script>

<style scoped>
	.nav {
		display: flex;
		justify-content: space-around;
		background-color: #f9f9f9;
		padding: 10px;
		border-bottom: 1px solid #ccc;
	}

	.nav text {
		/* font-size: 18px; */
		font-weight: bold;
		color: #333;
		cursor: pointer;
		transition: color 0.3s;
	}



	.nav text:hover {
		color: #ff4500;
		/* 橙色 */
	}

	.consult-item {
		border: 1px solid #e0e0e0;
		border-radius: 8px;
		margin: 10px;
		padding: 15px;
		background-color: #f9f9f9;
	}

	.head {
		display: flex;
		align-items: center;
		margin-bottom: 10px;
	}

	.img {
		width: 20px;
		height: 20px;
		margin-right: 10px;
	}

	.divider {
		border-bottom: 1px solid #e0e0e0;
		margin: 10px 0;
	}

	.body-row {
		display: flex;
		margin-bottom: 8px;
	}

	.body-label {
		font-weight: bold;
		width: 100px;
	}

	.foot {
		margin-top: 10px;
		/* 	  display: flex; */
		justify-content: space-between;
	}
</style>
