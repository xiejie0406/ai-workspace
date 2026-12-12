"""一次性源包适配。原文通过 import-manifest 的 SHA256 与源 ZIP 定位。"""
from pathlib import Path
import json
import re
import os
import zipfile

root = Path(__file__).resolve().parents[1]
if (root / 'utils/socket-channel.js').exists():
    raise SystemExit('一次性迁移已执行，拒绝覆盖后续兼容修复。当前源码和清单是事实源。')
def read(name): return (root / name).read_text(encoding='utf-8-sig')
def write(name, content): (root / name).write_text(content, encoding='utf-8')
def sources():
    for directory, subdirs, filenames in os.walk(root):
        subdirs[:] = [name for name in subdirs if name not in {'node_modules', 'dist', '.git'}]
        for filename in filenames:
            yield Path(directory) / filename

# 所有旧业务代码均使用同一运行时；历史副稿和插件配置同样不保留原远程默认值。
for path in sources():
    if any(part in {'node_modules', 'dist'} for part in path.parts): continue
    if not path.is_file() or path.suffix not in {'.js', '.vue', '.json', '.md', '.html'} or path.name in {'import-manifest.json', 'package-lock.json'}:
        continue
    try: s = path.read_text(encoding='utf-8-sig')
    except UnicodeDecodeError: continue
    original = s
    s = re.sub(r'https?://(?:api-test\.yxrl\.cc|api\.yxrl\.cc)(?:/v1/api/|/prod-api/api/|/prod-api/)?', 'http://127.0.0.1:8096/mixun/api/', s)
    # 原 AppID 是账号绑定标识，不能让迁入工程误用原账号。
    s = re.sub(r'(?<=[\'\"])wx[a-zA-Z0-9]{16}(?=[\'\"])', '', s)
    s = re.sub(r'(?<=[\'\"])tt[a-zA-Z0-9]{16,}(?=[\'\"])', '', s)
    # 只保留外部资源路径意图，当前默认访问本地占位资源入口。
    if path.suffix in {'.vue', '.js'} and 'platform-reference' not in path.parts:
        s = re.sub(r'https?://(?:[a-zA-Z0-9.-]*yxrl\.cc|[a-zA-Z0-9.-]*aliyuncs\.com|[a-zA-Z0-9.-]*mixun[a-zA-Z0-9.-]*)(?=/|[\'\"\s])', 'http://127.0.0.1:8096/mixun/resources', s)
    if s != original: path.write_text(s, encoding='utf-8')

write('utils/config.js', '''import { runtime } from './runtime.js'
const config = { baseUrl: runtime.apiBase, successCode: 0, successUploadCode: 200, unauthorized: 401, openYouthModule: 0 }
const getParams = () => {
  let params = {}
  try { params = JSON.parse(uni.getStorageSync('comparams') || '{}') } catch (_) { /* 旧缓存不可读时使用安全缺省 */ }
  params.platType = 1
  params.miniAppId = runtime.miniAppId
  // #ifdef APP-PLUS
  params.platType = 4
  // #endif
  return params
}
export { config, getParams }
''')
for name in ['utils/jsencrypt.js', 'utils/chatencrypt.js']:
    write(name, '''// 目标本地服务使用明文 JSON 合同；不再携带原固定 AES 协议密钥。
// 导出名称保留以兼容既有页面调用，传输安全由部署后的 HTTPS/WSS 负责。
export const aesEncrypt = value => String(value ?? '')
export const aesDecrypt = value => String(value ?? '')
''')
s = read('utils/requests.js').replace("import { aesEncrypt } from '@/utils/jsencrypt.js';", '')
s = s.replace("aesEncrypt(JSON.stringify(args))", 'JSON.stringify(args)')
s = s.replace("headerData['X-App-Token'] = uni.getStorageSync('token')", "headerData['X-App-Token'] = uni.getStorageSync('token')\n        headerData.Authorization = 'Bearer ' + uni.getStorageSync('token')")
s = s.replace('res.data.code !== config.successCode', '![config.successCode, 200].includes(res.data.code)')
write('utils/requests.js', s)
for name in ['utils/request.js', 'common/net.js']:
    s = read(name)
    s = "import { runtime } from '@/utils/runtime.js'\n" + re.sub(r"(?:const baseUrl|export const api)\s*=\s*['\"][^'\"]*['\"]", lambda m: ('export const api' if m.group().startswith('export') else 'const baseUrl') + ' = runtime.apiBase', s)
    write(name, s)
