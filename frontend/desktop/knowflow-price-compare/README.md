# KnowFlow 比价桌面代理

保留原 Electron、Chrome/Edge CDP、1688/淘宝搜索解析和本地IPC代码，作为若依 KnowFlow 的配套工具；不复用Aden安装目录或用户浏览器默认资料目录。

默认只打开桌面界面，不开启HTTP控制服务。要让若依访问本地代理，需显式设置 `PRICE_AGENT_ENABLED=true`、`PRICE_AGENT_TOKEN`（至少16字符）并在后端配置相同token。`PRICE_AGENT_PORT` 默认17388，服务仅监听127.0.0.1，`/api/health` 和 `/api/compare` 都要求 `X-Agent-Token`。没有默认共享token。

网页直连时允许来源由 `KNOWFLOW_WEB_ORIGIN` 配置，默认 `http://127.0.0.1:5173`。若依服务端调用不依赖浏览器CORS。`PRICE_CDP_PORT`、`PRICE_BROWSER`、`PRICE_BROWSER_PATH`、`PRICE_BROWSER_PROFILE` 保留原配置用途。

在本目录按锁文件准备依赖后，`npm run dev` 启动、`npm run pack:win` 构建；本轮只迁入源码并进行离线检查，未启动浏览器采集、未打包安装。原批处理入口保留，但首次调用应先核对上述配置；不假设 `dist-app` 已存在。原版本可从来源参考目录追溯。

验证命令：`node --test tests/local-server.test.cjs`，使用伪造服务验证认证拒绝及协议，不连接电商页面或若依数据库。真实采集需要明确任务和人工处理登录等实际前提，后续单独核对。
