<template>
	<view>
		<!-- 表单填写 -->
		<view class="xinguan-view">
			<view class="xinguan-flex">
				<text>姓名</text>
				<input placeholder="请输入姓名" v-model="vaccine.name" placeholder-class="input-style" />
			</view>
			<view class="xinguan-flex">
				<text>身份证</text>
				<input placeholder="请输入身份证" v-model="vaccine.id_card" placeholder-class="input-style" />
			</view>
			<view class="xinguan-flex">
				<text>手机号</text>
				<input placeholder="请输入手机号" v-model="vaccine.phone" type="number" placeholder-class="input-style" />
			</view>
			<view class="xinguan-flex">
				<text>现居地址</text>
				<!-- 小程序才支持 -->
<!-- 				<picker mode="region" class="flex-left" @change="changeRegion">
					<view>
						<text>{{vaccine.address == "" ? "请选择现居地址" : vaccine.address}}</text>
						<image src="/static/other/gengduo.svg.png"></image>
					</view>
				</picker> -->
				<view class="flex-left">
					<view>
					  <input
					    type="text"
					    placeholder="请输入现居地址"
					    v-model="vaccine.address"
					    @input="handleInput"/>
					  <image src="/static/other/gengduo.svg.png"></image>
					</view>
				</view>
			</view>
			<view class="xinguan-flex">
				<text>现居详细地址</text>
				<input placeholder="请输入现居详细地址" v-model="vaccine.de_address" placeholder-class="input-style" />
			</view>
			<view class="xinguan-flex">
				<text>疫苗人群分类</text>
				<picker mode="selector" class="flex-left" :range="selector_data" @change="changeSelector">
					<view>
						<text>{{vaccine.crowd_sort == "" ? "请选择疫苗人群分类" : vaccine.crowd_sort}}</text>
						<image src="/static/other/gengduo.svg.png"></image>
					</view>
				</picker>
			</view>
		</view>
		<!-- 预约时间 -->
		<view>
			<!-- 医院地址 -->
			<view class="reserve-address">
				<text class="reserve-name">{{Hospital.Hospital}}</text>
				<text class="reserve-road">{{Hospital.address}}</text>
				<view class="reserve-title">
					<text v-for="(item,index) in Hospital.company" :key="index">{{item}}</text>
				</view>
			</view>

			<view class="nucleic-time">
				<text class="nucleic-Title">请选择预约时间</text>
				<scroll-view scroll-x="true" class="scroll-view_H">
					<view class="nucleic-time-flex">
						<view v-for="(item,index) in week" :key="index"
							:class="index == weekIndex ? 'checkstyle' : ''"
							@click="chooseDate(index)">
							<text>{{item.date}}</text>
							<text>{{item.week}}</text>
						</view>
					</view>
				</scroll-view>
			</view>
			<!-- 时段 -->
			<view class="demo-capacity-note">以下时段余量沿用原项目演示数据，未连接医院实时号源。</view>
			<view class="period-view" v-for="(item,index) in lasting" :key="index">
				<text class="period-title">{{item.period}}</text>
				<view class="Week-flex">
					<block v-for="(item_a,index_a) in item.time" :key="index_a">
						<view class="Week-style Week-Down"
							:class="index + '-' + index_a == timeIndex ? 'checkstyle' : ''"
							@click="ChooseTime(index + '-' + index_a, item.period, item_a.start_time, item_a.end_time, item_a.when)">
							<text>{{item_a.start_time}}-{{item_a.end_time}}</text>
							<text>剩余{{item_a.over}}</text>
						</view>
					</block>
				</view>
			</view>
		</view>
		<!-- 底部按钮 -->
		<view style="height:300rpx"></view>
		<view class="submit">
			<text @click="Cancel">取消</text>
			<text @click="Submit">提交预约</text>
		</view>
	</view>

</template>


