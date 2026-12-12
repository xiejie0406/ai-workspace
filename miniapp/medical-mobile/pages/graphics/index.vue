<template>
	<div>
		<!-- 病情咨询模块 -->
		<!-- 文本域 -->
		<view class="graphics-back">
			<text class="graphics-Title">请详细描述你的病情</text>
			<textarea placeholder="为了更好获得医生帮助，请尽可能详细描述病情" maxlength="300" placeholder-class="textarea-color"
				:auto-focus="true" v-model="submitData.consultationContent" />
		</view>
		<!-- 上传图片 -->
		<view class="graphics-back">
			<text class="graphics-Title">上传检查报告或患处照片</text>
			<u-upload 
			:action="action"
			:auto-upload="true"
			:disabled="uploading"
			:before-upload="uploadImage"
			@on-remove="removeImage" 
			@on-success="onSuccess"
			:max-size="5 * 1024 * 1024" 
			max-count="1"
			name="file"></u-upload>
			<view>图片仅用于本次咨询，保存为本人私有附件。</view>
		</view>
		<!-- 选择就诊人 -->
		<view class="graphics-back">
			<text class="graphics-Title">选择就诊人</text>
			<view class="patient-view">
				<image src="/static/other/touxiang.svg.png" mode="widthFix"></image>
				<text>{{name}}</text>
				<text @click="choosePatient">{{name == '' ? '选择就诊人' : '重新选择'}}</text>
			</view>
		</view>
		<!-- 提交 -->
		<view style="height:300rpx"></view>
		<view class="submit">
			<text @click="canCel">取消</text>
			<text @click="subMit">提交</text>
		</view>
	</div>
</template>

<script>
import uploadPatientImage from '@/common/uploadFile.js'
	export default {
		data() {
			return {
				// 咨询数据
				submitData: {
					patientId: '',
					consultationImg: '',
					consultationContent: '',
					consultationDate: ''
				},
				name: '',
				li: '',
				allpages: '',
				// 上传图片地址
				action: '',
                uploading: false,
                imageUploadRevision: 0
			}
		},
		methods: {
            uploadImage(index, files) {
                // uView 1 没有 http-request 注入点，取消其默认请求后统一使用患者上传边界。
                const file = files[index]
                if (!file) return false
                const revision = ++this.imageUploadRevision
                this.uploading = true
                this.submitData.consultationImg = ''
                uploadPatientImage(file.url).then(response => {
                    if (revision !== this.imageUploadRevision || !files.includes(file)) return
                    this.onSuccess(response)
                    file.progress = 100
                    file.error = false
                    file.response = response
                }).catch(error => {
                    if (revision !== this.imageUploadRevision || !files.includes(file)) return
                    file.progress = 0
                    file.error = true
                    this.submitData.consultationImg = ''
                }).finally(() => { if (revision === this.imageUploadRevision) this.uploading = false })
                return false
            },
            removeImage() {
                this.imageUploadRevision++
                this.uploading = false
                this.submitData.consultationImg = ''
            },
			canCel() {
				// 回退一级
				uni.navigateBack({
					delta: 1
				})
			},
			checkboxChange(event) {
				this.submitData.guide = event.detail.value.length === 0 ? false : true
			},
			// 选择就诊人
			choosePatient() {
				uni.navigateTo({
					url: "/pages/my/my-patient/my-patient"
				})
			},
			getDate() {
				const date = new Date();
				const year = date.getFullYear();
				const month = date.getMonth() + 1;
				const day = date.getDate();

				if (month > 9) {
					this.submitData.consultationDate = year + '-' + month + '-' + day
				} else {
					this.submitData.consultationDate = year + '-0' + month + '-' + day
				}

			},
			async subMit() {
                if (this.uploading) {
                    uni.showToast({ title: '图片正在上传，请稍候', icon: 'none' })
                    return
                }
                if (!this.submitData.patientId || !this.submitData.consultationContent.trim()) {
                    uni.showToast({ title: '请选择就诊人并填写咨询内容', icon: 'none' })
                    return
                }
				//请求发送
				let res = await this.$u.api.addConsultation(this.submitData)
				if (res.code == 200) {
					uni.showModal({
                        title: '咨询记录已保存',
                        content: (res.data && res.data.message) || '咨询已保存为待分诊记录，邮件通知尚未接入，未发送邮件。',
                        showCancel: false,
                        success: () => this.canCel()
                    })
				} else {
					uni.showToast({
						title: '失败',
						content: res.message
					})
				}

			},
			// 图片上传成功回调函数
			onSuccess(response){
				this.submitData.consultationImg = response.data

			},
			getData() {

			}
		},
		onLoad() {
			this.getDate();
		},
		onShow() {
			this.allpages = getCurrentPages();
			this.li = this.allpages[this.allpages.length - 1]
			if ("idd" in this.li) {
				this.name = this.li.idd.name
				this.submitData.patientId = this.li.idd.id
			}
		}

	}
</script>

<style>
	/* 表单提交 */
	@import url('../../common-style/form.css');

	page {
		background-color: #fafafa;
	}

	.graphics-back {
		background-color: #ffffff;
		margin: 20rpx;
		padding: 20rpx;
		border-radius: 10rpx;
	}

	.graphics-Title {
		font-size: 35rpx;
		font-weight: bold;
		display: block;
		padding-bottom: 20rpx;
	}

	textarea {
		width: 100%;
		height: 250rpx;
	}

	.textarea-color {
		color: #00c8c8;
	}

	/* 上传图片 */
	.pat-image {
		display: flex;
		flex-wrap: wrap;
	}

	.pat-image view {
		width: calc(33.3% - 5rpx*2);
		height: 200rpx;
		margin: 5rpx;
	}

	.pat-image image {
		width: 100%;
		height: 100%;
		display: block;
		border-radius: 7rpx;
	}

	.upload-Image {
		position: relative;
	}

	.upload-Image image:nth-child(2) {
		width: 30rpx !important;
		height: 30rpx !important;
		position: absolute;
		top: 0;
		right: 0;
	}

	/* 选择就诊人 */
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
</style>
