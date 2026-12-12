<template>
	<view class="">
		<view v-if="loadError">{{loadError}}</view>
		<div class="consult-item" v-for="(item,index) in scordList">
			<div class="head van-hairline--bottom">
				<img class="img" src="/static/mine/record/medicalrecord.svg.png" />
				<p>体检预约</p>
			</div>
			<div class="divider"></div>

			<div class="body">
				<div class="body-row">
					<div class="body-label">姓名</div>
					<!-- <div class="body-value" v-show="false">{{ names }}----{{ names[index] }}</div> -->
					<div class="body-value">{{ item.patientName || (item.patientError ? '姓名加载失败' : '姓名未提供') }}</div>
				</div>
				<div class="body-row">
					<div class="body-label">预约时间</div>
					<div class="body-value">{{item.time.substring(0,10)}}</div>
				</div>
				<div class="body-row">
					<div class="body-label">体检套餐</div>
					<!-- <div class="body-value" v-show="false">{{ healthCheckups }}----{{ healthCheckups[index] }}</div> -->
					<div class="body-value">{{item.packageTitle || (item.packageError ? '套餐加载失败' : '套餐未提供')}}</div>


				</div>
				<div class="body-row">
					<div class="body-label">体检图片</div>
					<div class="body-value">

						<view class="image-content">
							<image style="width: 100px; height: 100px; background-color: #eeeeee;" mode="aspectFit"
								:src="item.imageUrl" @error="imageError"></image>
						</view>
					</div>



				</div>
				<div class="body-row">
					<div class="body-label">体检类型</div>
					<div class="body-value">{{item.applicablePeople}}</div>
				</div>

				<div class="body-row">
					<div class="body-label">价格</div>
					<div class="body-value">{{item.price}}</div>
				</div>
				<div class="body-row">
					<div class="body-label">支付状态</div>
					<div class="body-value">{{item.paymentStatus}}</div>
				</div>

			</div>

			<view style="margin-top: 10px;">
				<u-line color="blue" />
			</view>

			<view style="display: flex;margin-top: 20px;">
				<view v-if="item.status">
					<button class="mini-btn" type="primary" size="mini" @click="Cancel(item.id,0)">取消预约</button>
				</view>
				<view v-else>
					<button class="mini-btn" type="default" size="mini" @click="Cancel(item.id,1)">再次预约</button>
				</view>
				<button class="mini-btn" type="warn" size="mini" @click="DeleteById(item.id)">删除</button>
			</view>


		</div>
	</view>
</template>

<script>
	export default {
		data() {
			return {
				scordList: [],
				loadError: '',
				healthCheckup: [],
				name: []
			}
		},
		methods: {
			// 取消预约
			async Cancel(id, status) {
				const res = await this.$u.api.CancelAppointment({
					id: id,
					status: status
				});
				if (res.code == 200) {
					this.scordList.status = status;
					this.fetchAppointmentData();
				}
			},
			DeleteById(id) {

				uni.showModal({
					content: '确认删除体检预约记录？删除记录不会发起退款。',
					success: (op) => {
						if (op.confirm) {
							(async () => {
								const res = await this.$u.api.DeleteByIdAppointment({
									id: id,
								});
								if (res.code == 200) {
									uni.showToast({
										icon: 'success',
										title: '删除成功'
									})
									this.fetchAppointmentData();
								}
							})();
						}
					}
				});

			},
			async deleteData(id) {
                try {
                    await this.$u.api.removeMedicalRecord({ id })
                    await this.fetchAppointmentData()
                } catch (error) { /* 请求边界已显示业务错误。 */ }
            },

			async fetchAppointmentData() {
				this.loadError = ''
				let res = await this.$u.api.getAppointment()

				if (res.code === 200) {
					// 请求只在本次列表加载内复用，返页/换账号后的下一次加载仍重新查询归属。
					const patientRequests = new Map()
					const packageRequests = new Map()
					this.scordList = await Promise.all((Array.isArray(res.data) ? res.data : []).map(async item => {
						const record = { ...item }
						const patientKey = String(item.pid)
						const packageKey = String(item.examinationId)
						if (!patientRequests.has(patientKey)) patientRequests.set(patientKey, this.fetchNameById(item.pid))
						if (!packageRequests.has(packageKey)) packageRequests.set(packageKey, this.fetchhealthCheckupsById(item.examinationId))
						await Promise.all([
							patientRequests.get(patientKey).then(name => { record.patientName = name }).catch(error => {
								record.patientError = true
								this.loadError = error.message || '就诊人姓名加载失败'
							}),
							packageRequests.get(packageKey).then(title => { record.packageTitle = title }).catch(error => {
								record.packageError = true
								this.loadError = error.message || '体检套餐加载失败'
							})
						])
						return record
					}))
				} else {
					uni.showToast({
						title: '失败',
						content: res.message
					})
				}
			},

			async fetchNameById(id) {
                const response = await this.$u.api.getPatientInfoById(id)
                const name = response.data ? response.data.opatientName : ''
                return name
            },
			async fetchhealthCheckupsById(id) {
                const response = await this.$u.api.getPhysicalExaminationById({ id })
                const title = response.data ? response.data.title : ''
                return title
            }


		},
		mounted() {
			this.fetchAppointmentData()
		},
		computed: {
			async names() {
				const namePromises = this.scordList.map(item => this.fetchNameById(item.pid));
				const names = await Promise.all(namePromises);
				return names;
			},
			async healthCheckups() {
				const healthCheckupPromises = this.scordList.map(item => this.fetchhealthCheckupsById(item
					.examinationId));
				const healthCheckups = await Promise.all(healthCheckupPromises);
				return healthCheckups;
			}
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