<script>
	import common from '@/common/common.js'
	export default {
		data() {
			return {
				vaccine: {
					name: '',
					id_card:'',
					phone: '',
					address: '',
					de_address: '',
					crowd_sort: '',
					time:'',
					week:'',
					reserve_time:'',
					when:'',
				},
				Hospital: {
					"Hospital": "南方医科大学第五附属医院",
					"address": "广东省广州市从化区从城大道566号",
					"company": [
						"北京科兴中维",
						"北京生物"
					],
				},
				"lasting": [{
						"period": "上午时段",
						"time": [{
							"end_time": "12:00",
							"over": 190,
							"start_time": "08:00",
							"when": 0
						}]
					},
					{
						"period": "下午时段",
						"time": [{
								"end_time": "14:00",
								"over": 2230,
								"start_time": "12:15",
								"when": 0
							},
							{
								"end_time": "16:00",
								"over": 3926,
								"start_time": "14:15",
								"when": 1
							},
						],
					}
				],

				//选择疫苗人群分类
				selector_data: ['医疗卫生人员', '卫生系统内工作的其他人员', '因公出国人员',
					'对外劳务派遣人员', '留学生', '因私出国人员', '海关边检人员', '公安系统,消防人员',
					'党政机关,事业单位人员', '社区工作者', '教育工作者', '小学和中学学生', '其他人员'
				],
				timeIndex: '',
				weekIndex: 0,
				// 地址选择
				address: '',
				// 星期
				week: [],

			}
		},
        onLoad() {
            this.week = common.weekDate().dayList.slice(0, 7).map(item => ({
                date: common.GetNowTime(new Date(item.year, item.month - 1, item.day)),
                week: '星期' + item.week
            }))
            this.chooseDate(0)
        },
		async mounted() {
			// const res = await RequestApi.NewappTime()
			// console.log(res)
			// timeData.data = res.data.data[0]
		},
		methods: {
            chooseDate(index) {
                const day = this.week[index]
                if (!day) return
                this.weekIndex = index
                this.vaccine.time = day.date
                this.vaccine.week = day.week
            },
			handleInput(event) {
			      this.vaccine.address = event.target.value;
			},
			// 选择省市区
			changeRegion(event) {

				event.detail.value.forEach((item) => this.address += item + ' ')
				this.vaccine.address = this.address
			},
			changeSelector(event) {
				this.vaccine.crowd_sort = this.selector_data[event.detail.value]

			},
			// 选择时段
			ChooseTime(index, period, start_time, end_time, when) {

				// 记录索引
				this.timeIndex = index
				// 时段
				this.vaccine.period = period
				this.vaccine.reserve_time = start_time + '-' + end_time
				// 具体时段标号
				this.vaccine.when = when

				
			},

			// 取消
			Cancel() {
				uni.navigateBack({
					delta: 1
				})
			},

			// 提交
			async Submit() {
				const res = await this.$u.api.addXinguan({
					name:this.vaccine.name,
					idCard:this.vaccine.id_card,
					phone:this.vaccine.phone,
					address:this.vaccine.address,
					crowdCategory:this.vaccine.crowd_sort,
					idCard:this.vaccine.id_card,
					time: this.vaccine.time,
					timePeriod:this.vaccine.reserve_time,
					deAddress:this.vaccine.de_address,
					hospital:this.Hospital.Hospital,
				})
				// console.log(res)
				if (res.code == 200) {
					uni.navigateTo({
						url: '/pages/my/vaccine/xinguan/xinguan'
					});
				}
			}

		}
	}



	// // 请求本页面的数据
	// let timeData = reactive<{data:Newapptime}>({
	//   data:{
	//     Hospital: "",
	//     address: "",
	//     company:[],
	//     lasting:[],
	//     week:[]
	//   }
	// })


	// // 待提交的数据
	// let SubmitData = reactive({
	//   vaccine:{
	//     name:"",
	//     id_card:"",
	//     phone:"",
	//     address:"",
	//     de_address:"",
	//     crowd_sort:"",
	//     date:"",
	//     period:"",
	//     reserve_time:"",
	//     when:0
	//   }
	// })
	// let {vaccine} = toRefs(SubmitData)
</script>


<style>
	/* 表单提交 */
	@import url('../../../common-style/nucleic-time.css');
	@import url('../../../common-style/form.css');
	.demo-capacity-note { padding: 20rpx 30rpx; color: #909399; font-size: 24rpx; line-height: 1.6; }

	page {
		background-color: #f7f7f7;
	}

	/* 预约地址 */
	.reserve-address {
		background-color: #ffffff;
		padding: 20rpx;
		margin: 20rpx;
		border-radius: 10rpx;
	}

	.reserve-address text {
		display: block;
	}

	.reserve-name {
		font-weight: bold;
	}

	.reserve-road {
		padding: 20rpx 0;
	}

	.reserve-title {
		display: flex;
		align-items: center;
	}

	.reserve-title text {
		background-color: #f7f7f7;
		padding: 5rpx 20rpx;
		font-size: 25rpx;
		margin-right: 10rpx;
	}

	.Week {
		background-color: #ffffff;
		padding: 20rpx;
		border-radius: 10rpx;
		margin: 20rpx;
		display: flex;
		align-items: center;
	}

	.Week-flex {
		display: flex;
	}

	.Week-style {
		display: flex;
		flex-direction: column;
		background: #f7f7f7;
		text-align: center;
		padding: 20rpx 0;
		border-radius: 10rpx;
		margin-right: 20rpx;
	}

	.Week-style text {
		padding: 3rpx;
	}

	.Week-sup {
		width: 150rpx;
	}

	.period-view {
		background-color: #ffffff;
		padding: 20rpx;
		border-radius: 10rpx;
		margin: 20rpx;
	}

	.period-title {
		font-weight: bold;
		margin-bottom: 20rpx;
		display: block;
	}

	.Week-Down {
		width: 200rpx;
	}

	/* 选中加上样式 */
	.checkstyle {
		background-color: #2c76ef !important;
		color: #ffffff !important;
	}
</style>
