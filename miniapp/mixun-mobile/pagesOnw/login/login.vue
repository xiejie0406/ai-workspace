<template>
	<view class="pt48 pb40 pl40 pr40" style="background: #fff;height: 100vh;">
		<account-login :accepted="!!isAgree" @success="onAccountLogin" />
        <view class="rowjcic mt36 pb52">
			<!-- <u-image src="@/static/image/index/login_icon.jpg" :lazy-load="true" width="128" height="128" border-radius="24" shape="square">
				<u-loading slot="loading"></u-loading>
			</u-image> -->
			<image src="@/static/image/index/login_icon.jpg" 
				style="width: 128rpx;height: 128rpx;border-radius: 24rpx;"
				mode='aspectFit'
			></image>
		</view>
		<!-- 手机一键登录 -->
		<view class="mt36 mb32 tc" v-if="loginType == 2">
			<button class="pt30 pb30 mt200 fs32 br100" style="background: #8f60fc;color: #fff;"
				type="default" :disabled="!suppliers.jiguang" @click="jvLogin"
			>手机号码一键登录{{ suppliers.jiguang ? "" : "（暂未启用）" }}</button>
		</view>
		<!-- 微信直接调起登录 -->
		<!-- 手机验证登录 -->
		<view class="mt36 mb32" v-if="loginType == 1">
			<input class=" pr30 pl30 fs28 h100 br100" style="background-color:#F2F7F8 ; " maxlength="11"
				:disabled="!suppliers.sms" type="number" v-model="phone" value="" placeholder="请输入手机号" placeholder-style="color:#B7B7B7" />
						
			<view class=" h100 rowjbic br100 h100 mt40" style="background-color:#F2F7F8 ; ">
				<input :disabled="!suppliers.sms" v-model="code" class=" pr30 pl30  fs28   " maxlength="4" type="number" value=""
					placeholder="请输入验证码" placeholder-style="color:#B7B7B7" />
				<view class="pr30 fs30 " style="color: #8f60fc;" @tap="getCode">{{ suppliers.sms ? tips : "暂未启用" }}</view>
				<u-verification-code :seconds="seconds" ref="uCode" @change="codeChange">
				</u-verification-code>
			</view>
			<button class="pt20 pb20 mt50 fs28 br100" style="background: #8f60fc;color: #fff;"
				type="default" :disabled="!suppliers.sms" @click="goLogin"
			>登录{{ suppliers.sms ? "" : "（暂未启用）" }}</button>
		</view>
		<view class="otherLogin mt200">
			<u-divider>其他登录</u-divider>
			<view style="display:flex;align-items:center;justify-content: center;">
				<!-- <button class="pt20 pb20 mt40 fs28 br100 w260" style="background: #F2F7F8;color: #8f60fc;"
					type="default" @click="wxLogin"
				>微信授权登录</button> -->
				<button v-if="loginType == 2" class="pt20 pb20 mt40 fs28 br100 w260" style="background: #F2F7F8;color: #8f60fc;"
					type="default" :disabled="!suppliers.sms" @click="loginType = 1"
				>手机验证登录{{ suppliers.sms ? "" : "（暂未启用）" }}</button>
				<button v-if="loginType == 1" class="pt20 pb20 mt40 fs28 br100 w260" style="background: #F2F7F8;color: #8f60fc;"
					type="default" :disabled="!suppliers.jiguang" @click="loginType = 2"
				>手机一键登录{{ suppliers.jiguang ? "" : "（暂未启用）" }}</button>
			</view>
		</view>
		<view class="tc fs22">短信、微信、极光一键及抖音登录暂未启用，请使用账号密码登录。</view>
		<view class="mt200 tc">
			<u-checkbox-group>
				<u-checkbox @change="handleAgree" v-model="isAgree" active-color="#8f60fc" name="agree">登录代表您已同意
					<view @click.stop="toUserPrivacy" style="color: #8f60fc;display: inline-block;">密询用户协议</view>、
					<view @click.stop="toPrivacy" style="color: #8f60fc;display: inline-block;">隐私政策</view>
				</u-checkbox>
			</u-checkbox-group>
		</view>
	</view>
