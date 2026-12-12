import cache from '@/utils/cache'
import { catchBase64Img,delChatPicTemp,normalizeChatImage } from '@/utils/pictemp.js';
import { unreadMsgNums } from '@/api/chat.js'
let unreadRequestSequence = 0
const state = {
  chatNearbyId: cache.local.get('sockets-nearbyid') || '',
  chatTargetId: cache.local.get('sockets-targetid') || '',
  cachedChatKey: 'sockets-cache-key-'+cache.local.get('uid'),
  cachedChatMsgs: cache.local.get('sockets-cache-key-'+cache.local.get('uid')) || {},//cache.local.get('sockets-cache-msgs') || {},
  totalPrivateMsgs: cache.local.get('sockets-private-msgstotal') || {},//未读私信合计
  unreadMsgNums: cache.local.get('sockets-private-unreadmsgs') || 0,//未读私信数量（接口返回）
  // cachedCircleMsgs: cache.local.getJSON('sockets-circle-msgs') || {},
  chatMsgType: cache.local.get('sockets-msg-type') || '',
  circleGroupInfo: cache.local.get('sockets-group-info') || {},
}

const mutations = {
	ADD_UNREAD_MSGNUMS: (state, view) => {
	  state.unreadMsgNums = view
	  cache.local.set('sockets-private-unreadmsgs', view);
	},
	ADD_NEARBY_ID: (state, view) => {
	  state.chatNearbyId = view
	  cache.local.set('sockets-nearbyid', view);
	},
	ADD_TARGET_ID: (state, view) => {
	  state.chatTargetId = view
	  cache.local.set('sockets-targetid', view);
	},
	ADD_MSG_TYPE: (state, view) => {
		state.chatMsgType = view
		cache.local.set('sockets-msg-type', view);
	},
	ADD_CIRCLE_GROUP_INFO: (state, view) => {
		state.circleGroupInfo = Object.assign({},view)
		cache.local.set('sockets-group-info', state.circleGroupInfo);
	},
	DEL_CACHE_MSGS: (state, view) => {
		let key = ''
		let myuid = uni.getStorageSync("uid")
		if(view.type == 'privateChat'){//私聊
			key = view.uid == myuid ? view.toUid : view.uid
		}else if(view.type == 'circleChat' || view.chatType == 4){
			key = '4_' + view.groupId
		}else if(view.type == 'broadcastChat' || view.chatType == 3){
			key = '3_' + state.chatTargetId
		}else{
			key = myuid
		}
		if(key){
			state.cachedChatMsgs[key] = []
		}
		// cache.local.set('sockets-cache-msgs', state.cachedChatMsgs);
		cache.local.set(state.cachedChatKey, state.cachedChatMsgs);
	},
	DEL_HOUR_CACHE_MSGS: (state, view) => {
		let key = ''
		let myuid = uni.getStorageSync("uid")
		if(view.type == 'privateChat'){//私聊
			// key = view.uid == myuid ? view.toUid : view.uid
			return false
		}else if(view.type == 'circleChat' || view.chatType == 4){//圈子聊
			key = '4_' + view.groupId
		}else if(view.type == 'broadcastChat' || view.chatType == 3){
			key = '3_' + state.chatTargetId
		}else{
			key = myuid
		}
		if(key){
			let arr = []
			if(state.cachedChatMsgs[key] && state.cachedChatMsgs[key].length > 0){
				state.cachedChatMsgs[key].sort((a,b) => a.id - b.id)
				state.cachedChatMsgs[key].forEach((item,index) => {
					let msgt = new Date(item.msgTime).getTime()
					let nowt = new Date().getTime()
					if(nowt - msgt <= 86400000){
						arr.push(item)
					}else{
						if(item.msgType == 2){//超时的缓存图片清理
							delChatPicTemp(key,item.msgId)
						}
					}
				})
			}
			state.cachedChatMsgs[key] = arr
			cache.local.set(state.cachedChatKey, state.cachedChatMsgs);
		}
	},
	CLEAR_TOTAL_PRIVATE_MSGS: (state, view) => {
		let key = ''
		let myuid = uni.getStorageSync("uid")
		if(view.type == 'privateChat'){//私聊
			key = view.uid == myuid ? view.toUid : view.uid
		}
		if(key){
			state.totalPrivateMsgs[key] = []
		}
		cache.local.set('sockets-private-msgstotal', state.totalPrivateMsgs);
	},
	UPDATE_TOTAL_PRIVATE_MSGS: (state, view) => {
		let key = ''
		let myuid = uni.getStorageSync("uid")
		if(view.type == 'privateChat' || view.chatType == 1){//私聊
			key = view.userinfo.uid == myuid ? '' : view.userinfo.uid
			if(key){
				if(!state.totalPrivateMsgs[key]){
					let obj = {}
					obj[key] = []
					state.totalPrivateMsgs = Object.assign({},state.totalPrivateMsgs,obj)
				}
				state.totalPrivateMsgs[key].push(view.msgId)
				cache.local.set('sockets-private-msgstotal', state.totalPrivateMsgs);
			}
		}
	},
	UPDATE_CACHE_MSGS: (state, view) => {
		let key = ''
		let myuid = uni.getStorageSync("uid")
		if(view.type == 'privateChat' || view.chatType == 1){//私聊
			key = view.userinfo.uid == myuid ? view.toUid : view.userinfo.uid
		}else if(view.type == 'circleChat' || view.chatType == 4){//圈子聊
			key = '4_' + view.groupId
		}else if(view.type == 'broadcastChat' || view.chatType == 3){
			key = '3_' + state.chatTargetId
		}else{
			key = myuid
		}
		if(key){
			if(!state.cachedChatMsgs[key]){
				let obj = {}
				obj[key] = []
				state.cachedChatMsgs = Object.assign({},state.cachedChatMsgs,obj)

			}
			for (const [i, v] of state.cachedChatMsgs[key].entries()) {
			  if (v.msgId === view.msgId) {
				state.cachedChatMsgs[key].splice(i, 1)
			  }
			  if(view.quoteMsgId && view.quoteMsgId == v.id){
				  view.quoteMsgItem = v
			  }
			}
			if(view.msgType == 2 && view.msgContent){
				view.msgContent = normalizeChatImage(view.msgContent)
				if (/^data:image\/[^,]+;base64,/i.test(view.msgContent)) catchBase64Img(view.msgContent,key,view.msgId)
			}
			view.isFail = false
			if(!view.msgTime){
				view.msgTime = new Date().getTime()
			}
			state.cachedChatMsgs[key].push(view)
			state.cachedChatMsgs[key].sort((a,b) => a.id - b.id)
			// console.log(state.cachedChatMsgs[key])
			// cache.local.set('sockets-cache-msgs', state.cachedChatMsgs);

			cache.local.set(state.cachedChatKey, state.cachedChatMsgs);
		}
		
	}

}

