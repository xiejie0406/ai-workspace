import { runtime, localResource } from '@/utils/runtime.js'
import { apiResquest } from '../utils/requests.js'
// 版本升级
export function getAppVersion (data) {
	return apiResquest({
		url:'app/update',
		method:'post',
		data: data,
	})
}
// 发布个人信息
export function PublishPersonalInformation (data) {
	return apiResquest({
		url:'user/info/modify',
		method:'post',
		data: data,
	})
}

// 择偶

export function MateSelection (data) {
	return apiResquest({
		url:'user/spouseConfig',
		method:'post',
		data:data,
	})
}

// 查询我的
export function QueryMyInformation (data) {
	return apiResquest({
		url:'user/info/me',
		method:'post',
		data: data,
	})
}

// 消息列表
export function NewsList (data) {
	return apiResquest({
		url:'msgNotify/list',
		method:'post',
		data: data,
	})
}
// 已读消息
export function readNews () {
	return apiResquest({
		url:'msgNotify/readAll',
		method:'post'
	})
}
// 查询别人择偶条件
export function getOtherCondition (data) {
	return apiResquest({
		url:'user/getSpouseConfig/other',
		method:'post',
		data: data,
	})
}
// 查询已经添加的条件
export function ConditionsHaveBeenAdded (data) {
	return apiResquest({
		url:'user/getSpouseConfig',
		method:'post',
		data: data,
	})
}

// 签到领积分
export function integralCheckin (data) {
	return apiResquest({
		url:'task/enroll',
		method:'post',
		data: data,
	})
}

// 查询被查看的次数
export function Viewed () {
	return apiResquest({
		url:'userLook/unlockMeCount',
		method:'post'
	})
}

// 查询自己已购买的信息
export function PurchasedInformation (data) {
	return apiResquest({
		url:'userLook/lookRecord',
		method:'post',
		data: data,
	})
}

// 查询被查看的记录
export function getViewedList (data) {
	return apiResquest({
		url:'userLook/unlockMeRecord',
		method:'post',
		data: data,
	})
}

// 两元随机匹配有缘人（首页推荐用户(缘分交友)）
export function RandomMatching (data) {
	return apiResquest({
		url:'user/recommend',
		method:'post',
		data: data
	})
}
//20积分解锁查看
export function twoView (data) {
	return apiResquest({
		url:'userLook/lookUser_1',
		method:'post',
		data: data,
	})
}

//跳过问答查看
export function jumpView (data) {
	return apiResquest({
		url:'userLook/lookUser_3',
		method:'post',
		data: data,
	})
}

// 5元高级搜索（搜索用户(高级搜索)）
export function AdvancedSearch (data) {
	return apiResquest({
		url:'user/info/search',
		method:'post',
		data: data,
	})
}
//50积分解锁查看
export function fiveView (data) {
	return apiResquest({
		url:'userLook/lookUser_2',
		method:'post',
		data: data,
	})
}

// 充值购买盲盒
export function RechargePurchase (data) {
	return apiResquest({
		url:'userLook/lookRecrde',
		method:'post',
		data: data
	})
}

// 订单成功接口
export function OrderSucceeded (data) {
	return apiResquest({
		url:'/api/userinfo/ok',
		method:'post',
		data: data,
	})
}
// 查询分享的人数和提现的奖励
export function QuerySharing (data) {
	return apiResquest({
		url:'user/shareStat',
		method:'post',
		data: data
	})
}
// 分享
export function share (data) {
	return apiResquest({
		url:'user/shareStat',
		method:'post',
		data: data
	})
}

// 分享二维码
export function QRCode (data) {
	return apiResquest({
		url:'user/inviteQrCode',
		method:'post',
		data: data,
	})
}

// 分享邀请统计
export function shareInviteList (data) {
	return apiResquest({
		url:'user/statDayUserInvite',
		method:'post',
		data: data,
	})
}

// 撤回发布的信息
export function Withdrawal (data) {
	return apiResquest({
		url:'user/info/modify',
		method:'post',
		data: data
	})
}

// 重新发布我们的个人信息
export function Republish (data) {
	return apiResquest({
		url:'user/info/modify',
		method:'post',
		data: data
	})
}


// 发起举报
 export function report (data) {
	 return apiResquest({
		 url:'complain/complain',
		 method:'post',
		 data: data
	 })
 }
 // 提现
 export function CashWithdrawal (data) {
	 return apiResquest({
		 url:'/api/userinfo/Withdrawals',
		 method:'post',
		 data: data,
	 })
 }
 
 // 支付成功
 export function succese (data) {
	 return apiResquest({
		 url:'/api/userinfo/ok',
		 method:'post',
		 data: data
	 })
 }
 
 // 确定提现积分
 export function intarl (data) {
	 return apiResquest({
		 url:'/api/userinfo/tiok',
		 method:'post',
		 data: data
	 })
 }
 
 // 用户协议
 export function yonghui () {
	 return apiResquest({
		 url:'/api/userinfo/selectsysNotice',
		 method:'get'
	 })
 }
 //获取提现规则
 export function tixianguizhe (){
	 return apiResquest({
		 url:'/api/userinfo/selectsysGuizhe',
		 method:'get'
	 })
 }
 //领红包封面
 export const getRedPack  = () => {
     return apiResquest({
         url: 'redPack/redPackGet',
         method: 'POST'
     })
 }
 //埋点
 export const addStat  = (data) => {
     return apiResquest({
         url: 'eventTrack/save',
         method: 'POST',
		 data: data
     })
 }
 //首页缘分交友列表
 export const recommendList  = (data) => {
     return apiResquest({
         url: '/user/recommendUserList',
         method: 'POST',
 		 data: data
     })
 }
 //高级搜索列表
 export const searchList  = (data) => {
     return apiResquest({
         url: '/user/info/searchUserList',
         method: 'POST',
 		 data: data
     })
 }
 //实名认证
 export const realNameAuth  = (data) => {
     return apiResquest({
         url: '/security/realNameAuth',
         method: 'POST',
 		 data: data
     })
 }
 //实名认证信息查询
 export const realNameInfo  = (data) => {
     return apiResquest({
         url: '/security/userAuthInfo',
         method: 'POST',
 		 data: data
     })
 }
 
 
 // 用户协议：http://127.0.0.1:8096/mixun/api//common/userAgreement.htm
 // 提现协议：http://127.0.0.1:8096/mixun/api//common/withdrawAgreement.htm

// 实名核验能力只读查询；未知/失败由页面保持不收集身份信息。
export const authCapabilities = () => apiResquest({
    url: '/security/authCapabilities',
    method: 'POST'
})
