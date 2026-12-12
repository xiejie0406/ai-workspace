<template>
	<view class="pt48 pb40 pl40 pr40">
        <account-login :accepted="!!isAgree" @success="$emit('loginSuccess', $event)" />
		<view class="rowjcic mt36 pb52">
			<!-- <u-image src="@/static/image/index/login_icon.jpg" :lazy-load="true" width="128" height="128" border-radius="24" shape="square">
				<u-loading slot="loading"></u-loading>
			</u-image> -->
			<image src="../static/image/index/login_icon.jpg" 
				style="width: 128rpx;height: 128rpx;border-radius: 24rpx;"
				mode='aspectFit'
			></image>
		</view>
		<view class="mt36 mb32" v-if="loginType == 'weixin'">
			<button class="pt20 pb20 br10 fs28" style="background: #8f60fc;color: #fff;"
				type="default" 
				:disabled="!suppliers.wechat"
                :open-type="suppliers.wechat ? 'getPhoneNumber' : ''" 
				@getphonenumber="getPhoneNumber"
			>手机号快捷登录{{ suppliers.wechat ? "" : "（暂未启用）" }}</button>
		</view>
		<view class="mt36 mb32" v-if="loginType == 'toutiao'">
			<!-- <button class="pt20 pb20 br10 fs28" style="background: #8f60fc;color: #fff;"
				type="default" 
				open-type="getPhoneNumber"
				@getphonenumber="tiktokLogin"
			>抖音用户一键登录{{ suppliers.tiktok ? "" : "（暂未启用）" }}</button> -->
			<button class="pt20 pb20 br10 fs28" style="background: #8f60fc;color: #fff;"
				type="default" 
				:disabled="!suppliers.tiktok" @click="tiktokLogin"
			>抖音用户一键登录{{ suppliers.tiktok ? "" : "（暂未启用）" }}</button>
		</view>
		<view class="fs22">供应商登录暂未启用，请使用账号密码登录。</view>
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
import accountLogin from '@/components/account-login.vue'
import { runtime, supplierEnabled, showSupplierDisabled } from '@/utils/runtime.js'
	import { login,initUser,tklogin } from '@/api/login.js'
	export default {
        components: { accountLogin },
		data() {
			return {
				isAgree: null,
                suppliers: runtime.suppliers,
				code: null,
				loginType: null
			};
		},
		created() {
			this.load()
			

		},
		methods:{
			async load() {
                // 不向平台申请临时登录票据；供应商恢复后再执行原分支。
                if (!supplierEnabled('wechat') && !supplierEnabled('tiktok')) return
                // #ifdef H5
                return
                // #endif
				let _this = this
				uni.getProvider({
					service: 'oauth',
					success: function (res) {

						if (~res.provider.indexOf('toutiao')) {
							_this.loginType = 'toutiao'
						}else if(~res.provider.indexOf('weixin')){
							_this.loginType = 'weixin'
						}
					}
				});
				const lores = await uni.login()
				this.code = lores.code || ''
			},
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
			getWxInfo(){
                if (!supplierEnabled('wechat')) { showSupplierDisabled(); return }
				uni.getUserProfile({
					desc: "获取你的昵称、头像、地区及性别",
					success: (res) => {
						let args = {
							encryptedData: res.encryptedData,
							iv: res.iv,
							rawData: res.rawData,
							signature: res.signature
						}
						initUser(args).then((response) => {

						}).catch(()=>{})

					},
					fail(){

					}
				})
			},
			handleAgree(e){
				this.isAgree = !this.isAgree
			},
			tiktokLogin(){
                if (!supplierEnabled('tiktok')) { showSupplierDisabled(); return }
				if(!this.isAgree){
					this.$u.toast('请阅读同意用户协议等');
					return false
				}
				let shareUid = uni.getStorageSync('shareUid')
				// console.log(e)
				tklogin({
					code: this.code,
					shareUid: shareUid ? shareUid : 0//默认0
				}).then((res) => {
					uni.setStorageSync("token", res.data.token)
					this.$emit('loginSuccess',res.data.regFlag)
				})
			},
			getPhoneNumber(e){
                if (!supplierEnabled('wechat')) { showSupplierDisabled(); return }
				if(!this.isAgree){
					this.$u.toast('请阅读同意用户协议等');
					return false
				}
				let shareUid = uni.getStorageSync('shareUid')
				let obj = {
					code: this.code,
					encryptedData: e.detail.encryptedData,
					iv: e.detail.iv,
					shareUid: shareUid ? shareUid : 0//默认0
				}
				login(obj).then((res) => {
					uni.removeStorage({
						key: 'shareUid',
						success: function (res) {

						}
					});
					this.$store.dispatch('user/setUserToken',res.data.token);
					uni.setStorageSync("token", res.data.token)
					// this.isFristLogin = res.data.regFlag
					// this.init()
					this.$emit('loginSuccess',res.data.regFlag)
					
					// 微信接口用不了
					// uni.showModal({
					// 	title:'密训申请',
					// 	content:"获取你的昵称、头像、地区及性别",
					// 	success: () => {
					// 		this.getWxInfo()
					// 	}
					// })
				})
				
			},
		}
	}
</script>

<style>

</style>