</template>

<script>
import accountLogin from '@/components/account-login.vue'
import { runtime, supplierEnabled, showSupplierDisabled } from '@/utils/runtime.js'
	import { sendSms,tellogin,wxApplogin,jvApplogin } from '@/api/login.js'
	export default {
        components: { accountLogin },
		data() {
			return {
				isAgree: null,
                suppliers: runtime.suppliers,
				code: null,
				loginType: 2,//默认手机一键登录
				tips: '获取验证码',
				seconds: 60,
				code: '',
				phone: '', //手机号
				jv: null,
				jvToken: ''
			};
		},
		onLoad(e) {
			if(e && e.isagree){
				this.isAgree = e.isagree == 1 ? true : false
				this.loginType = 1
			}
		},
		created() {
            if (!supplierEnabled('jiguang')) return
			// #ifdef APP-PLUS
				let _this = this
				// const jv = this.jv = uni.requireNativePlugin('JIGUANG-JVerification');
				const jv = this.jv = uni.requireNativePlugin('JG-JVerification');
				// this.$tools.showtt('极光引用：'+JSON.stringify(jv))
				if(!jv){
					return false
				}
				jv.init({
					timeout:7000,
					isProduction:false,
				},result=>{
					// this.$tools.showtt('极光sdk初始化：'+JSON.stringify(result))
					let code = result.code
					if(code === 8000){
						jv.checkVerifyEnable(result=>{

							// this.$tools.showtt('极光sdk是否支持：'+JSON.stringify(result))
							let isSupport = result.enable;
							if(isSupport){
								_this.loginType = 2
								jv.preLogin(7000,result=>{
									// this.$tools.showtt('极光sdk预登录：'+JSON.stringify(result))
									let code = result.code;
									if(code === 7000 && _this.isAgree){
										// _this.jvLogin()
									}
								});
							}else{
								_this.loginType = 1
							}
						})
					}else{
						_this.loginType = 1
					}
					
				});
				
			// #endif
			
		},
		methods:{
            onAccountLogin() { uni.switchTab({ url: '/pages/tabber/My/My' }) },
			jvLogin(){
                if (!supplierEnabled('jiguang')) { showSupplierDisabled(); return }
                if (!this.jv) { uni.showToast({ title: "原生一键登录插件未装配，请使用账号登录", icon: "none" }); return }
				if(!this.isAgree){
					this.$u.toast('请阅读同意用户协议等');
					return false
				}
				this.setCustomUIWithConfig()
				let _this = this
				this.jv.isInitSuccess(result=>{
					// console.log(result)
					// this.$tools.showtt('极光sdk初始化结果：'+JSON.stringify(result))
					let isSucc = result.enable;
					if(isSucc){
						this.jv.loginAuth({
							autoFinish:true,
							timeout:5000
						},result=>{
							// 结果监听
							let code = result.code;
							let loginToken = result.content;
							if(code === 6000){
								_this.jvToken = loginToken
								_this.getJvLogin()
							}else{
								// this.$tools.showtt(loginToken)
								_this.loginType = 1
							}
						},event=>{
							// 事件监听
							let code = result.code;
							let eventDesc = result.content;
						})
					}else{
						_this.loginType = 1
					}
				})
				
			},
			getJvLogin(){
                if (!supplierEnabled('jiguang')) { showSupplierDisabled(); return }
				let shareUid = uni.getStorageSync('shareUid') || 0
				jvApplogin({ inviterUid: shareUid,loginToken: this.jvToken }).then((res) => {
					if(res.data && res.data.token){
						this.$tools.showtt('登录成功')
						uni.setStorageSync("token", res.data.token)
						this.$store.dispatch('user/setRegFlag',res.data.regFlag)
						this.$store.dispatch('user/setUserToken',res.data.token).then(() => {
							uni.switchTab({
								url: "/pages/tabber/My/My"
							})
						});
					}else{
						let msg = res.data.title || '登录失败'
						this.$tools.showtt(msg)
					}

				}).catch((err) => {

					let msg = err.msg || '登录失败'
					this.$tools.showtt(msg)
				})
			},
			wxLogin(){
                if (!supplierEnabled('wechat')) { showSupplierDisabled(); return }
				let _this = this
				let shareUid = uni.getStorageSync('shareUid') || 0
				uni.login({ 
					"provider": "weixin",
					"onlyAuthorize": true, // 微信登录仅请求授权认证
					success: function(event){
						const {code} = event

						//客户端成功获取授权临时票据（code）,向业务服务器发起登录请求。
						wxApplogin({ inviterUid: shareUid, wxAuthCode: code }).then((res) => {

							_this.$tools.showtt('登录成功')
							uni.setStorageSync("token", res.data.token)
							this.$store.dispatch('user/setRegFlag',res.data.regFlag)
							this.$store.dispatch('user/setUserToken',res.data.token).then(() => {
								uni.switchTab({
									url: "/pages/tabber/My/My"
								})
							});
						})
					},
					fail: function (err) {
				        // 登录授权失败  
				        // err.code是错误码

				    }
				})

			},
			// 隐私政策用户协议
			toPrivacy(){
				// this.isAgree = true
				uni.navigateTo({
					url: '/pagesOnw/home/privacy?isagree=1'
				})
			},
			// 用户协议
			toUserPrivacy(){
				// this.isAgree = true
				uni.navigateTo({
					url: '/pagesOnw/home/home?isagree=1'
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
				if(!this.isAgree){
					this.$u.toast('请阅读同意用户协议等');
					return false
				}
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
				}).catch((err) => {
					uni.hideLoading();
					this.$u.toast('发送失败');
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
				let shareUid = uni.getStorageSync('shareUid') || 0
				let obj = {
					mobile: this.phone,
					smsCode: this.code,
					inviterUid: shareUid
				}
				tellogin(obj).then((res) => {

					if(res.data && res.data.token){
						this.$tools.showtt('登录成功')
						uni.setStorageSync("token", res.data.token)
						this.$store.dispatch('user/setRegFlag',res.data.regFlag)
						this.$store.dispatch('user/setUserToken',res.data.token).then(() => {
							uni.switchTab({
								url: "/pages/tabber/My/My"
							})
						});
					}else{
						let msg = res.data.title || '登录失败'
						this.$tools.showtt(msg)
					}
					// this.$emit('loginSuccess',res.data.regFlag)
				}).catch((err) => {

					let msg = err.msg || '登录失败'
					this.$tools.showtt(msg)
				})
				
			},
			setCustomUIWithConfig:function(){
                if (!supplierEnabled('jiguang')) { showSupplierDisabled(); return }
				let self = this;
				// this.jv.addCustomViewsClickCallback(id=>{
				// 	self.showModal('customViewclick',"id:"+id);
				// });
				if(uni.getSystemInfoSync().platform == "ios"){
					this.jv.setCustomUIWithConfigiOS({
						navColor:0xff8f60fc,
						logBtnText:"一键登录",
						numberColor: 0xff8f60fc,
						numberSize: 24,
						privacyState:false,
						privacyTextFontSize: 14,
						appPrivacyColor:[0xff999999,0xff8f60fc],
						privacyCheckToastMessage:"请先阅读并同意认证服务条款等"
					});
				
				}else{
					this.jv.setCustomUIWithConfigAndroid({
						setNavColor:0xff8f60fc,
						setLogBtnText:" 一键登录 ",
						setNumberColor: 0xff8f60fc,
						setNumberSize: 24,
						setLogBtnHeight: 40,
						setPrivacyState:false,
						setPrivacyTextSize:12,
						setPrivacyCheckboxSize:16,
						setPrivacyTextCenterGravity: true,
						setAppPrivacyColor: [0xff000200,0xff8f60fc],
						enableHintToast:true,
						enableHintToastText:"请先阅读并同意认证服务条款等",
						setLoadingViewEnable:true,
						setStatusBarTransparent:true,
					})
				}
			},
		}
	}
</script>

<style>

</style>
