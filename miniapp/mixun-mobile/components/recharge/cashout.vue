<template>
	<view class="pr30 pl30" :class="{'dark':isDark == 1}">
		<view v-if="mockMode" class="fs28 mt30">模拟提现：仅更新测试账户记录，不向支付宝或微信出款。</view>
		<view class="h120 pt40 rowjbic fs28 c333 borderB-F7F6FA">
			<view class="title">可提现金额</view>
			<input class="fs28 tr" type="text" :disabled="true" :value="maxPrice" />
		</view>
		<view class="h80 rowjbic fs28 c333 borderB-F7F6FA">
			<view class="title">{{mockMode ? "提现金额（整数元）" : "提现金额"}}</view>
			<input v-model="price" class="fs28 tr" type="text" value="" placeholder="请输入提现金额" />
		</view>
	
		<view v-if="!mockMode" class="h80 rowjbic fs28 c333 borderB-F7F6FA">
			<view class="title">提现方式</view>
			<view class="rowic">
				<view class="rowic" @click="changeWithdrawalType(wxPay)">
					<view v-if="withdrawalType==wxPay" class="w30 h30 br-50 tc lh30 cfff select">✓</view>
					<view v-else class="w30 h30 br-50 notSelected"></view>
					<view class="ml10 title">微信</view>
				</view>
				<view class="rowic ml30" @click="changeWithdrawalType(aliPay)">
					<view v-if="withdrawalType==aliPay" class="w30 h30 br-50 tc lh30 cfff select">✓</view>
					<view v-else class="w30 h30 br-50 notSelected"></view>
					<view class="ml10 title">支付宝</view>
				</view>
			</view>
		</view>
		<view v-if="!mockMode" class="h80 rowjbic fs28 c333 borderB-F7F6FA">
			<view class="title">提现账户</view>
			<view>
				<text class="mr10">{{alipayAccount?alipayAccount:''}}</text>
				<text class="u-type-primary" style="color: #8f60fc;" @click="showAuthReal = true">{{alipayAccount?'编辑':'绑定账户'}}</text>
			</view>
		</view>
		<view class="rowjc mt40 mb40">
			<view @click="cashWithdrawal" class="h80 br50 cfff tc fs30 lh80 btnBg"
				style="width: 100%;">{{mockMode ? "提交模拟提现" : "提现"}}</view>
		</view>
		
		<u-popup v-if="!mockMode" mode="center" v-model="showAuthReal" border-radius="20" closeable>
			<view class="authContent">
				<view class="u-text-center fs36">提现绑定</view>
				<u-form :model="aform" ref="aForm" label-width="150">
					<u-form-item label="支付宝账户" prop="alipayAccount">
						<u-input v-model="aform.alipayAccount" placeholder="请输入支付宝账户" />
					</u-form-item>
					<u-form-item label="身份证号码" prop="idCardNo">
						<u-input v-model="aform.idCardNo" placeholder="请输入身份证号码" />
					</u-form-item>
					<u-form-item label="真实姓名" prop="realName">
						<u-input v-model="aform.realName" placeholder="请输入真实姓名" />
					</u-form-item>
					<u-form-item label="手机号码" prop="mobile">
						<u-input :disabled="true" v-model="aform.mobile" placeholder="请输入手机号码" />
					</u-form-item>
					<u-form-item label="短信验证码" prop="smsCode">
						<u-input style="width: 50%;float: left;" v-model="aform.smsCode" placeholder="验证码" />
						<view class="fs30" style="color: #8f60fc;" @tap="getCode">{{tips}}</view>
						<u-verification-code :seconds="seconds" ref="uCode" @change="codeChange"></u-verification-code>
					</u-form-item>
				</u-form>
				<u-button :custom-style="btnStyle" type="primary" @click="submitAuthReal" >提交</u-button>
			</view>
		</u-popup>
	</view>
</template>

