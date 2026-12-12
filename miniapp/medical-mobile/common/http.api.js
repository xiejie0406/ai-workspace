import request, { unavailable, clearSession } from './request.js'
// 此处第二个参数vm，就是我们在页面使用的this，你可以通过vm获取vuex等操作，更多内容详见uView对拦截器的介绍部分：
// https://uviewui.com/js/http.html#%E4%BD%95%E8%B0%93%E8%AF%B7%E6%B1%82%E6%8B%A6%E6%88%AA%EF%BC%9F
const install = (Vue, vm) => {
	let api = {}
	api.getCaptcha = () => request({ url: '/captchaImage', auth: false })
	api.removeMedicalExpense = params => vm.$u.delete('/medical-expense/removeMedicalExpense/' + encodeURIComponent(params.id))
	// 查询全部分类
	api.getCategory = params => vm.$u.get('/admin/system/sysCategory/findAll', params)
	// 查询全部文章
	api.getArticle = params => vm.$u.get('/admin/article/' + params.page + '/' + params.limit)

	api.getDoctorIds = params => vm.$u.get('/doctor-schedule/getAll', params)
	api.getDoctor = params => vm.$u.post('/admin/doctor/getDoctor', params)
	// 获得值班医生
	api.getDoctorSchedule = params => vm.$u.get('/admin/doctor/getDoctorSchedule', params)
	// 获取医生信息
	api.getDoctorInfo = params => vm.$u.get('/admin/doctor/findInfo/' + encodeURIComponent(params))

	//获取体检预约信息
	// 取消体检
	api.CancelAppointment = params => vm.$u.post('/appointment/update', params)
	// 删除体检
	api.DeleteByIdAppointment = params => vm.$u.delete('/appointment/removeById/' + params.id)
	//   hpv
	// 分类+详情
	api.getHpvCategory = params => vm.$u.get('/hpv-category/getAll')
	api.getHpv = params => vm.$u.get('/hpv/getAll')

	// 获取科室信息
	api.getDeptData = params => vm.$u.get('/admin/dept/all')
	// 获取科室详细信息
	api.getDeptdetail = params => vm.$u.get('/admin/Deptdetail/All', params)
	//
	// 根据id获取科室信息
	api.getDeptInfoById = params => vm.$u.get('/admin/Deptdetail/findById/' + params)
	api.getVideo = params => vm.$u.get('/system/sysMovie/findAll')
	// 体检预约
	api.addAppointment = params => vm.$u.post('/appointment/add', params)
	//获取预约信息
	api.getAppointment_info = params => vm.$u.get('/admin/appointment/getAll/' + params.id + '/' + params.index)
	// 挂号预约
	api.addGuaHaoAppointment = params => vm.$u.post('/admin/appointment/addAppointment', params)
	// 取消挂号
	api.CancelGuaHao = params => vm.$u.post('/admin/appointment/update', params)
	// 删除挂号
	api.DeleteByIdGuaHao = params => vm.$u.delete('/admin/appointment/removeById/' + params.id)

	// 添加hpv
	api.addHpvApp = params => vm.$u.post('/admin/appointment/add', params)
	// 查询全部hpv
	api.getHpv_info = params => vm.$u.get('/admin/appointment/getHpvinfo')
	api.HpvCancel = params => vm.$u.post('/admin/appointment/update', params)
	// 添加核酸检测
	api.addNucleic = params => vm.$u.post('/nucleic/add', params)
	api.getNucleic = params => vm.$u.get('/nucleic/getAll')
	api.NuataCancel = params => vm.$u.post('/nucleic/update', params)
	api.delete = params => vm.$u.delete('/nucleic/removeById/' + params.id)
	// 添加新冠预约
	api.addXinguan = params => vm.$u.post('/xinguan/add', params)
	api.getXinguan = params => vm.$u.get('/xinguan/getAll')
	api.xinguanCancel = params => vm.$u.post('/xinguan/update', params)

	// 查询优惠券
	api.getCoupon = params => vm.$u.get('/voucher/getAll')
	api.getByUser = params => vm.$u.get('/voucher/getByUser')

	// 查询文章详情
	api.getByArticleId = params => vm.$u.get('/article-detail/getByArticleId/' + params.id)
	// 抢券请求
	api.buyCoupon = params => vm.$u.post('/voucher-order/buyCoupon/' + params.id)




	// 注册
	api.userRegister = params => request({ url: '/register', method: 'POST', data: params, auth: false })
	// 登陆
	api.userLogin = params => request({ url: '/login', method: 'POST', data: params, auth: false })
	api.Logintest = () => unavailable('测试管理员登录已停用，请使用本人账号登录')

	// 发送验证码
	api.sendCode = () => unavailable('短信验证码尚未接入，请使用若依账号密码登录')
	// 用户信息
	api.getInfo = () => vm.$u.get('/me')
	// 退出
	api.userLogout = () => request({ url: '/logout', method: 'POST' }).finally(clearSession)







	//获取医疗费用信息vm.$u.get("")
	api.getMedicalExpense = () => vm.$u.get("/medical-expense/findAll")

	//获取看诊记录
	api.getMedicalScord = () => vm.$u.get("/appointment/findAll")
	//获取体检套餐
	api.getPhysicalExamination = () => vm.$u.get("/physicalexamination/findAll")

	api.getPhysicalExaminationById = params => vm.$u.get("/physicalexamination/findById/" + params.id)

	//获取体检预约信息
	api.getAppointment = () => vm.$u.get('/appointment/findAll')
	//获取医疗记录信息
	api.getmedicalRecord = () => vm.$u.get('/medical-record/findAll')

	api.removeMedicalRecord = params => vm.$u.delete("/medical-record/removeMedicalRecord/" + params.id)








	//获取病人信息
	api.getPatientInfo = params => vm.$u.get('/admin/patient/getInfoByUserId')

	//根据id获得病人信息
	api.getPatientInfoById = params => vm.$u.get('/admin/patient/findById/' + params)

	//删除
	api.deletePatientById = params => vm.$u.delete('/admin/patient/removeByIdU/' + params)

	//添加病人
	api.addPatient = params => vm.$u.post('/admin/patient/add', params)
	//添加咨询
	api.addConsultation = params => vm.$u.post('/admin/consultation/add', params)

	//获得住院信息
	api.gethospitalization = params => vm.$u.post('/admin/hospitalization/findInfo')
	api.showCode = params => vm.$u.get("/qr/info/" + params.id)

	


	// 将各个定义的接口名称，统一放进对象挂载到vm.$u.api(因为vm就是this，也即this.$u.api)下
	vm.$u.api = api
}

export default {
	install
}
