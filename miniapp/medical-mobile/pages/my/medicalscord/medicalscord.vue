<template>
	<view class="">
		<div class="consult-item" v-for="(item,index) in scordList">
			<div class="head van-hairline--bottom">
				<img class="img" src="/static/mine/record/medicalrecord.svg.png" />
				<p>极速问诊</p>
			</div>
			<div class="divider"></div>
			<div class="body">
				<div class="body-row">
					<div class="body-label">看诊时间</div>
					<div class="body-value">{{item.oconsultationDate}}</div>
				</div>
				<div class="body-row">
					<div class="body-label">病情描述</div>
					<div class="body-value">{{item.result}}</div>
				</div>
				<div class="body-row">
					<div class="body-label">处方信息</div>
					<div class="body-value">{{item.oprescription}}</div>
				</div>
				<div class="body-row">
					<div class="body-label">创建时间</div>
					<div class="body-value">{{item.createTime}}</div>
				</div>

			</div>
			<div class="divider"></div>
			<div class="foot" style="text-align: right;">
				<u-button type="error" size="mini" @click="deleteData(item.id)"
					style="margin-right: 10px;">删除记录</u-button>
				<u-button type="success" size="mini">查看</u-button>
			</div>
		</div>
	</view>
</template>

<script>
	export default {
		data() {
			return {
				scordList: []
			}
		},
		methods: {
			async deleteData(id) {
				let res = await this.$u.api.removeMedicalRecord({
					id: id
				});
				if (res.code === 200) {
					uni.showToast({
						title: '删除成功'
					});
				}
				this.fleshData();
			},

			async fleshData() {
				let res = await this.$u.api.getmedicalRecord();
				this.scordList = res.data;
			}
		},
		mounted() {
			this.fleshData()
		}
	}
</script>

<style scoped>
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

	/* .body-row {
		display: flex;
		margin-bottom: 8px;
	}

	.body-label {
		font-weight: bold;
		width: 100px;
	} */

	.body {
		border: 1px solid #ccc;
		border-radius: 5px;
		padding: 10px;
		margin: 10px;
		background-color: #f9f9f9;
	}

	.body-row {
		display: flex;
		justify-content: space-between;
		margin-bottom: 5px;
	}

	.body-label {
		font-weight: bold;
	}

	.body-value {
		flex: 1;
		padding-left: 10px;
	}








	.foot {
		margin-top: 10px;
		/* 	  display: flex; */
		justify-content: space-between;
	}
</style>