<script>
import { runtime } from '@/utils/runtime.js'
	import { mapGetters,mapState } from 'vuex'
	import { getAlipayBind, withdraw, mockWithdraw, sendSms, withdrawAlipayAuth } from '@/api/recharge.js'
	import { QuerySharing } from '@/api/publishdata.js'
	export default {
		data() {
			return {
				btnStyle:{
					margin: '30rpx',
					boxShadow: 'inset 0rpx 5rpx 11rpx 2rpx #C19CCA',
					backgroundColor: '#8E5DB0',
					color: '#fff',
					// backgroundImage: 'linear-gradient(to bottom right, #a682e2, #28104c)',
					borderRadius: '20rpx'
				},
				maxPrice: 0,
				price: '',
                withdrawing: false,
                mockMode: runtime.paymentMode === 'MOCK',
				wxPay: 2,
				aliPay: 1,
				withdrawalType: 1, //
				showAuthReal: false,
				aform:{},
				alipayAccount:'',
				realName:'',
				seconds: 60,
				tips: '获取验证码',
			};
		},
		computed:{
			...mapGetters(['isDark'])
		},
		created() {
			this.aform.mobile = uni.getStorageSync('phone')
			this.refreshBalances()
            uni.$on('mixun:wallet-updated', this.refreshBalances)
            if (!this.mockMode) this.getAlipayAuth();
		},
		beforeUnmount() { uni.$off('mixun:wallet-updated', this.refreshBalances) },
        methods: {
            refreshBalances() {
                QuerySharing().then(res => { this.maxPrice = res.data.revenuePoints > 0 ? (res.data.revenuePoints/10).toFixed(2) : 0 }).catch(() => {})
            },
            async submitMockWithdraw() {
                const amount = Number(this.price)
                if (!Number.isSafeInteger(amount) || amount <= 0) { this.$u.toast('请输入正整数元的模拟提现金额'); return }
                this.withdrawing = true
                try {
                    await mockWithdraw({ withdrawRmb: amount })
                    this.$u.toast('模拟提现申请已提交，不发生真实转账')
                    uni.$emit('mixun:wallet-updated')
                } catch (_) { /* 请求层展示服务端真实拒绝 */ }
                finally { this.withdrawing = false }
            },
			//获取提现账户绑定
			getAlipayAuth(){
				getAlipayBind().then((res) => {
					this.alipayAccount = res.data.alipayAccount
					this.realName = res.data.realName
					this.$set(this.aform,'alipayAccount',this.alipayAccount)
				}).catch(()=>{})
			},
			codeChange(text) {
				this.tips = text;
			},
			getCode() {
				if (this.$refs.uCode.canGetCode) {
					if (!this.$tools.isPhone(this.aform.mobile)) {
						return false
					}
					this.sendCode();
				} else {
					this.$u.toast('倒计时结束后再发送');
				}
			},
			sendCode(){
				uni.showLoading({
					title: '正在获取验证码'
				})
				// type短信类型 1登录 2发布信息 3提现绑定
				sendSms({ mobile: this.aform.mobile, type: 3 }).then((res) => {
					uni.hideLoading();
					this.$u.toast('验证码已发送');
					this.$refs.uCode.start();
				}).catch(()=>{})
			},
			//提现账户修改
			submitAuthReal(){
				if (!this.$tools.isSfz(this.aform.idCardNo)) {
					return false
				}
				if (!this.aform.alipayAccount) {
					this.$u.toast('支付宝账户不能为空');
					return false
				}
				if (!this.aform.realName) {
					this.$u.toast('真实姓名不能为空');
					return false
				}
				if (!this.$tools.isPhone(this.aform.mobile)) {
					return false
				}
				if (!this.aform.smsCode) {
					this.$u.toast('短信验证码不能为空');
					return false
				}
				let args = Object.assign({},this.aform)
				args.alipayAccount = this.$aesEncrypt(args.alipayAccount)
				args.idCardNo = this.$aesEncrypt(args.idCardNo)
				withdrawAlipayAuth(args).then((res)=>{
					this.$u.toast(res.msg);
					this.showAuthReal = false;
					this.getAlipayAuth();
				}).catch(()=>{})
			},
			changeWithdrawalType(index) {
				if (index == this.wxPay) {
					this.$tools.showtt("暂时不支持微信支付")
					return false
				}
				this.withdrawalType = index
			},
			//提现
			cashWithdrawal() {
                if (this.withdrawing) return
                if (this.mockMode) { this.submitMockWithdraw(); return } 
				if (this.maxPrice == 0) {
					this.$u.toast('您当前没有可提现金额');
					return false
				}
				if(!this.alipayAccount){
					this.$u.toast('请先绑定提现账户');
					return false
				}
				if(!this.price){
					this.$u.toast('请输入您要提现的金额');
					return false
				}
				const amount = Number(this.price)
                if (!Number.isSafeInteger(amount) || amount <= 0) {
                    this.$u.toast('请输入正整数元的提现金额'); return
                }
				this.withdrawing = true
                withdraw({withdrawRmb:amount}).then((res) => {
					this.$u.toast('提现申请已提交，请等待处理');
					this.getAlipayAuth();
				}).catch(()=>{}).finally(() => { this.withdrawing = false })
			
			},
			
		}
	}
</script>

<style lang="scss" scoped>
	.btnBg{
		// background-image: linear-gradient(to bottom right, #a682e2, #28104c)!important;
		box-shadow: inset 0rpx 5rpx 11rpx 2rpx #C19CCA;
		background-color: #8E5DB0;
		font-weight: 500;
	}
	.authContent{
		width: 590rpx;
		background: #fff;padding: 40rpx;
		:deep(u-form-item .u-form-item--right__content__slot) {
			display: flex;
			u-input{
				flex: 1;
			}
		}
	}
	
	.select {
		// background-image: linear-gradient(to bottom right, #a682e2, #28104c);
		background-color: #8E5DB0;
	}
	.notSelected {
		border: 1rpx solid rgba(97, 50, 166, 0.5);
	}
	.dark{
		background: #111;min-height: 100vh;
		.title{
			color: #d2d2d2;
		}
		.borderB-F7F6FA{
			border-color: #181818;
		}
		input{
			color: #fff;
		}
	}
</style>
