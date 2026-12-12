import cache from '@/utils/cache'
import { config } from '@/utils/config.js'
const state = {
  quesItems: {},
  quesIndex: 0,
  delQuesIndex: 0,
  latitude: uni.getStorageSync('latitude') || 0,
  longitude: uni.getStorageSync('longitude') || 0,
  isAgreeAddr: uni.getStorageSync('isAgreeAddr'),
  addrLoading: 0,
  hideTabBar: uni.getStorageSync('hideTabBar') || 0,
  isUpload: 0,
  isDark: uni.getStorageSync('isDark') || 0,//是否暗风格
  openYouthModule: config.openYouthModule,//打包是否显示青少年
  isTeenageMode: uni.getStorageSync('isTeenageMode') || 0,//是否青少年模式
  teenageCode: uni.getStorageSync('teenageCode') || '',//青少年模式密码
  initialized: uni.getStorageSync('initialized') || 0,//是否实名
  circleList: cache.local.get('circleList') || []
}

const mutations = {
	UPDATE_CIRCLE_LIST: (state,n) => {
		state.circleList = Object.assign([],n)
		state.circleList.sort((a,b) => b.count - a.count)

		cache.local.set('circleList', state.circleList);
	},
	UPDATE_QUES_ITEM: (state,item) => {
		state.quesItems = Object.assign({},item)
	},
	UPDATE_QUES_INDEX: (state,n) => {
		state.quesIndex = n
	},
	UPDATE_DEL_QUES_INDEX: (state,n) => {
		state.delQuesIndex = n
	},
	CLEAR_QUES: (state) => {
		state.quesIndex = 0
		state.delQuesIndex = 0
		state.quesItems = {}
	},
	UPDATE_INITIALIZED: (state, n) => {
	  state.initialized = n
	},
	UPDATE_IS_DARK: (state,n) => {
		state.isDark = n
		uni.setStorageSync('isDark',n)
	},
	UPDATE_IS_TEENAGEMODE: (state,n) => {
		state.isTeenageMode = n
		uni.setStorageSync('isTeenageMode',n)
	},
	UPDATE_TEENAGECODE: (state,n) => {
		state.teenageCode = n
		uni.setStorageSync('teenageCode',n)
	},
	UPDATE_IS_UPLOAD: (state,n) => {
		state.isUpload = n
	},
	UPDATE_HIDETABBAR: (state,n) => {
		state.hideTabBar = n
		uni.setStorageSync('hideTabBar',n)
	},
	UPDATE_ADDRLOADING: (state,n) => {
		state.addrLoading = n
	},
	UPDATE_LATANDLOG: (state,data) => {
		state.latitude = data.latitude
		state.longitude = data.longitude
		state.isAgreeAddr = data.isagree
		uni.setStorageSync('latitude',data.latitude)
		uni.setStorageSync('longitude',data.longitude)
		uni.setStorageSync('isAgreeAddr',data.isagree)
	}
}

const actions = {
	updateCircleList({ commit }, item){
		commit('UPDATE_CIRCLE_LIST', item)
	},
	updateQuesItem({ commit }, item){
		commit('UPDATE_QUES_ITEM', item)
	},
	updateQuesIndex({ commit }, n){
		commit('UPDATE_QUES_INDEX', n)
	},
	updateDelQuesIndex({ commit }, n){
		commit('UPDATE_DEL_QUES_INDEX', n)
	},
	clearQues({ commit }){
		commit('CLEAR_QUES')
	},
	updateInitialized({ commit }, n){
		commit('UPDATE_INITIALIZED', n)
	},
	updateIsDark({ commit }, n){
		commit('UPDATE_IS_DARK', n)
	},
	updateIsTeenageMode({ commit }, n){
		commit('UPDATE_IS_TEENAGEMODE', n)
	},
	updateTeenageCode({ commit }, n){
		commit('UPDATE_TEENAGECODE', n)
	},
	updateIsUpload({ commit }, n){
		commit('UPDATE_IS_UPLOAD', n)
	},
	updateHideTabbar({ commit }, n){
		commit('UPDATE_HIDETABBAR', n)
	},
	updateAddrLoading({ commit }, n){
		commit('UPDATE_ADDRLOADING', n)
	},
	updateLatAndLog({ commit }, data){
		commit('UPDATE_LATANDLOG', data)
	}
}

export default {
  namespaced: true,
  state,
  mutations,
  actions
}
