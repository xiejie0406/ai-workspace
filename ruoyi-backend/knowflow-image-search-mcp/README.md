# KnowFlow 图片搜索 MCP 配套服务

完整保留来源MCP代码、配置、Maven描述和测试，仍为独立进程。其 Boot3.4.5 / Java21 / Spring AI1.0 不装入若依 Boot4 JVM；由若依业务模块按明确配置连接，不自动启动。

原硬编码图片搜索凭据已替换为 `KNOWFLOW_PEXELS_API_KEY`。服务仅监听本机，端口由 `KNOWFLOW_MCP_PORT` 指定，默认8127；stdio与SSE配置保留。启动或搜索会访问外部服务，需先核对环境和授权；本轮只做构建，不执行原会调用外网的工具测试。

可用 `mvn -f ruoyi-backend/knowflow-image-search-mcp/pom.xml -DskipTests package` 进行独立构建。本工程不加入若依聚合依赖，避免引入第二套Boot。原始版本在 `参考项目/KnowFlow-用户改版/yu-image-search-mcp-server/`，完整合并设计与结果见本项目文档。
