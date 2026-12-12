import Vue from 'vue'
import Vuex from 'vuex'
Vue.use(Vuex)
const store = new Vuex.Store({
	state: {
		quesItems: {},
		quesIndex: 0,
		delQuesIndex: 0,
		latitude: uni.getStorageSync('latitude') || 0,
		longitude: uni.getStorageSync('longitude') || 0,
		isAgreeAddr: uni.getStorageSync('isAgreeAddr'),
		addrLoading: 0
	},
	getters: {
		quesItems: state => {
			return state.quesItems
		},
		quesIndex: state => {
			return state.quesIndex
		},
		delQuesIndex: state => {
			return state.delQuesIndex
		},
		latitude: state => {
			return state.latitude
		},
		longitude: state => {
			return state.longitude
		},
		isAgreeAddr: state => {
			return state.isAgreeAddr
		},
		addrLoading: state => {
			return state.addrLoading
		}
	},
	mutations: {
		updateQuesItem(state,item){
			state.quesItems = Object.assign({},item)
		},
		updateQuesIndex(state,n){
			state.quesIndex = n
		},
		updateDelQuesIndex(state,n){
			state.delQuesIndex = n
		},
		clearQues(state){
			state.quesIndex = 0
			state.delQuesIndex = 0
			state.quesItems = {}
		},
		updateAddrLoading(state,n){
			state.addrLoading = n
		},
		updateLatAndLog(state,data){
			state.latitude = data.latitude
			state.longitude = data.longitude
			state.isAgreeAddr = data.isagree
			uni.setStorageSync('latitude',data.latitude)
			uni.setStorageSync('longitude',data.longitude)
			uni.setStorageSync('isAgreeAddr',data.isagree)
		}
	},
	// actions: {
	// 	updateQuesAction(context,payload){
	// 		context.commit('updateQuesIndex',payload)
	// 	}
	// }
})
export default store