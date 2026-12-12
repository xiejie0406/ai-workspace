<template>
	<view>
		<view style="height: 300px;">
			<!-- 病人列表 -->
			<li class="patient-infor no-bullets" v-for="(item, index) in patient" :key="index"
				@click="checkedData(item.opatientName, item.opatientId)">
				<div class="patient-flex">
					<p class="patient-name">{{item.opatientName}}</p>
					<!-- <p class="patient-div">{{item.relation}}</p> -->
					<!-- 删除 -->
					<u-button size='medium' type='error' @click="deleteInfo(item.opatientId)" v-show="isUse" class="patient-button">删除</u-button>
				</div>
				<div class="patient-flex patient-sex">
					<p>{{item.ogender===0 ? '女':'男'}}</p>
					<p>出生日期：{{item.odateOfBirth}}</p>
					<p>电话：{{item.ocontactNumber}}</p>
				</div>
			</li>
		</view>
		
		<div class="submit">
			<button @click="changeUse">编辑</button>
			<!-- <button @click="canCel">取消</button> -->
			<button @click="addTo">添加</button>
		</div>
		
	</view>
</template>

<script>
	export default {
		data() {
			return {
				show: false,
				title: '你还没有就诊人',
				patient: [],
				pages: '',
				beforePage: '',
				checkdata: [],
				mark:false,
				isUse:false,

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
			changeUse(){
				this.isUse = !this.isUse
			},
			async deleteInfo(id){
				let res = await this.$u.api.deletePatientById(id)
				
				if (res.code === 200) {
					uni.showToast({
						title: '删除成功',
						content: res.message
					})
				} else {
					uni.showToast({
						title: '删除失败',
						content: res.message
					})
				}
				
				this.getInfo()
			},
			
			checkedData(name, _id) {
				
				if(this.mark) return
				
				this.checkdata.name = name
				this.checkdata.id = _id
				this.pages = getCurrentPages()
				this.beforePage = this.pages[this.pages.length - 2];
				this.beforePage.idd = this.checkdata;

				uni.navigateBack({
					delta: 1
				})
			},

			async getInfo() {
				let res = await this.$u.api.getPatientInfo()

				if (res.code === 200) {
					this.patient = res.data
					
					const patientIds = []
					
					this.patient.forEach(item=>{
						patientIds.push(item.opatientId)
					})

					uni.setStorageSync("patientIds",patientIds)
					
				} else {
					uni.showToast({
						title: '获取信息失败',
						content: res.message
					})
				}
			}

		},
		onShow() {
			
			
			//请求获取数据
			this.getInfo();
			
			
			
			let page = getCurrentPages();
			if (page.length >= 2) {
			  let prevPage = page[page.length - 2];
			  let prevPageRoute = prevPage.route; // 上一个页面的路由
			  
			  if(prevPageRoute == 'pages/my/my'){
				  this.mark=true;
			  }
			}
		},
	}
</script>


<style>
	@import url('../../../common-style/form.css');

	page {
		background-color: #f6f6f6;
	}
	
	.no-bullets {
	    list-style-type: none;
	}


	.patient-infor {
		background-color: #ffffff;
		margin: 20rpx;
		border-radius: 15rpx;
		font-size: 28rpx;
	}

	.patient-flex {
		display: flex;
		align-items: center;
		padding: 15rpx;
	}

	.patient-name {
		font-size: 35rpx;
		font-weight: bold;
	}
	.patient-button{
		display: flex;
		align-items: center;
		margin-left: auto;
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
