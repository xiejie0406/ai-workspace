# KnowFlow 若依桌面入口

保留原 Electron 桌面壳，网页改为若依管理端。桌面不再启动旧独立 Java 后端，不持有第二套账号和业务状态。原实现及脚本保存在 `参考项目/KnowFlow-用户改版/yu-ai-agent-desktop/`。

通过 `KNOWFLOW_WEB_URL` 或用户数据目录的 `desktop-config.json` 中 `webUrl` 配置若依完整页面地址（默认本机开发地址 `http://127.0.0.1:5173/knowflow/index`，不是环境已就绪的声明）。远端使用HTTPS。页面内使用若依登录及权限；没有携带或硬编码登录token。前端请求以若依自身构建配置为准，壳提供的 `apiBaseUrl` 仅为旧组件兼容元信息。

依赖版本沿用锁文件；`npm run build` 构建桌面壳，`npm run build:frontend` 构建若依管理端。启动前先准备若依服务与菜单授权。旧 `sync:backend` / `sync:frontend` 会明确拒绝，避免误发独立后端。本轮仅迁入与离线检查，未安装、启动或覆盖任何已安装桌面应用。
