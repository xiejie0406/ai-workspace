import { logout } from '@/api/login.js'
import { getToken, setToken, removeToken } from '@/utils/auth'
const state = {
  regflag: 0,
  token: getToken(),
  name: '',
  avatar: '',
  userid:''
}
const mutations = {
	SET_REGFLAG: (state, regflag) => {
	  state.regflag = regflag
	},
	SET_TOKEN: (state, token) => {
	  state.token = token
	},
	SET_NAME: (state, name) => {
	  state.name = name
	},
	SET_USERID: (state, id) => {
	  state.userid = id
	},
	SET_AVATAR: (state, avatar) => {
	  state.avatar = avatar
	}
}
const actions = {
	// 登录信息
	setInfo({ commit }, userInfo) {
	  return new Promise((resolve, reject) => {
	      commit('SET_USERID', userInfo.uid)
	      commit('SET_NAME', userInfo.nickname)
	      commit('SET_AVATAR', userInfo.icon)
	      resolve()
	  })
	},
	setRegFlag({ commit }, token) {
	  return new Promise((resolve, reject) => {
	      commit('SET_REGFLAG', token)
	      resolve()
	  })
	},
	setUserToken({ commit }, token) {
	  return new Promise((resolve, reject) => {
		  
		  setToken(token)
	      commit('SET_TOKEN', token)
	      resolve()
	  })
	},
	// 退出登录
	LogOut({ commit, state }) {
	  return new Promise((resolve, reject) => {
	    logout().then(() => {
	      commit('SET_TOKEN', '')
	      removeToken()
          uni.removeStorageSync('token')
          uni.removeStorageSync('uid')
	      resolve()
	    }).catch(error => {
	      reject(error)
	    })
	  })
	}
}

export default {
  namespaced: true,
  state,
  mutations,
  actions
}
