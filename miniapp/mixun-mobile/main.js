import { createSSRApp } from 'vue'
import App from './App.vue'
import store from './store'
import uView from './uview-ui'
import tools from './common/tools.js'
import net from './common/net.js'
import { runtime, localResource } from './utils/runtime.js'
import { aesEncrypt, aesDecrypt } from './utils/jsencrypt.js'
import { fromGlyph, fromCode } from './utils/emoji/index.js'
import emojiData from './utils/emoji/emojiData.json'
import legacyModel from './utils/legacy-model.js'
export function createApp() {
  const app = createSSRApp(App)
  app.use(store)
  app.use(uView)
  app.mixin(legacyModel)
  app.config.globalProperties.$resource = localResource
  Object.assign(app.config.globalProperties, { $tools: tools, net, $upload: runtime.uploadUrl, $aesEncrypt: aesEncrypt, $aesDecrypt: aesDecrypt, $fromGlyph: fromGlyph, $fromCode: fromCode, $emojiData: emojiData })
  return { app }
}
