<template>
	<view class="mainBox" :class="{'dark':isDark == 1}">
        <view v-if="capabilityState !== 'available'" class="desc">
            <view>{{ capabilityNotice }}</view>
            <u-button :disabled="capabilityState === 'loading'" @click="loadCapabilities">重新检查</u-button>
        </view>
        <template v-if="capabilityState === 'available'">
        <view class="desc">{{ capabilityNotice }}</view>
		<view class="desc">
			完成实名认证后可以进行圈子聊天、附近聊或其他需要实名认证的功能或服务，也可以找回你的账号或验证你账户的安全性。<br>
			你可以自主选择是否进行实名认证，未实名认证不影响你使用前述服务之外的其他服务。
		</view>
		<view class="formBox mt60">
			<u-form :model="form" ref="rForm" label-width="130">
				<u-form-item label="真实姓名" prop="realName"
					:label-style="{color: isDark == 1 ? '#fff':'#000'}"
				>
					<u-input v-model="form.realName" :custom-style="{ color: isDark == 1 ? '#fff':'#000' }" placeholder="输入真实姓名" />
				</u-form-item>
				<u-form-item label="身份证号" prop="idCardNo"
					:label-style="{color: isDark == 1 ? '#fff':'#000'}"
				>
					<u-input v-model="form.idCardNo" :custom-style="{ color: isDark == 1 ? '#fff':'#000' }" placeholder="输入身份证号" />
				</u-form-item>
			</u-form>
		</view>
		<view class="desc mt20">
			除真实姓名及身份证号外，为核验你提交的信息的真实性，我们在必要时会收集你的人脸信息，收集及处理方式可在以下协议中查看
		</view>
		<view class="mt30">
			<u-checkbox-group>
				<u-checkbox active-color="#8f60fc" shape="circle" name="agree" v-model="isAgree" @change="handleAgree">已阅读并同意
					<view @click="toAuthPrivacy" style="color: #8f60fc;display: inline-block;">实名认证服务协议</view>
				</u-checkbox>
			</u-checkbox-group>
		</view>
		<view class="mt40 rowic">
			<u-button class="groupBtn w-100"
				:custom-style="isDark == 1 ? customStyleDark : customStyleLight" 
				:hair-line="false" 
				hover-class="none"
				@click="submit"
			>同意协议并认证</u-button>
		</view>
        </template>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { realNameAuth, authCapabilities } from '@/api/publishdata.js'
	export default {
		data(){
			return {
				customStyleDark: {
					boxShadow: 'inset 0rpx 5rpx 11rpx 2rpx #C19CCA',
					backgroundColor: '#8E5DB0',
					color: '#fff',
					fontWeight: '500'
				},
				customStyleLight: {
					boxShadow: 'inset 0rpx 5rpx 11rpx 2rpx #FCE4E7',
					backgroundColor: '#FBCF63',
					color: '#333',
					fontWeight: '500'
				},
                capabilityState: 'unknown',
                capabilityNotice: '实名认证能力尚未确认，当前不收集姓名和身份证信息',
				isAgree: false,
				form: {
					realName: '',
					idCardNo: '',
				},
				rules: {
					realName: [
						{ 
							required: true, 
							message: '请输入真实姓名', 
							trigger: 'change'
						}
					],
					idCardNo: [
						{
							required: true,
							message: '输入身份证号', 
							trigger: 'change'
						}
					]
				}
			}
		},
		computed:{
			...mapGetters(['isDark'])
		},
		onLoad(e) {
            this.loadCapabilities()
		},
		onShow() {
			this.$tools.setThemeStyle(this.isDark)
		},
		methods: {
            async loadCapabilities() {
                if (this.capabilityState === 'loading') return
                this.capabilityState = 'loading'
                this.capabilityNotice = '正在确认实名认证能力，当前不收集姓名和身份证信息'
                try {
                    const res = await authCapabilities()
                    const data = res && (res.code === 0 || res.code === 200) ? res.data : null
                    this.capabilityState = data && data.realNameAuthAvailable === true ? 'available' : 'unavailable'
                    this.capabilityNotice = data && typeof data.notice === 'string' && data.notice.trim()
                        ? data.notice : '实名认证暂未启用，当前不收集姓名和身份证信息'
                    if (this.capabilityState === 'available') {
                        await this.$nextTick()
                        this.setFormRules()
                    }
                } catch (_) {
                    this.capabilityState = 'unavailable'
                    this.capabilityNotice = '实名认证能力暂时无法确认，当前不收集姓名和身份证信息'
                }
                if (this.capabilityState !== 'available') {
                    this.form.realName = ''
                    this.form.idCardNo = ''
                    this.isAgree = false
                }
            },
            setFormRules() {
                if (this.capabilityState === 'available' && this.$refs.rForm) this.$refs.rForm.setRules(this.rules)
            },
			handleAgree({ value }){
				this.isAgree = value
			},
			toAuthPrivacy(){
				uni.navigateTo({
					url: '/pagesOnw/home/realauth'
				})
			},
			submit() {
                if (this.capabilityState !== 'available' || !this.$refs.rForm) {
                    uni.showToast({ title: this.capabilityNotice, icon: 'none' })
                    return
                }
				let _this = this
				this.$refs.rForm.validate(valid => {
					if (valid) {
						let args = Object.assign({},this.form)
						args.idCardNo = this.$aesEncrypt(args.idCardNo)
						realNameAuth(args).then(res => {
							uni.navigateTo({
								url: '/pagesOnw/setting/authresult'
							})
						}).catch((err) => {

						})
					}
				});
			}
		},
		onReady() {
			this.setFormRules();
		}
	}
</script>

<style lang="scss" scoped>
	.mainBox{
		padding: 24rpx 32rpx;box-sizing: border-box;width: 100%;height: calc(max(100vh, 470px));
		.desc{
			color: #909399;
		}
		.formBox{
			height: calc(100vh - 680rpx);min-height: 260rpx;
		}
		:deep(.u-btn--bold-border) {
			border: none;
			border-radius: 10rpx;
		}
		&.dark{
			background: #111111;
			.desc{
				color: #666;
			}
			
			:deep(.u-border-bottom) {
				&::after{
					border-color: #181818;
				}
			}
		}
	}
</style>
