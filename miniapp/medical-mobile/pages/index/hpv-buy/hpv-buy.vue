<template>
	
	<view>
		<view class="hpv-choose">
		  <view>
		    <view class="hpv-type">{{router_value.name}}</view>
		    <view class="hpv-age">
		      <text>{{router_value.description1}}</text>
		      <text>{{router_value.description2}}</text>
		    </view>
		  </view>
		  <view class="hpv-price">¥{{router_value.price}}</view>
		</view>
		<!-- 表单填写 -->
		<view class="xinguan-view">
		  <view class="xinguan-flex">
		    <text>真实姓名</text>
		    <input placeholder="请输入真实姓名" v-model="submitData.name" placeholder-class="input-style" />
		  </view>
		  <view class="xinguan-flex">
		    <text>身份证</text>
		    <input placeholder="请输入身份证" v-model="submitData.idCard" placeholder-class="input-style" />
		  </view>
		  <view class="xinguan-flex">
		    <text>性别</text>
		    <picker mode="selector" :range="['男','女']" class="flex-left" @change="changeSelector">
		      <view>
		        <text>{{gender}}</text>
		        <image src="../../../static/other/gengduo.svg.png"></image>
		      </view>
		    </picker>
		  </view>
		  <view class="xinguan-flex">
		    <text>预约日期</text>
		    <picker mode="date" class="flex-left" @change="changeDate">
		      <view>
		        <text>{{app_date == '' ? '请选择预约日期' : app_date}}</text>
		        <image src="../../../static/other/gengduo.svg.png"></image>
		      </view>
		    </picker>
		  </view>
		  <view class="xinguan-flex">
		    <text>手机号</text>
		    <input placeholder="请输入手机号" v-model="submitData.phone" type="number" placeholder-class="input-style" />
		  </view>
		</view>
		<!-- 提交 -->
		<view style="height:300rpx"></view>
		<view class="Total-view">
		  <text>合计：¥{{router_value.price}}</text>
		  <text @click="subMit">提交</text>
		</view>
	</view>
  
</template>


<script>
	export default {
		data() {
			return {
				gender:'男',
				app_date:'',
				// 接收上个页面的参数
				router_value:{
					id:'',
					name:'',
					price:'',
					description1:'',
					description1:'',
				},
				nextData: {},
				submitData:[],

				
			}
		},
		onLoad(res) {


			this.nextData = JSON.parse(res.value);

			this.router_value.id =this.nextData.id
			this.router_value.name = this.nextData.name
			this.router_value.price = this.nextData.price
			this.router_value.description1 = this.nextData.description1
			this.router_value.description2 = this.nextData.description2
		},
		methods: {
			// 选择性别
			changeSelector(event){

			  this.gender = event.detail.value=== '0' ? '男' : '女'
			},
			// 选择出生日期
			changeDate(event){
			  this.app_date = event.detail.value
			  // console.log(this.app_date)
			},
			// 提交订单
			async subMit(){
			  uni.showLoading({title: '提交中',mask:true})

			  let res1 = await this.$u.api.addHpvApp({
				  name:this.submitData.name,
				  idCard:this.submitData.idCard,
				  price:this.router_value.price,
				  gender:this.gender,
				  app_date:this.app_date,
				  phone:this.submitData.phone,
				  type:this.router_value.name,
				  hpvId: this.router_value.id,
			  })

			  if(res1.code == 200){
			    uni.hideLoading()
			    // 跳转订单页
			    uni.redirectTo({
			      url:'/pages/my/hpv-view/hpv-view'
			    })
			  }
			}
			
		},
		
		
	}
</script>


<style>
  /* 表单提交 */
  @import url('../../../common-style/form.css');
  page{
    background-color: #fafafa;
  }
  .hpv-choose{
    display: flex;
    justify-content: space-between;
    background-color: #ffffff;
    padding: 20rpx;
    margin-bottom: 40rpx;
  }
  .hpv-type{
    font-size: 35rpx;
  }
  .hpv-age{
    display: flex;
    align-items: center;
  }
  .hpv-age text{
    background-color: #f4f6fa;
    padding: 7rpx;
    font-size: 25rpx;
    margin: 10rpx 10rpx 10rpx 0;
  }
  .hpv-price{
    font-weight: bold;
    color: #ff5f2c;
  }
  /* 套餐 */
  .combo-view{
    background-color: #ffffff;
    padding: 20rpx;
    margin: 20rpx 0;
  }
  .combo-title{
    font-weight: bold;
    margin-bottom: 20rpx;
    display: block;
  }
  .combo-list{
    display: flex;
    align-items: center;
    flex-wrap: wrap;
  }
  .combo-list text{
    padding: 20rpx 40rpx;
    background-color: #f5f5f5;
    margin: 0 20rpx 20rpx 0;
    border-radius: 10rpx;
    display: block;
  }
  /* 选中加上样式 */
  .checkstyle{
    background-color: #2c76ef !important;
    color: #ffffff !important;
  }
  
  </style>