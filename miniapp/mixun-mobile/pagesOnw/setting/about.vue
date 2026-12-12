<template>
	<view class="normalBox" :class="{'dark':isDark == 1}">
		<u-cell-group :border="false">
			<u-cell-item title="隐私政策" @click="toPrivacy"
				hover-class="none"
				:bg-color="isDark == 1 ? '#181818':'#fff'"
				:title-style="{color: isDark == 1 ? '#fff':'#000'}"
			></u-cell-item>
			<u-cell-item title="用户协议" @click="toUserPrivacy"
				hover-class="none"
				:bg-color="isDark == 1 ? '#181818':'#fff'"
				:title-style="{color: isDark == 1 ? '#fff':'#000'}"
			></u-cell-item>
			<u-cell-item title="版本号" :arrow="false"
				hover-class="none"
				:bg-color="isDark == 1 ? '#181818':'#fff'"
				:title-style="{color: isDark == 1 ? '#fff':'#000'}"
			>
			<template #right-icon><view >
				<view>{{version}}<strong style="color: red;" v-if="isnew">（有新版本）</strong></view>
				<!-- <u-badge v-if="isnew" :absolute="false" :is-dot="true"></u-badge> -->
			</view></template>
			</u-cell-item>
			<u-cell-item title="意见反馈客服邮箱" value="mixun_service@yxrl.cc" :arrow="false"
				hover-class="none"
				:border-bottom="false"
				:bg-color="isDark == 1 ? '#181818':'#fff'"
				:title-style="{color: isDark == 1 ? '#fff':'#000'}"
			></u-cell-item>
		</u-cell-group>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { getAppVersion } from '@/api/publishdata.js'
	import { versionName } from '@/manifest.json'
	export default {
		data() {
			return {
				version: versionName,
				isnew: false
			}
		},
		computed:{
			...mapGetters(['isDark'])
		},
		onShow() {
			this.$tools.setThemeStyle(this.isDark)
			
		},
		onLoad() {
            // APP 实际安装版本优先；H5/微信使用本工程 manifest 版本，不查询原生更新。
            // #ifdef APP-PLUS
            uni.getSystemInfo({
                success: ({ appWgtVersion, appVersionCode }) => {
                    this.version = appWgtVersion || versionName
                    if (appVersionCode != null) this.getVersion(appVersionCode)
                }
            })
            // #endif
		},
		methods: {
			getVersion(v){
				getAppVersion({versionCode: v}).then((res) => {

					this.isnew = res.data.needUpdate
				}).catch((err) => {

				})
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
		}
	}
</script>

<style lang="scss" scoped>
	.normalBox{
		background: #efefef;width: 100%;height: 100vh;
		&.dark{
			background: #111111;
			:deep(.u-border-bottom) {
				&::after{
					border-color: #111111;
				}
			}
		}
	}
</style>
