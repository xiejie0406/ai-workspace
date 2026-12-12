# 密询小程序工程

业务页面、组件、接口和静态资源来自用户提供的 `mixun-master-front.zip`，运行入口统一到 Vue3 uni-app。状态管理暂用 Vuex4 保留原模块合同；uView1 组件在原位置适配 Vue3 的插件、双向绑定和插槽，尚未改为 Pinia 或另一套组件库。

## 本地配置与构建

1. 在本目录执行 `npm ci --ignore-scripts`，不修改其他小程序工程。
2. 参考 `.env.example` 设置本机开发地址。缺省 HTTP/WS 指向本机 `8096`，H5 开发端口为 `9096`；启动前另核对端口与后端环境。真机测试前须配置设备可达的地址及平台环境。
3. `npm run build:h5` 构建 H5；`npm run build:mp-weixin` 构建微信小程序。统一脚本使用绝对输入目录，保留动态表情等全部静态资源。
4. `npm run dev:h5` 会启动 H5 服务。构建本身不启动后端、初始化数据库或登录账号。

运行 `manifest.json` 未装配原项目的原生插件或支付 SDK，平台 AppID 留空；实际平台联调需配置使用者自己的平台标识。`VITE_MIXUN_MINI_APP_ID` 是业务请求公共参数，不会修改 `manifest.json` 中的微信开发者工具 AppID。

账号登录入口复用服务端已有密询号/密码校验，不生成假令牌。充值使用商品下单后明确确认或取消的模拟支付；提现明确标为模拟、不出款。真实微信/支付宝/Apple 支付不参与当前运行链路。

`VITE_MIXUN_GEO_BASE` 留空时显示“附近位置服务尚未配置”；不会返回虚构城市或房间。原独立位置服务及旧远程图片不在源码包中，配置可访问地址不能替代补齐资源和业务服务。

## 来源与定向检查

- `import-manifest.json` 记录每个源文件的原始/目标 SHA256、去向与转换或排除理由；目录单独记录。
- `platform-reference/nativeplugins` 保存原 App 平台参考资源，未装配进微信或当前 App 构建；`platform-reference/historical` 保留原工程副稿，不作为第二套运行业务。
- `npm run check:import` 只读核对来源覆盖及当前目标哈希，不改写清单。
- `npm run test:contracts` 离线核对聊天确认/拒绝、投递去重、模拟支付确认/取消及 Vue3 双向绑定合同，不访问账号或业务环境。
- `python scripts/verify-assets.py h5` 和 `python scripts/verify-assets.py mp-weixin` 回读构建产物的全部静态文件并测量实际体积。编译成功不能替代微信包体检查、开发者工具测试或业务验收。

`import-source.py`、`adapt-source.py` 等是一次性迁移工具，不用于日常启动。只在明确源码改动及审查后主动执行 `npm run refresh:import` 更新转换后哈希；不能先刷新清单再把只读核对结果当作改动已正确的证据。

项目需求、迁移决定和实际验收状态由 [密询社交项目文档](../../文档/项目/密询社交项目/) 唯一维护。
