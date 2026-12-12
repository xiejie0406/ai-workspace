<template>
	<view>
		<u-upload ref="uUpload"
			:action="action" 
			:header="header"
			:width="width"
			:height="height"
			:max-count="maxCount"
			:multiple="multiple"
            :max-size="10 * 1024 * 1024"
            :limit-type="['bmp', 'gif', 'jpg', 'jpeg', 'png']"
			:file-list="fileList"
			@on-success="onSuccess"
			@on-remove="onRemove"
			@on-uploaded="onUploaded"
		></u-upload>
	</view>
</template>

<script>
	import { config } from '@/utils/config.js'
	export default {
		props:{
    modelValue: { default: undefined },
			value: [String, Object, Array],
			width: {
				type: Number,
				default: 200
			},
			height: {
				type: Number,
				default: 200
			},
			maxCount: {
				type: Number,
				default: 1
			},
			multiple: {
				type: Boolean,
				default: false
			}
		},
		data() {
			return {
				action: config.baseUrl + 'common/upload',
				header: {
					'X-App-Token': uni.getStorageSync('token'),
				},
				fileList: [],
				showList: [],
				valueList: []
			};
		},
		watch: {
		  $legacyModelValue: {
		    handler(val) {
		      if (val) {
		        // 首先将值转为数组
		        const list = Array.isArray(val) ? val : this.$legacyModelValue.split(',');
		        // 然后将数组转为对象数组
		        this.fileList = list.map(item => {
		          if (typeof item === "string") {
		            item = { url: item };
		          }
		          return { ...item, progress: 100, error: false };
		        });
				this.valueList = this.fileList.map(item => item.url)
                if (this.$refs.uUpload) this.$refs.uUpload.lists = this.fileList
		      } else {
		        this.fileList = [];
                this.valueList = [];
				// this.$refs.uUpload.lists = []
		        return [];
		      }
		    },
		    deep: true,
		    immediate: true
		  }
		},
		methods:{
            onSuccess(data, index, lists, name){
                if (!data || data.code !== config.successUploadCode || !data.data || !data.data.url) {
                    if (lists[index]) {
                        lists[index].error = true
                        lists[index].progress = 0
                        lists[index].response = null
                    }
                    uni.showToast({title: data && data.msg || '上传失败，请重试', icon: 'none'})
                    return false
                }
            },
            onUploaded(lists, name){
                this.valueList = lists.filter(item => !item.error && item.progress === 100).map(item => item.response && item.response.data ? item.response.data.url : item.url).filter(Boolean)
                this.$legacyEmit(this.valueList.toString())
            },
            onRemove(index, lists, name){
                this.onUploaded(lists, name)
            },
		}
	}
</script>

<style>

</style>
