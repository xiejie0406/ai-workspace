<template>
	<view class="pr30 pl30" :class="{'dark':isDark == 1}">
		<scroll-view scroll-y style="height: calc(100vh - 80rpx);width: 100%;" @scrolltolower="onreachBottom">
			<!-- <view class="fs30 fwb mt30">账户明细</view> -->
			<view v-if="recordList && recordList.length > 0" class="pb30 mt20">
				<view v-for="(item,index) in  recordList" :key='index' class="pt20 pb20 lineItem">
					<view class="rowjbic">
						<view class=" cf00" style="color: #8259bf;">{{item.consumeName}} {{item.consumeAmount}}</view>
						<!-- <view class="fs28 fwb">{{item.payTpye==2?'充值':'提现'}}</view> -->
						<view class="fs24 c888">{{item.consumeDate}}</view>
					</view>
					<!-- <view class="rowjbic mt20 mb20">
						<view class=" cf00" style="color: #AD25FC;">充值{{item.rechargeTitle}}</view>
				
					</view> -->
				</view>
				<view class="mt30">
					<u-loadmore :status="listStatus" />
				</view>
			</view>
			<view v-else class="tc c888 fs26 pt100 pb30">
				暂时没有任何交易记录
			</view>
		</scroll-view>
	</view>
</template>

<script>
	import { mapGetters,mapState } from 'vuex'
	import { getConsumeList } from '@/api/recharge.js'
	export default {
		data() {
			return {
				listPage: 1,
				listSize: 20,
				listStatus:'loadmore',
				recordList: []
			};
		},
		computed:{
			...mapGetters(['isDark'])
		},
		created() {
			this.getList()
            uni.$on('mixun:wallet-updated', this.refreshWalletRecords)
		},
        beforeUnmount() { uni.$off('mixun:wallet-updated', this.refreshWalletRecords) },
		methods:{
            refreshWalletRecords() { this.listPage = 1; this.getList() },
			// scroll-view到底部加载更多
			onreachBottom() {

				this.listStatus = 'loading';
				this.listPage = ++ this.listPage;
				this.getList()
			},
			getList() {
				getConsumeList({ page:this.listPage, size:this.listSize }).then((res) => {
					if(this.listPage === 1){
						this.recordList = res.data.consumeInfos
					}else{
						this.recordList = this.recordList.concat(res.data.consumeInfos)
					}
					if(res.data.consumeInfos.length < this.listSize) this.listStatus = 'nomore';
					else this.listStatus = 'loading';
					
				}).catch(() => {})
			},
		}
	}
</script>

<style lang="scss" scoped>
.lineItem{
	border-bottom: 1rpx solid #f7f6fa;
}
.dark{
	background: #111;min-height: 100vh;
	.lineItem{
		border-bottom: 1rpx solid #181818;
	}
}
</style>