s = read('utils/ws.js')
s = "import { runtime } from './runtime.js'\n" + re.sub(r"url:\s*['\"]ws[s]?://[^'\"]+['\"]", 'url: runtime.socketUrl', s)
s = s.replace("'content-type': 'application/json'", "'content-type': 'application/json',\n            Authorization: 'Bearer ' + (uni.getStorageSync('token') || ''),\n            'X-App-Token': uni.getStorageSync('token') || ''")
s = s.replace("fail(err) {\n\t\t\treadyState = 0\n\t\t\tconsole.log(res)", "fail(err) {\n\t\t\treadyState = 0\n\t\t\tconsole.log(err)")
write('utils/ws.js', s)

# 保留商品选择、会员规则、订单和钱包页面；仅替换真实资金通道。
with zipfile.ZipFile(r'D:\mixun\mixun-master-front.zip') as archive:
    s = archive.read('mixun-master/components/recharge/pay.vue').decode('utf-8-sig')
rules_start = s.index('\t\t\t<view class="mb40">')
rules = s[rules_start:s.index('</template>', rules_start)]
style = s[s.index('<style'):]
template = '''<template>
  <view class="pr30 pl30 pb30" :class="{dark:isDark == 1}">
    <scroll-view scroll-y style="height:calc(100vh - 80rpx);width:100%">
      <view class="mt30 fs30 fwb">充值积分（模拟）</view>
      <view class="mt20">仅用于演示与测试，不扣款、不转账。</view>
      <view class="rowic warp goodBox">
        <view v-for="(item,index) in rechargeList" :key="item.productId" class="goodItem" :class="rechargeListIndex===index?'active':'noActive'" @click="changeProduct(item,index)">
          <view>{{item.productName}}</view><view>{{item.productPrice/100}}元（模拟）</view>
        </view>
      </view>
      <u-button class="mt40" :loading="loading" :disabled="loading || !activeProduct.productId" @click="recharge">创建模拟订单</u-button>
'''+rules+'''</template>
'''
script = '''<script>
import { mapGetters } from 'vuex'
import { getProductList, createOrder } from '@/api/recharge.js'
import { completeMockPayment } from '@/utils/mock-payment.js'
export default {
  data: () => ({ rechargeList: [], rechargeListIndex: 0, activeProduct: {}, loading: false }),
  computed: { ...mapGetters(['isDark']) },
  created() { this.getProducts() },
  methods: {
    async getProducts() {
      try {
        const response = await getProductList()
        this.rechargeList = response.data.productInfos || response.data.rows || (Array.isArray(response.data) ? response.data : [])
        this.activeProduct = this.rechargeList[0] || {}
      } catch (_) { /* 请求层显示真实失败，不能伪造商品 */ }
    },
    changeProduct(item, index) { this.rechargeListIndex = index; this.activeProduct = item },
    toVipPrivacy() { uni.navigateTo({ url: '/pagesOnw/home/vipservice' }) },
    async recharge() {
      if (this.loading || !this.activeProduct.productId) return
      this.loading = true
      try {
        const response = await createOrder({ paySource: 'userCenter', rechargeChannel: 'MOCK', rechargeOsType: 1, rechargeProductId: this.activeProduct.productId })
        await completeMockPayment(response.data.orderId)
      } catch (error) {
        uni.showToast({ title: error.message || error.msg || '模拟支付未完成', icon: 'none' })
      } finally { this.loading = false }
    }
  }
}
</script>
'''
write('components/recharge/pay.vue', template+script+style)

