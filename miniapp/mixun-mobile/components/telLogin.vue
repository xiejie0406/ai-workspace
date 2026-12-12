<template>
	<view class="pt48 pb40 pl40 pr40">
		<view class="rowjcic mt36 pb52">
			<!-- <u-image src="@/static/image/index/login_icon.jpg" :lazy-load="true" width="128" height="128" border-radius="24" shape="square">
				<u-loading slot="loading"></u-loading>
			</u-image> -->
			<image src="../static/image/index/login_icon.jpg" 
				style="width: 128rpx;height: 128rpx;border-radius: 24rpx;"
				mode='aspectFit'
			></image>
		</view>
		<view class="mt36 mb32">
			<input class="w610 pr30 pl30 fs28 h100 br100" style="background-color:#F2F7F8 ; " maxlength="11"
				:disabled="!suppliers.sms" type="number" v-model="phone" value="" placeholder="请输入手机号" placeholder-style="color:#B7B7B7" />
						
			<view class=" h100 rowjbic w610 br100 h100 mt40" style="background-color:#F2F7F8 ; ">
				<input :disabled="!suppliers.sms" v-model="code" class=" pr30 pl30  fs28   " maxlength="6" type="number" value=""
					placeholder="请输入验证码" placeholder-style="color:#B7B7B7" />
				<view class="pr30 fs30 " style="color: #8f60fc;" @tap="getCode">{{ suppliers.sms ? tips : "暂未启用" }}</view>
				<u-verification-code :seconds="seconds" ref="uCode" @change="codeChange">
				</u-verification-code>
			</view>
			<button class="pt20 pb20 mt50 fs28" style="background: #8f60fc;color: #fff;"
				type="default" :disabled="!suppliers.sms" @click="goLogin"
			>手机验证登录{{ suppliers.sms ? "" : "（暂未启用）" }}</button>
		</view>
		<view>
			<radio-group @change="handleAgree">
				<radio color="#8f60fc" name="agree">登录代表您已同意
					<view @click="toUserPrivacy" style="color: #8f60fc;display: inline-block;">密询用户协议</view>、
					<view @click="toPrivacy" style="color: #8f60fc;display: inline-block;">隐私政策</view>
				</radio>
			</radio-group>
		</view>
	</view>
</template>

<script>
import { runtime, supplierEnabled, showSupplierDisabled } from '@/utils/runtime.js'
	import { sendSms,tellogin } from '@/api/login.js'
	export default {
		data() {
			return {
				isAgree: null,
                suppliers: runtime.suppliers,
				code: null,
				loginType: null,
				tips: '获取验证码',
				seconds: 60,
				code: '',
				phone: '', //手机号
			};
		},
		created() {
			
		},
		methods:{
			// 隐私政策用户协议
			toPrivacy(){
				uni.navigateTo({
					url: '/pagesOnw/home/privacy'
				})
			},
			// 用户协议
			toUserPrivacy(){
				uni.navigateTo({
					url: '/pagesOnw/home/home'
				})
			},
			handleAgree(e){
				this.isAgree = !this.isAgree
			},
			codeChange(text) {
				this.tips = text;
			},
			getCode() {
                if (!supplierEnabled('sms')) { showSupplierDisabled(); return }
				if (this.$refs.uCode.canGetCode) {
					if (!this.$tools.isPhone(this.phone)) {
						return false
					}
					this.sendCode();
				} else {
					this.$u.toast('倒计时结束后再发送');
				}
			},
			sendCode(){
                if (!supplierEnabled('sms')) { showSupplierDisabled(); return }
				uni.showLoading({
					title: '正在获取验证码'
				})
				//1登录
				sendSms({ mobile: this.phone, type: 1 }).then((res) => {
					uni.hideLoading();
					this.$u.toast('验证码已发送');
					this.$refs.uCode.start();
				})
			},
			goLogin() {
                if (!supplierEnabled('sms')) { showSupplierDisabled(); return }
				if(!this.isAgree){
					this.$u.toast('请阅读同意用户协议等');
					return false
				}
				if (!this.phone) {
					this.$tools.shwott('请输入手机号')
					return false
				}
				if (!this.code) {
					this.$tools.shwott('请输入验证码')
					return false
				}
				let obj = {
					mobile: this.phone,
					smsCode: this.code
				}
				tellogin(obj).then((res) => {
					this.$tools.showtt(res.msg)
					uni.setStorageSync("token", res.data.token)
					this.$store.dispatch('user/setUserToken',res.data.token).then(() => {
						this.$emit('loginSuccess',res.data.regFlag)
					});
				})
				
			},
		}
	}
</script>

<style>

</style>
