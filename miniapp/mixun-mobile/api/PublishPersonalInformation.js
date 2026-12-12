import request from '../utils/request.js'
// 发布个人信息
export function PublishPersonalInformation (data) {
		return request({
			url:'/api/userinfo/add',
			method:'post',
			data: data,
		})
}

// 择偶

export function MateSelection (data) {
	return request({
		url:'/api/userinfo/addCondition',
		method:'post',
		data:data,
	})
}

// 查询我的
export function QueryMyInformation (data) {
	return request({
		url:'/api/userinfo/selectSelf',
		method:'post',
		data: data,
	})
}

// 消息列表
export function NewsList (data) {
	return request({
		url:'/api/userinfo/selectselefjubao',
		method:'post',
		data: data,
	})
}

// 查询已经添加的条件
export function ConditionsHaveBeenAdded (data) {
	return request({
		url:'/api/userinfo/selectCondition',
		method:'post',
		data: data,
	})
}

// 签到领积分
export function integral (data) {
	return request({
		url:'/api/userinfo/addPoints',
		method:'post',
		data: data,
	})
}

// 查询被查看的次数
export function Viewed (data) {
	return request({
		url:'/api/userinfo/BuyNumber',
		method:'post',
		data: data
	})
}

// 查询自己已购买的信息
export function PurchasedInformation (data) {
	return request({
		url:'/api/userinfo/selectBuy',
		method:'post',
		data: data,
	})
}

// 两元随机匹配有缘人
export function RandomMatching (data) {
	return request({
		url:'/api/userinfo/selectrandom',
		method:'post',
		data: data
	})
}

// 5元高级搜索
export function AdvancedSearch (data) {
	return request({
		url:'/api/userinfo/selectAll',
		method:'post',
		data: data,
	})
}

// 充值购买盲盒
export function RechargePurchase (data) {
	return request({
		url:'/api/userinfo/recharge',
		method:'post',
		data: data
	})
}

// 订单成功接口
export function OrderSucceeded (data) {
	return request({
		url:'/api/userinfo/ok',
		method:'post',
		data: data,
	})
}
// 查询分享的人数和提现的奖励
export function QuerySharing (data) {
	return request({
		url:'/api/userinfo/selectPersonAndPoints',
		method:'post',
		data: data
	})
}
// 分享
export function share (data) {
	return request({
		url:'/api/userinfo/share',
		method:'post',
		data: data
	})
}

// 分享二维码
export function QRCode (data) {
	return request({
		url:'/api/userinfo/getTuiQuery',
		method:'post',
		data: data,
	})
}

// 撤回发布的信息
export function Withdrawal (data) {
	return request({
		url:'/api/userinfo/updateSelf',
		method:'post',
		data: data
	})
}

// 重新发布我们的个人信息
export function Republish () {
	return request({
		url:'/api/userinfo/aginSelf',
		method:'post',
	})
}


// 发起举报
 export function report (data) {
	 return request({
		 url:'/api/userinfo/jubao',
		 method:'post',
		 data: data
	 })
 }
 // 提现
 export function CashWithdrawal (data) {
	 return request({
		 url:'/api/userinfo/Withdrawals',
		 method:'post',
		 data: data,
	 })
 }
 
 // 支付成功
 export function succese (data) {
	 return request({
		 url:'/api/userinfo/ok',
		 method:'post',
		 data: data
	 })
 }
 
 // 确定提现积分
 export function intarl (data) {
	 return request({
		 url:'/api/userinfo/tiok',
		 method:'post',
		 data: data
	 })
 }
 
 // 用户协议
 export function yonghui () {
	 return request({
		 url:'/api/userinfo/selectsysNotice',
		 method:'get'
	 })
 }
 //获取提现规则
 export function tixianguizhe (){
	 return request({
		 url:'/api/userinfo/selectsysGuizhe',
		 method:'get'
	 })
 }
