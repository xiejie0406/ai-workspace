import { createStore } from 'vuex'
import app from './modules/app'
import user from './modules/user'
import chatMsg from './modules/chatMsg'
import getters from './getters'
// Vuex4 过渡保留现有业务模块及 mapGetters 合同；尚未迁移 Pinia。
export default createStore({ modules: { app, user, chatMsg }, getters })