# manifest 保留多平台结构，但不装配来源原生 SDK 或原账号。
manifest = read('manifest.json')
manifest = re.sub(r'/\*.*?\*/', '', manifest, flags=re.S)
manifest = re.sub(r'(?m)^\s*//.*$', '', manifest)
manifest = re.sub(r'([}\],])\s*//[^\n]*', r'\1', manifest)
data = json.loads(manifest)
data['appid'] = ''
data['vueVersion'] = '3'
data['name'] = '密询本地迁移'
app = data.get('app-plus', {})
app['nativePlugins'] = {}
app.get('modules', {}).pop('Payment', None)
app.get('distribute', {})['sdkConfigs'] = {}
for name in ['mp-weixin', 'mp-toutiao', 'mp-alipay']:
    if name in data: data[name]['appid'] = ''
data['mp-weixin']['optimization'] = {'subPackages': True}
data['mp-weixin']['setting']['ignoreDevUnusedFiles'] = True
write('manifest.json', json.dumps(data, ensure_ascii=False, indent=2))

write('store/index.js', '''import { createStore } from 'vuex'
import app from './modules/app'
import user from './modules/user'
import chatMsg from './modules/chatMsg'
import getters from './getters'
// Vuex4 过渡保留现有业务模块及 mapGetters 合同；尚未迁移 Pinia。
export default createStore({ modules: { app, user, chatMsg }, getters })
''')
write('main.js', '''import { createSSRApp } from 'vue'
import App from './App.vue'
import store from './store'
import uView from './uview-ui'
import tools from './common/tools.js'
import net from './common/net.js'
import { runtime } from './utils/runtime.js'
import { aesEncrypt, aesDecrypt } from './utils/jsencrypt.js'
import { fromGlyph, fromCode } from './utils/emoji/index.js'
import emojiData from './utils/emoji/emojiData.json'
export function createApp() {
  const app = createSSRApp(App)
  app.use(store)
  app.use(uView)
  Object.assign(app.config.globalProperties, { $tools: tools, net, $upload: runtime.uploadUrl, $aesEncrypt: aesEncrypt, $aesDecrypt: aesDecrypt, $fromGlyph: fromGlyph, $fromCode: fromCode, $emojiData: emojiData })
  return { app }
}
''')

# Vue3 插件入口，保留 uView1 的原方法和组件，而非删除功能。
s = read('uview-ui/index.js')
start = s.index('const install = Vue => {')
end = s.index('\nexport default', start)
s = s[:start]+'''const install = app => {
  app.mixin(mixin)
  app.config.globalProperties.$u = $u
  // Vue3 响应式对象直接赋值即可。兼容原组件内部调用，后续逐组件原位替换。
  app.config.globalProperties.$set = (target, key, value) => { target[key] = value; return value }
  app.config.globalProperties.$delete = (target, key) => { delete target[key] }
}
'''+s[end:]
write('uview-ui/index.js', s)

# CommonJS 源码转 ESM；Vue3 生命周期名称改变，不改变原业务清理逻辑。
for path in sources():
    if any(part in {'node_modules', 'dist'} for part in path.parts): continue
    if not path.is_file() or path.suffix not in {'.js', '.vue'} or 'platform-reference' in path.parts: continue
    s = path.read_text(encoding='utf-8-sig')
    original = s
    if 'module.exports =' in s: s = s.replace('module.exports =', 'export default')
    s = re.sub(r'\bbeforeDestroy\s*\(', 'beforeUnmount(', s)
    s = re.sub(r'\bdestroyed\s*\(', 'unmounted(', s)
    # Vue3 的 v-for template 必须持有 key，不把 key 留在首个子元素。
    s = re.sub(r'(<template\s+v-for="[^"\n]+")>\s*(<[^>]+?)\s+:key=([\'\"])(.*?)\3', r'\1 :key=\3\4\3>\n\2', s)
    if s != original: path.write_text(s, encoding='utf-8')

print('adapted local endpoints, mock payment, Vue3 entry and Vuex4 transition; build verification remains required')
