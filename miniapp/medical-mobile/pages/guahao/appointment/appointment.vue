<template>

	<view>
		<!-- <u-navbar :is-back="true" title="医生预约" title-color="white" height=42 :background="background"></u-navbar> -->
		<!-- 预约时间选择 -->
		<view class="calendar-content" v-if="showCalendar">
			<uni-section class="hideOnPc" title="选择预约时间" type="line"></uni-section>
			<u-button :ripple="true" ripple-bg-color="#909399" @click="open">点击打开日历</u-button>
			<!-- 日历 -->
			<uni-calendar ref="calendar" class="uni-calendar--hook" :clear-date="true" :date="info.date"
				:insert="info.insert" :lunar="info.lunar" :startDate="info.startDate" :endDate="info.endDate"
				:range="info.range" @confirm="confirm" @close="close" />
		</view>
		<!-- 医生选择 -->
		<uni-section title="请选择医生" type="line">
			<scroll-view scroll-y class="scroll-Y">
				<uni-card v-for="item in list" :title="item.name" sub-title="医生" :extra="item.deptName"
					:thumbnail="item.image" @click="onClick(item.name,item.id)">
					<text class="uni-body">{{item.introduction}}</text>
				</uni-card>
			</scroll-view>
			<view class="center-container" style="margin-top: 10px;">
				您已选择：
				时间：<u-tag :text="selectTime" type="success" style="margin-right: 50rpx;" />
				医生：<u-tag :text="docname" type="warning" />
			</view>
			<view class="center-container">
				<button plain="true" type="primary" size="mini" style="width: 80%; margin-top: 10px;"
					@click="openModel">提交预约信息</button>
			</view>
			
			<view>
				<u-popup v-model="show" mode="bottom" height="450px" style="font-size: 28rpx;" closeable>
					<view style="margin: 30px;">

						<!-- 选择就诊人 -->
						<view class="graphics-back">
							<text class="graphics-Title">选择就诊人</text>
							<view class="patient-view">
								<image src="/static/other/touxiang.svg.png" mode="widthFix"></image>
								<text>{{name}}</text>
								<text @click="choosePatient">{{name == '' ? '选择就诊人' : '重新选择'}}</text>
							</view>
						</view>

						<u-form :model="form" ref="uForm" label-width=150>


							<u-form-item label="几人预约:">
								<u-radio-group v-model="form.radiovalue" @change="radioGroupChange">
									<u-radio v-for="(item, index) in radiolist" :key="index" :name="item.name"
										:disabled="item.disabled">
										{{item.name}}
									</u-radio>
								</u-radio-group>
							</u-form-item>
						</u-form>
						<view style="margin-right: 20rpx;">
							时间：<u-tag :text="selectTime" type="success" /> <br />
						</view>

						<view style="margin-top: 30rpx;">
							医生：<u-tag :text="docname" type="warning" />
						</view>
						<view style="margin-top: 15px;">
							<u-button @click="submit">提交预约信息</u-button>

						</view>

					</view>

				</u-popup>
			</view>

		</uni-section>
	</view>

</template>

