<template>
	<div>
		<view v-if="loading">正在加载住院信息…</view>
		<view v-if="loadError">{{loadError}}</view>
		<div>
			<li class="patient-infor no-bullets" v-for="(item, index) in hospitalizations" :key="index"
				@longpress="showCode(item.opatientId)">
				<div class="patient-flex">
					<p class="patient-name">{{item.patientError ? '姓名加载失败' : item.name || '姓名未提供'}}</p>
					<!-- 			<p class="patient-div">{{item.relation}}</p> -->
				</div>
				<div class="patient-flex patient-sex">
					<p>性别：{{item.ogender === 0 ? '女' : item.ogender === 1 ? '男' : '未提供'}}</p>
					<!-- <p>住院号：{{item.bedNumber}}</p><br>
					<p>住院科室：{{item.department}}</p> -->
				</div>
				<div class="patient-flex patient-sex">
					<p>床位号：{{item.obedNumber}}</p><br>
				</div>
				<div class="patient-flex patient-sex">
					<p>住院科室：{{item.departmentName}}</p>
				</div>
			</li>
		</div>

		<!-- <div class="submit">
			<button @click="canCel">返回</button>
			<button @click="addTo">添加就诊人</button>
		</div> -->

		<view>
			<u-popup v-model="show" mode="center">
				<image :src="imgUrl"></image>
			</u-popup>
		</view>
	</div>
</template>

<script>
	export default {
		data() {
			return {
				show: false,
				title: '你还没有住院信息',
				hospitalizations: [],
				loading: false,
				loadError: '',
				pages: '',
				beforePage: '',
				checkdata: [],
				show: false,
				imgUrl: ''

			}
		},
		methods: {
			canCel() {
				uni.navigateBack({
					delta: 1
				})
			},
			addTo() {
				uni.navigateTo({
					url: '/pages/my/my-patient/add-patient'
				})
			},
			checkedData(name, _id) {
				// this.checkdata.name = name
				// this.checkdata.id = _id
				// this.pages = getCurrentPages()
				// this.beforePage = this.pages[this.pages.length-2];
				// this.beforePage.idd = this.checkdata;

				// uni.navigateBack({
				// 	delta: 1
				// })
			},
			async getData() {
                this.loading = true
                this.loadError = ''
                try {
                    const res = await this.$u.api.gethospitalization()
                    const records = Array.isArray(res.data) ? res.data : []
                    await Promise.all(records.map(async item => {
                        await Promise.all([
                            this.getPatient(item).catch(error => {
                                this.$set(item, 'patientError', true)
                                this.loadError = error.message || '就诊人信息加载失败'
                            }),
                            this.getDeptInfo(item).catch(error => {
                                this.$set(item, 'departmentName', '科室加载失败')
                                this.loadError = error.message || '住院科室加载失败'
                            })
                        ])
                    }))
                    this.hospitalizations = records
                } catch (error) {
                    this.hospitalizations = []
                    this.loadError = error.message || '住院信息加载失败'
                } finally { this.loading = false }
            },
            async getPatient(item) {
                const response = await this.$u.api.getPatientInfoById(item.opatientId)
                const patient = response.data || {}
                this.$set(item, 'name', patient.opatientName || '')
                const gender = patient.ogender
                this.$set(item, 'ogender', gender === 0 || gender === '0' ? 0 : gender === 1 || gender === '1' ? 1 : null)
            },
            async getDeptInfo(item) {
                // 沿用原页面 DeptDetails 关联，缺少历史外键时不推断为根科室。
                const response = await this.$u.api.getDeptInfoById(item.odepartmentId)
                this.$set(item, 'departmentName', response.data && response.data.name || '科室未提供')
            },
			async showCode(id) {
                try {
                    const response = await this.$u.api.showCode({ id })
                    if (response.data && typeof response.data === 'string' && response.data.startsWith('data:image/')) {
                        this.imgUrl = response.data
                        this.show = true
                    } else {
                        uni.showToast({ title: '住院二维码尚未接入', icon: 'none' })
                    }
                } catch (error) { this.show = false }
            }

		},
		onShow() {
			//请求获取数据
			this.getData()
		}
	}
</script>


<style>
	@import url('../../../common-style/form.css');

	page {
		background-color: #f6f6f6;
	}

	.patient-infor {
		background-color: #ffffff;
		margin: 20rpx;
		border-radius: 15rpx;
		font-size: 28rpx;
		
		
	}
	.no-bullets {
	    list-style-type: none;
	}

	.patient-flex {
		display: flex;
		align-items: center;
		padding: 20rpx;
	}

	.patient-name {
		font-size: 35rpx;
		font-weight: bold;
	}

	.patient-flex p {
		margin-right: 15rpx;
	}

	.patient-p {
		background-color: #d6f3ff;
		color: #78beff;
		padding: 2rpx 15rpx;
	}

	.patient-sex {
		color: #7c96af;
	}
</style>
