import { runtime, localResource } from '@/utils/runtime.js'
import { apiResquest } from '../utils/requests.js'
//消息记录列表
export const getGroupMsgList = (data) => {
    return apiResquest({
        url: 'chatMsg/groupChatPage',
        method: 'POST',
		data: data
    })
}
//圈子记录列表
export const getCircleMsgList = (data) => {
    return apiResquest({
        url: 'chatMsg/circleChatPage',
        method: 'POST',
		data: data
    })
}
//私聊记录列表
export const getPrivateMsgList = (data) => {
    return apiResquest({
        url: 'chatMsg/privateChatPage',
        method: 'POST',
		data: data
    })
}
//范围内在线人数
export const getAroundOnline = (data) => {
    return apiResquest({
        url: 'chatMsg/nearbyOnlineUser',
        method: 'POST',
		data: data
    })
}
//圈子在线人数
export const getCircleOnline = (data) => {
    return apiResquest({
        url: 'chatMsg/circleOnlineUser',
        method: 'POST',
		data: data
    })
}
//附近广播消息
export const getAroundBroadcast = (data) => {
    return apiResquest({
        url: 'chatMsg/broadcastChatPage',
        method: 'POST',
		data: data
    })
}
//点赞群聊消息
export const likeGroupMsg = (data) => {
    return apiResquest({
        url: 'chatMsg/likeMsg',
        method: 'POST',
		data: data
    })
}
//上报经纬度
export const pushPosition = (data) => {
    return apiResquest({
        url: 'chatMsg/pushPosition',
        method: 'POST',
		data: data
    })
}
//添加圈子
export const addChatCircle = (data) => {
    return apiResquest({
        url: 'chatCircle/save',
        method: 'POST',
		data: data
    })
}
//圈子列表
export const getChatCircleList = (data) => {
    return apiResquest({
        url: 'chatCircle/chatPage',
        method: 'POST',
		data: data
    })
}
//进出圈 type1进 2出（统一用这个）
export const updateChatCircleType = (data) => {
    return apiResquest({
        url: 'chatCircle/inOut',
        method: 'POST',
		data: data
    })
}
//进出附近圈 type1进 2出
export const updateNearbyType = (data) => {
    return apiResquest({
        url: 'chatCircle/inOutNearby',
        method: 'POST',
		data: data
    })
}
//经纬度地址换算
export const exchangeAddress = (data) => {
    if (!runtime.geoBase) {
        const error = new Error('附近位置服务尚未配置')
        uni.showToast({ title: error.message, icon: 'none' })
        return Promise.reject(error)
    }
    return apiResquest({
		baseUrl: runtime.geoBase,
        url: 'verse',
        method: 'GET',
		data: data
    })
}
//私信用户列表
export const getPrivateList = (data) => {
    return apiResquest({
        url: 'chatUser/list',
        method: 'POST',
		data: data
    })
}
//删除私信用户
export const delPrivateUser = (data) => {
    return apiResquest({
        url: 'chatUser/remove',
        method: 'POST',
		data: data
    })
}
//消息详情
export const getMsgDetail = (data) => {
	return apiResquest({
	    url: 'chatMsg/detail',
	    method: 'POST',
		data: data
	})
}
//屏蔽用户
export const updateShield = (data) => {
    return apiResquest({
        url: 'chatUser/chatUserBlacklistSave',
        method: 'POST',
		data: data
    })
}
//移出屏蔽
export const removeShield = (data) => {
    return apiResquest({
        url: 'chatUser/chatUserBlacklistRemove',
        method: 'POST',
		data: data
    })
}
//屏蔽用户列表
export const getShieldList = (data) => {
    return apiResquest({
        url: 'chatUser/blacklist',
        method: 'POST',
		data: data
    })
}
//备注用户
export const remarkPrivateUser = (data) => {
    return apiResquest({
        url: 'chatUser/chatUserRemarkName',
        method: 'POST',
		data: data
    })
}
//已读消息
export const readMsg = (data) => {
    return apiResquest({
        url: 'chatMsg/readMsg',
        method: 'POST',
		data: data
    })
}
//未读总算
export const unreadMsgNums = (data) => {
    return apiResquest({
        url: 'chatMsg/privateChatUnreadMsgCount',
        method: 'POST',
		data: data
    })
}
