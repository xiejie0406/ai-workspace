<template>
	<view v-if="hideTabBar">
		<u-tabbar v-model="current" 
		height="60px"
		icon-size="50"
		:list="list" 
		:bg-color="isDark == 1 ? '#181818' : '#F8F8F8'"
		:active-color="isDark == 1 ? '#4230E9' : '#FCDD57'"
		:border-top="false"
		inactive-color="#A6AAB2"
		:mid-button="false"
		@change="handleTab"></u-tabbar>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	export default {
		name:"tabbar",
		props: ['currentIndex'],
		data() {
			return {
				lightList: [{
						iconPath: "/static/image/white/icon_home_n.png",
						selectedIconPath: "/static/image/white/icon_02home_s.png",
						text: '聊聊',
						count: 0,
						customIcon: false,
					},
					{
						iconPath: "/static/image/white/icon_nearby_n.png",
						selectedIconPath: "/static/image/white/icon_02nearby_s.png",
						text: '说说',
						count: 0,
						customIcon: false,
					},
					{
						iconPath: "/static/image/white/icon_looked_n.png",
						selectedIconPath: "/static/image/white/icon_02looked_s.png",
						text: '私信',
						count: 0,
						customIcon: false,
					},{
						iconPath: "/static/image/white/icon_i_n.png",
						selectedIconPath: "/static/image/white/icon_02i_s.png",
						text: '我的',
						count: 0,
						customIcon: false,
					},
				],
				darkList: [{
						iconPath: "/static/image/black/icon_home_n.png",
						selectedIconPath: "/static/image/black/icon_02home_s.png",
						text: '聊聊',
						count: 0,
						customIcon: false,
					},
					{
						iconPath: "/static/image/black/icon_nearby_n.png",
						selectedIconPath: "/static/image/black/icon_02nearby_s.png",
						text: '说说',
						count: 0,
						customIcon: false,
					},
					{
						iconPath: "/static/image/black/icon_looked_n.png",
						selectedIconPath: "/static/image/black/icon_02looked_s.png",
						text: '私信',
						count: 0,
						customIcon: false,
					},{
						iconPath: "/static/image/black/icon_i_n.png",
						selectedIconPath: "/static/image/black/icon_02i_s.png",
						text: '我的',
						count: 0,
						customIcon: false,
					},
				],
				list: [],
				current: 0
			};
		},
		computed:{
			...mapGetters(['isDark','hideTabBar','unreadMsgNums'])
		},
		watch:{
			unreadMsgNums: {
				handler(newVal,oldValue){
					let total = newVal || oldValue
					if(total > 0){
						this.lightList[2].count = total
						this.darkList[2].count = total
					}else{
						this.lightList[2].count = 0
						this.darkList[2].count = 0
					}

				},
				deep: true,
				immediate: true
			},
			isDark: {
				handler(newVal,oldValue){
					this.list = newVal == 1 ? this.darkList : this.lightList
				},
				deep: true,
				immediate: true
			}
		},
		created() {
			this.current = this.currentIndex || 0
			// this.list = this.isDark == 1 ? this.darkList : this.lightList
		},
		methods: {
			handleTab(index){
				if(index == 0){
					// uni.reLaunch({ url: '/pages/tabber/chat/index' });
					this.$emit('tabChange')
				}else if(index == 1){
					uni.switchTab({ url: '/pages/tabber/nearby/nearby' });
				}else if(index == 2){
					uni.switchTab({ url: '/pages/tabber/chat/privateList' });
				}else if(index == 3){
					uni.switchTab({ url: '/pages/tabber/My/My' });
				}
			}
		}
	}
</script>

<style lang="scss" scoped>

</style>
