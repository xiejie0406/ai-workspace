import { apiResquest } from '../utils/requests.js'
//附近说列表
export const getNearbyList = (data) => {
    return apiResquest({
        url: 'nearbyTalk/nearbyTalkList',
        method: 'POST',
		data: data
    })
}
//我的说说列表
export const getMyTalkList = (data) => {
    return apiResquest({
        url: 'nearbyTalk/talkListMy',
        method: 'POST',
		data: data
    })
}
//发布附近说
export const addNearbyTalk = (data) => {
    return apiResquest({
        url: 'nearbyTalk/save',
        method: 'POST',
		data: data
    })
}
//删除附近说
export const delNearbyTalk = (data) => {
    return apiResquest({
        url: 'nearbyTalk/del',
        method: 'POST',
		data: data
    })
}
//删除附近说评论
export const delComment = (data) => {
    return apiResquest({
        url: 'nearbyTalk/commentDel',
        method: 'POST',
		data: data
    })
}
//详情
export const getNearbyTalkDetail = (data) => {
    return apiResquest({
        url: 'nearbyTalk/detail',
        method: 'POST',
		data: data
    })
}
//点赞，分享(1点赞 2分享 3取消点赞)
export const shareNearbyTalk = (data) => {
    return apiResquest({
        url: 'nearbyTalk/likeShare',
        method: 'POST',
		data: data
    })
}
//点赞，分享评论(1点赞 2分享 3取消点赞)
export const shareNearbyComment = (data) => {
    return apiResquest({
        url: 'nearbyTalk/likeComment',
        method: 'POST',
		data: data
    })
}
//评论附近说
export const commentNearbyTalk = (data) => {
    return apiResquest({
        url: 'nearbyTalk/comment',
        method: 'POST',
		data: data
    })
}
//未读附近说
export const unreadNearbyTalk = (data) => {
    return apiResquest({
        url: 'nearbyTalk/unreadNum',
        method: 'POST',
		data: data
    })
}
//消息列表
export const newsList = (data) => {
    return apiResquest({
        url: 'nearbyTalk/unreadMsgPage',
        method: 'POST',
		data: data
    })
}

// 只读服务端实际发布策略；本地直接发布不代表供应商审核通过。
export const getPublishingPolicy = () => apiResquest({
    url: 'nearbyTalk/publishingPolicy', method: 'POST', data: {}
})
