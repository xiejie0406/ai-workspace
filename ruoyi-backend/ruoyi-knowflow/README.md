# KnowFlow 若依业务模块

完整范围、来源合并决定及后续步骤见[完整迁移设计](../../文档/项目/KnowFlow企业智能体项目/完整迁移设计.md)，实际完整度与技术结果只在[迁移核对记录](../../文档/项目/KnowFlow企业智能体项目/迁移核对记录.md)维护。用户当前磁盘源码是主干，医疗历史实现和最新版Ollama入口一并保留。

逐模块阅读请从[功能与前后端代码包对照](../../文档/项目/KnowFlow企业智能体项目/功能与代码包对照.md)进入，按页面、API、Controller、Service和SQL定位；其中原型、演示回退和未接后端的页面均单独标明。

本模块继承当前若依Java17/Boot4，使用私有AI兼容包，保留原Spring AI1.0业务API；不启动第二个Boot应用、不覆盖PaiAgent M5。`ai-compat`必须先经过package阶段生成重定位与Spring7 HTTP适配后的JAR，不能只编译它的target/classes替代私有运行包。

在工作区根执行：

```powershell
mvn -f ruoyi-backend/pom.xml -pl ruoyi-knowflow/ai-compat,ruoyi-knowflow -am '-Dsurefire.failIfNoSpecifiedTests=false' package
```

默认业务与副作用关闭，`application-knowflow.yml`由admin可选导入。`KNOWFLOW_ENABLED=true`只表示装配模块，不自动授予数据库、模型或工具调用权限。所有接口使用`/knowflow`及若依`knowflow:access`；工具另需`knowflow:tools:execute`及显式工具开关。

ERP必须通过`knowflow.erp.datasource-key`选择已经核实属于原ERP库的若依注册连接，禁止默认为MASTER；若原库尚未注册，应先在对应环境核对和配置，不能借此新建/克隆数据库。知识库PostgreSQL连接由`KNOWFLOW_POSTGRES_URL/USERNAME/PASSWORD`显式提供；不自动初始化SQL或向量表。

真实模型凭据通过`KNOWFLOW_AI_API_KEY`提供。工具启用使用`KNOWFLOW_TOOLS_ENABLED=true`或JVM属性`-Dknowflow.tools.enabled=true`，仍须若依权限；本轮没有启用。MCP需额外`knowflow.mcp.enabled=true`，可选择`sse-url`和/或`stdio-config`；stdio必须配置`allowed-commands`，其JSON保留原`mcpServers`结构，但环境值只允许`${ENV_NAME}`引用。配置文件的命令/参数由管理员核实，默认不读取、不连接、不启动；子进程不继承平台全部环境凭据。

来源中的模型/数据库集成测试保留并编译，但不会在默认迁移检查中真实运行。默认Surefire仅执行`KnowFlow*MigrationTest`离线边界检查；后续原业务测试应逐项检查前提与副作用后显式选择，不把离线检查当业务验收。业务文档和原SQL在来源与资源映射中可追溯。