const actions = {
	async refreshUnreadMsgnums({ commit }) {
		const sequence = ++unreadRequestSequence
		const sessionToken = uni.getStorageSync('token')
		const response = await unreadMsgNums()
		const raw = response.data
		const count = Number(raw)
		if (raw == null || raw === '' || !Number.isSafeInteger(count) || count < 0) throw new Error('未读总数响应不正确')
		// 保留服务端所有私聊/群聊计数；接受真实0，忽略晚到的旧请求，不自行减为0。
		if (sequence === unreadRequestSequence && sessionToken === uni.getStorageSync('token')) commit('ADD_UNREAD_MSGNUMS', count)
		return count
	},
	addUnreadMsgnums({ commit }, view) {
	  commit('ADD_UNREAD_MSGNUMS', view)
	},
	addNearbyId({ commit }, view) {
	  commit('ADD_NEARBY_ID', view)
	},
  addTargetId({ commit }, view) {
    commit('ADD_TARGET_ID', view)
  },
  addCircleGroupInfo({ commit }, view) {
    commit('ADD_CIRCLE_GROUP_INFO', view)
  },
  addMsgType({ commit }, view) {
    commit('ADD_MSG_TYPE', view)
  },
  updateCacheMsgs({ commit }, view) {
    commit('UPDATE_CACHE_MSGS', view)
  },
  clearCacheMsgs({ commit }, view) {
    commit('DEL_CACHE_MSGS', view)
  },
  clearHourCacheMsgs({ commit }, view) {
    commit('DEL_HOUR_CACHE_MSGS', view)
  },
  updatePrivateMsgsTotal({ commit }, view) {
    commit('UPDATE_TOTAL_PRIVATE_MSGS', view)
  },
  clearPrivateMsgsTotal({ commit }, view) {
    commit('CLEAR_TOTAL_PRIVATE_MSGS', view)
  }
}

export default {
  namespaced: true,
  state,
  mutations,
  actions
}
