<template>
	<view>
		<u-navbar title="个人资料修改"></u-navbar>
		<view class=" mt20 pl32 pr32 rowjbic">
			<view class="">
				头像
			</view>
			<!-- <button open-type="chooseAvatar" @chooseavatar="chooseAvatar" class="w296">
				<image :src="userInfo.icon" mode="" class="w146 h146 br-50" style="float: left;"></image>
			</button> -->
			<view class="w296">
				<image :src="userInfo.icon" mode="aspectFill" class="w146 h146 br-50" @click="chooseImg"></image>
			</view>
		</view>

		<view class=" mt20 pl32 pr32 rowjbic h100 borderB-F7F6FA">
			<view class="">
				昵称
			</view>
			<input type="nickname" v-model="userInfo.nickname" class="fs28 tl" placeholder="请输入用户昵称" />
		</view>




		<view class=" mt20 pl32 pr32 rowjbic h100 borderB-F7F6FA">
			<view class="">
				性别
			</view>
			<!-- <input @click="isSex=true" :disabled="isSex"  v-model="textSex" class="fs28 tr"
				placeholder="请选择性别" /> -->
			<input :disabled="true"  v-model="textSex" class="fs28 tl"
				placeholder="--" />
		</view>
		<u-select mode="single-column" :safe-area-inset-bottom="true" @confirm="confirm('sex',$event)" v-model="isSex"
			:list="sexList"></u-select>




		<view class=" mt20 pl32 pr32 rowjbic h100 borderB-F7F6FA">
			<view class="">
				地址
			</view>
			<!-- <input @click="isAddress=true" class="fs28 tr" :disabled="isAddress" type="text" v-model="userInfo.city" value="" placeholder="请选择地址" /> -->
			<input class="fs28 tl" :disabled="true" type="text" v-model="userInfo.city" value="" placeholder="--" />
		</view>
		<u-picker v-model="isAddress" mode="region" @confirm="confirmA"></u-picker>
		<view class=" mt20 pl32 pr32 rowjbic h100 borderB-F7F6FA">
			<view class="">
				年龄
			</view>
			<input type="number" v-model="userInfo.age" :disabled="true" class="fs28 tl" placeholder="--" />

		</view>

		<view class="mr10">
			<u-select mode="mutil-column" title="年龄" :safe-area-inset-bottom="true" @confirm="confirm('age',$event)" v-model="isAge"
				:list="ageList">
			</u-select>
		</view>


		<view class=" mt20 pl32 pr32 rowjbic h100 borderB-F7F6FA">
			<view class="">
				身高
			</view>
			<!-- <input @click="isHeight=true" :disabled="isHeight"  v-model="userInfo.height" class="fs28 tr"
				placeholder="请选择身高" /> -->
			<input :disabled="true"  v-model="userInfo.height" class="fs28 tl"
				placeholder="--" />

		</view>

		<view class="mr10">
			<u-select mode="single-column" title="身高" :safe-area-inset-bottom="true" @confirm="confirm('height',$event)"
				v-model="isHeight" :list="heightList"></u-select>
		</view>
		<view class=" mt20 pl32 pr32 rowjbic h100 borderB-F7F6FA">
			<view class="">
				星座
			</view>
			<!-- <input @click="isConstellate=true" :disabled="isConstellate"  v-model="userInfo.constellation" class="fs28 tr"
				placeholder="请选择星座列表" /> -->
			<input :disabled="true"  v-model="userInfo.constellation" class="fs28 tl"
				placeholder="--" />
		</view>



		<u-select mode="single-column" title="星座" :safe-area-inset-bottom="true" @confirm="confirm('constellation',$event)"
			v-model="isConstellate" :list="constellationList"></u-select>
		<view class=" mt20 pl32 pr32 rowjbic h100 borderB-F7F6FA">
			<view class="">
				生肖
			</view>
			<!-- <input @click="isZodiac=true" :disabled="isZodiac" v-model="userInfo.zodiac" class="fs28 tr"
				placeholder="请选择生肖" /> -->
			<input :disabled="true" v-model="userInfo.zodiac" class="fs28 tl"
				placeholder="--" />
		</view>

		<u-select mode="single-column" title="生肖" :safe-area-inset-bottom="true" @confirm="confirm('zodiac',$event)"
			v-model="isZodiac" :list="zodiacList"></u-select>
		<view class=" mt20 pl32 pr32 rowjbic h100 borderB-F7F6FA">
			<view class="">
				自评
			</view>
			<input type="number" :disabled="true" v-model="userInfo.faceScore" class="fs28 tl" placeholder="--" />
		</view>
		<view class=" w450 h80 br20 c000 rowjcic" style=" margin: 100rpx auto 0; background-color: darkorange;"
			@click="submit">
			保存
		</view>
		
		<yk-authpup ref="authpup" type="top" :isNativeHead="false" @changeAuth="changeAuth" permissionID="READ_EXTERNAL_STORAGE"></yk-authpup>
	</view>