<script>
	export default {
		components: {},
		data() {
			return {
				// 日历
				showCalendar: false,
				info: {
					lunar: true,
					range: true,
					insert: false,
				},


				avatar: 'https://qiniu-web-assets.dcloud.net.cn/unidoc/zh/unicloudlogo.png',

				// 
				text: "雪月夜",
				selectTime: "",
				docname: "",
				// 医生数据
				doctor_ids: [],
				list: [],

				// 导航栏背景
				background: {
					backgroundImage: 'linear-gradient(45deg, rgb(28, 187, 180), rgb(141, 198, 63))'
				},
				// 模态框表单
				show: false,
				form: {
					name: '',
					sex: 1,
					// u-radio-group的v-model绑定的值如果设置为某个radio的name，就会被默认选中
					radiovalue: '',
				},
				radiolist: [{
						name: '1人',
						disabled: false
					},
					{
						name: '2人',
						disabled: false
					},
					{
						name: '3人',
						disabled: false
					},
					{
						name: '4人',
						disabled: false
					}
				],

				// 就诊人信息
				pid: '',
				did: '',
				name: '',
				deptId: '',



			}
		},
		onReady() {
			this.$nextTick(() => {
				this.showCalendar = true
			})
		},
		onLoad(e) {
			// 直接在onLoad（e）接收参数

			this.deptId = e.deptId;

		},
		onShow() {
			this.allpages = getCurrentPages();
		
			this.li = this.allpages[this.allpages.length - 1]
			if ("idd" in this.li) {
				this.name = this.li.idd.name
		
				this.pid = this.li.idd.id


			}
		},
		methods: {

			choosePatient() {
				uni.navigateTo({
					url: "/pages/my/my-patient/my-patient"
				})
			},
			open() {
				this.$refs.calendar.open()
			},
			// 打开
			openModel() {
				this.show = true
			},
			close() {

			},

			async confirm(e) {
				// console.log('confirm 返回:', e)
				// console.log(e.fulldate)
				this.list = [],

					this.selectTime = e.fulldate;
				let res = await this.$u.api.getDoctorSchedule({
					time: this.selectTime,
					deptId: this.deptId
				})
				if (res.code === 200) {
					this.list = res.data
				} else {
					uni.showToast({
						title: '医生休息中！！！',
						// content: res.message
					});
				}


				// let res = await this.$u.api.getDoctorIds({
				// 	time: this.selectTime
				// })
				// console.log(res)
				// if (res.code === 200) {
				// 	this.doctor_ids = res.data.map(item => item.doctorId);
				// 	console.log(this.doctor_ids)

				// 	let resdoc = await this.$u.api.getDoctor({
				// 		ids: this.doctor_ids
				// 	})
				// 	console.log(resdoc)
				// 	if (resdoc.code === 200) {
				// 		this.list = resdoc.data
				// 	} else {
				// 		uni.showToast({
				// 			title: '医生休息中！！！',
				// 			// content: res.message
				// 		});
				// 	}
				// }
			},
			//医生列表 
			onClick(e, id) {
				// console.log(e)
				this.docname = e
				this.did = id
			},
			// 选中任一radio时，由radio-group触发
			radioGroupChange(e) {
				// console.log(e);
				this.number = e;
			},
			async submit() {
				if (!this.selectTime) {
					uni.showToast({
						icon: "error",
						title: "请输入预约时间"
					})
					return
				}
				if (!this.did) {
					uni.showToast({
						icon: "error",
						title: "请选择医生"
					})
					return
				}
				if (!this.pid) {
					uni.showToast({
						icon: "error",
						title: "请选择就诊人"
					})
					return
				}
				let res = await this.$u.api.addGuaHaoAppointment({
					name: this.name,
					patientId: this.pid,
					app_date: this.selectTime,
					docname: this.docname,
					did: this.did,
					number: this.number
				})

				uni.showToast({
					icon: "success",
					title: '预约成功'
				});
				uni.navigateTo({
					url: '/pages/my/my-registration/my-registration'
				});




			}
		}
	}
</script>
<style lang="scss">
	/* 选择就诊人 */
	.graphics-back {
		background-color: #ebebeb;
		padding: 20rpx;
		border-radius: 10rpx;
	}

	.graphics-Title {
		font-size: 35rpx;
		font-weight: bold;
		display: block;
		padding-bottom: 20rpx;
	}

	.patient-view {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.patient-view image {
		width: 120rpx;
		height: 120rpx;
	}

	.patient-view text:nth-child(2) {
		flex: 1;
		padding: 0 50rpx;
		font-weight: bold;
	}

	.patient-view text:nth-child(3) {
		color: #2c76ef;
	}

	// .example-body {
	// 	/* #ifndef APP-NVUE */
	// 	display: flex;
	// 	/* #endif */
	// 	flex-direction: row;
	// }

	.calendar-button {
		flex: 1;
		font-weight: bold;
		font-size: 24rpx;
	}

	.scroll-Y {
		height: 415px;
	}

	.center-container {
		// display: flex;
		// justify-content: center; /* 水平居中 */
		text-align: center;
	}
</style>