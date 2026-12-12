<template>
	<view>
		<template v-if="stype">
			<template v-for="(item,index) in items" :key="index">
<view class="rowjbic mb34">
					<text>星座</text>
					<view class="rowic">
						<view style="display: inline-block;text-align: right;" 
							@click="open(item,index)" class="h40 c999 pr10"
							:class="items[0].result != '不限' ? 'w410' : 'w450'"
							>{{item.result?item.result:'请选择'}}</view>
						<text class="fwb c000 fs36"> > </text>
						<view class="ml24" v-if="items[0].result != '不限'">
							<u-icon v-if="index == 0" size="40" color="#CCCCCC" name="plus" @click="addItem"></u-icon>
							<u-icon v-else size="40" color="#CCCCCC" name="minus" @click="removeItem(index)"></u-icon>
						</view>
					</view>
				</view>
			</template>
		</template>
		<template v-else>
			<template v-for="(item,index) in items" :key="index">
<view class="rowjbic mb24">
					<text class="fs32 fwb ">星座</text>
					<view class="rowic">
						<view @click="open(item,index)" class=" h88 br44 fs28 pr20 rowjbic"
							:class="items[0].result != '不限' ? 'w410' : 'w450'"
							style="border: 1rpx solid #ddd; padding-left: 125rpx;">
							<text class="c999">{{item.result}}</text>
							<u-icon color="#CCCCCC" name="arrow-down"></u-icon>
						</view>
						<view class="ml24" v-if="items[0].result != '不限'">
							<u-icon v-if="index == 0" color="#CCCCCC" name="plus" @click="addItem"></u-icon>
							<u-icon v-else color="#CCCCCC" name="minus" @click="removeItem(index)"></u-icon>
						</view>
						<view v-else class="mr10"></view>
					</view>
				</view>
			</template>
		</template>
		<view>
			<u-select mode="single-column" title="星座" :safe-area-inset-bottom="true"
				@confirm="confirm" v-model="show" :list="list"></u-select>
		</view>
	</view>
</template>

<script>
	export default {
		props: ['vals','stype','isDisabled'],
		data() {
			return {
				show: false,
				results: '',
				items: [{ result: '' }],
				activeItem: {},
				showDisabled: false,
				list: [
					{ value: 1, label: '不限' },
					{ value: 2, label: '水瓶座' },
					{ value: 3, label: '双鱼座' },
					{ value: 4, label: '白羊座' },
					{ value: 5, label: '金牛座' },
					{ value: 6, label: '双子座' },
					{ value: 7, label: '巨蟹座' },
					{ value: 8, label: '狮子座' },
					{ value: 9, label: '处女座' },
					{ value: 10, label: '天秤座' },
					{ value: 11, label: '天蝎座' },
					{ value: 12, label: '射手座' },
					{ value: 13, label: '摩羯座' }
				]
			};
		},
		created() {
			this.results = this.vals
		},
		watch:{
			vals:{
				handler(newVal,oldVal){
					if(newVal){
						this.results = newVal
						this.formatVals(newVal)
					}
				},
				immediate: true
			},
			isDisabled:{
				handler(newVal,oldVal){
					this.showDisabled = newVal
				},
				immediate: true,
				deep: true
			},
		},
		methods:{
			formatVals(vals){
				if(vals){
					this.items = []
					if(vals.indexOf(',') > -1){
						vals.split(',').map((item) => {
							this.items.push({ result: item })
						})
					}else{
						this.items = [{ result: vals }]
					}

				}
			},
			open(item,index){
				if(!this.showDisabled){
					this.show = true
					this.activeItem = Object.assign({},item)
					this.activeItem.index = index
				}
			},
			confirm(e){
				let arr = []
				e.map((val, index) => {
					if(val.label == '不限' && this.activeItem.index > 0){
						this.$u.toast('您设置的星座条件为多个，如要继续设置“不限”，请删除其余的星座');
						this.activeItem.result = ''
					}else{
						this.activeItem.result = val.label
					}
				})
				this.items.forEach((item,index) => {
					if(this.activeItem.index == index){
						item.result = this.activeItem.result
					}
					if(item.result){
						arr.push(item.result)
					}
				})
				arr = Array.from(new Set(arr))
				this.results = arr.join(',')
				this.$emit('confirmAAA',this.results)
			},
			addItem(){
				if(this.showDisabled){
					return false
				}
				let len = this.items.length
				if(len >= 3){
					this.$u.toast('最多只能设置3种星座');
					return false
				}
				this.items.push({
					result:''
				});
			},
			removeItem(i){
				if(this.showDisabled){
					return false
				}
				if (i  > 0) {
					this.items.splice(i, 1)
				}
				let arr = []
				this.items.forEach((item,index) => {
					if(item.result){
						arr.push(item.result)
					}
				})
				this.results = arr.join(',')
				this.$emit('confirmAAA',this.results)
			}
		}
	}
</script>

<style>

</style>