</template>

<script>
	import permision from "@/js_sdk/wa-permission/permission.js"
	import { QueryMyInformation, PublishPersonalInformation } from '@/api/publishdata.js'
	import ykAuthpup from "@/components/yk-authpup/yk-authpup";
	export default {
		components: {
		        ykAuthpup
		    },
		data() {
			return {
				userInfo: {},
				shortHeadImage:'',
				isAddress: false,
				isSex: false,
				textSex: '',
				sexList: [{
						value: 0,
						label: '未知'
					}, {
						value: 1,
						label: '男'
					},
					{
						value: 2,
						label: '女'
					}
				],
				isAge: false,
				ageList: [
					[{
							value: 0,
							label: '不限'
						},

					],
					[{
							value: 0,
							label: '不限'
						},

					]

				],
				isConstellate: false, //星座
				constellationList: [{
						value: 1,
						label: '不限'
					},
					{
						value: 2,
						label: '水瓶座'
					},
					{
						value: 3,
						label: '双鱼座'
					},
					{
						value: 4,
						label: '白羊座'
					},
					{
						value: 5,
						label: '金牛座'
					},
					{
						value: 6,
						label: '双子座'
					},
					{
						value: 7,
						label: '巨蟹座'
					},
					{
						value: 8,
						label: '狮子座'
					},
					{
						value: 9,
						label: '处女座'
					},
					{
						value: 10,
						label: '天秤座'
					},
					{
						value: 11,
						label: '天蝎座'
					},
					{
						value: 12,
						label: '射手座'
					},
					{
						value: 13,
						label: '摩羯座'
					},
				],
				isHeight: false,
				heightList: [],
				isZodiac: false,
				zodiacList: [{
						value: 1,
						label: '不限'
					}, {
						value: 2,
						label: '子鼠'
					},
					{
						value: 3,
						label: '丑牛'
					},
					{
						value: 4,
						label: '寅虎'
					},
					{
						value: 5,
						label: '卯兔'
					},
					{
						value: 6,
						label: '辰龙'
					},
					{
						value: 7,
						label: '巳蛇'
					},
					{
						value: 8,
						label: '午马'
					},
					{
						value: 9,
						label: '未羊'
					},
					{
						value: 10,
						label: '申猴'
					},
					{
						value: 11,
						label: '酉鸡'
					},
					{
						value: 12,
						label: '戌狗'
					},
					{
						value: 13,
						label: '亥猪'
					},
				],
				
				
				sexIndex:'',
				ageIndex:'',
				heightIndex:'',
				constellationIndex:'',
				zodiacIndex:'',

			}
		},
		onLoad(data) {
			this.getUserInfo()
			this.generateData()
		},
		created() {
			uni.$on('uAvatarCropper', path => {
				this.uspImage(path)
			})
		},
		methods: {
			confirm(parameter,e){

				if(parameter == 'sex'){
					this.textSex = e[0].label
					this.userInfo[parameter]=e[0].value
				}else{
					this.userInfo[parameter]=e[0].label
				}

			},
			confirmA(e){
					this.userInfo.city=e.province.label+'-'+e.city.label
			},
			
			
			
			
			getUserInfo() {
				let obj = {}
				// this.$tools.axios('POST', 'user/info/me', obj).then(res => {
				QueryMyInformation().then((res) => {
					if (res.code == 0) {
						this.userInfo = res.data.userinfo
						if(this.userInfo.sex == 1){
							this.textSex = '男'
						}else if(this.userInfo.sex == 2){
							this.textSex = '女'
						}else{
							this.textSex = '未知'
						}
					} else {
						this.userInfo = {}
						this.$tools.showtt(res.msg)
					}
				})
			},






			generateData() {

				for (let i = 0; i <= 58; i++) {
					// console.log(i);
					this.heightList[i] = {
						id: i + 1,
						label: i + 142
					}
				}

				for (let b = 0; b <= 82; b++) {
					// console.log(i);
					this.ageList[0].push({
						value: b + 1,
						label: b + 18
					})
					this.ageList[1].push({
						value: b + 2,
						label: b + 19
					})
				}
			},






			// 修改头像
			chooseAvatar(e) {
				this.userInfo.icon = e.detail.avatarUrl
				this.uspImage(e.detail.avatarUrl)

			},
			changeAuth(){
				this.$u.route({
					// 关于此路径，请见下方"注意事项"
					url: '/uview-ui/components/u-avatar-cropper/u-avatar-cropper',
					// 内部已设置以下默认参数值，可不传这些参数
					params: {
						// 输出图片宽度，高等于宽，单位px
						destWidth: 300,
						// 裁剪框宽度，高等于宽，单位px
						rectWidth: 200,
						// 输出的图片类型，如果'png'类型发现裁剪的图片太大，改成"jpg"即可
						fileType: 'jpg',
					}
				})
			},
			// vue的method里编写如下代码
			async requestAndroidPermission(permisionID,callback) {
			    var result = await permision.requestAndroidPermission(permisionID)
			    var strStatus
			    if (result == 1) {
			        strStatus = "已获得授权"
			    } else if (result == 0) {
			        strStatus = "未获得授权"
			    } else {
			        strStatus = "被永久拒绝权限"
			    }
				if(result == 1){
					callback()
				}else{
					uni.showModal({
					    content: permisionID + strStatus,
					    showCancel: false
					});
				}
			},
			chooseImg(){
				let _this = this
				this.$refs['authpup'].open()
				// permision.judgeIosPermission("location")
				// this.requestAndroidPermission("android.permission.READ_EXTERNAL_STORAGE",function(){
				// 	_this.$u.route({
				// 		// 关于此路径，请见下方"注意事项"
				// 		url: '/uview-ui/components/u-avatar-cropper/u-avatar-cropper',
				// 		// 内部已设置以下默认参数值，可不传这些参数
				// 		params: {
				// 			// 输出图片宽度，高等于宽，单位px
				// 			destWidth: 300,
				// 			// 裁剪框宽度，高等于宽，单位px
				// 			rectWidth: 200,
				// 			// 输出的图片类型，如果'png'类型发现裁剪的图片太大，改成"jpg"即可
				// 			fileType: 'jpg',
				// 		}
				// 	})
				// })
				
				// uni.chooseImage({
				// 	count: 1,
				// 	success(img) {
				// 		console.log(img.tempFiles)
				// 		let arr = img.tempFiles
				// 		arr.forEach((item) => {
				// 			_this.compressImg(item.path)
				// 		})
						
				// 	}
				// })
			},
			compressImg(src){
				  let _this = this
				  uni.compressImage({
					  src: src,
					  quality: 10,
					  success: res => {
						  _this.uspImage(res.tempFilePath)
						  // 	pathToBase64(res.tempFilePath).then(base64 => {
								// console.log(base64.length)
						  // 		_this.sendImageMsg(base64)
						  // 	})
					  }
				  })
			},
			uspImage(path) {

				let self = this;
				uni.uploadFile({
					url: this.$upload,
					filePath: path,
					fileType: 'image',
					name: 'file',
					header: {
						'X-App-Token': uni.getStorageSync('token')
					},
					formData: {

					},
					success: (res) => {
						let imgInfo = JSON.parse(res.data);

						if (imgInfo.code == 200) {
							this.userInfo.icon = imgInfo.data.url
							this.shortHeadImage = imgInfo.data.fileName
							uni.showToast({
								title: '上传成功',

							})

						} else {

							uni.showToast({
								title: '上传图片',
								icon: "none"
							})
						}
					}
				});
			},
			submit() {
				let obj = {
					avatarUrl: this.shortHeadImage ? this.shortHeadImage : this.userInfo.icon,
					nickname: this.userInfo.nickname,
					zodiac:this.userInfo.zodiac,
					constellation:this.userInfo.constellation,
					height:this.userInfo.height,
					age:this.userInfo.age,
					city:this.userInfo.city,
					sex:this.userInfo.sex,//=='未知'?'0':this.userInfo.sex=='男'?1:2,
					faceScore:this.userInfo.faceScore,
					userStatus: this.userInfo.userStatus,//1,//1开放
					isPublish: false
				}
				
				// this.$tools.axios('POST', 'user/info/modify', obj).then(res => {
				PublishPersonalInformation(obj).then((res) => {
					// if (res.code == 0) {
						this.$tools.showtt("保存成功")
						setTimeout(() => {
							this.$tools.goBack(1)
						}, 650)
					// } else {
					// 	this.$tools.showtt(res.msg)
					// }
				})
			},
		},

	}
</script>

<style>
	.avatar-wrapper {
		width: 300rpx;
		height: 300rpx;
		/* border-radius: 50%; */
		display: flex;
		align-items: center;
		justify-content: center;
	}
</style>
