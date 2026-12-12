# PaiAgent 若依业务模块

本模块迁入参考 PaiAgent 的完整业务 Java 源码：工作流、21 种具体节点执行器、DAG 与 LangGraph、模型、ReAct、技能、知识库、记忆、网络与 MCP、多模态、执行快照和变量查询。参考目录保持只读；不会启动原项目独立 Spring Boot、账号/JWT、Redis 会话或自动建表程序。

以后按功能核对页面、接口、Java包、核心类和数据表，进入[功能与代码链路对照](../../文档/项目/PaiAgent智能体编排项目/功能与代码链路对照.md)；迁移修复和检查事实只维护在其中链接的核对记录。

## 工程装配与构建

父 Maven 聚合与 ruoyi-admin 显式依赖本模块，由若依启动入口加载。模块依赖 Java 17 / Boot 4；保留原 Spring AI M5 消息/ChatClient API 和 LangGraph4j jdk8 核心，移除原 Spring AI/ORM starter 自动配置，不引入第二个 Boot 平台。原 langgraph4j-spring-ai 适配包无源码引用，不再携带与旧核心重复的另一版本；两引擎业务实现均保留。模型调用经离线测试发现 M5 OpenAiApi 对 Spring 7 的 HttpHeaders 方法链接不兼容，因此改用 Boot4CompatibleChatModel HTTP 适配承接相同消息、供应商路径、流式和函数回调契约，不调用旧OpenAiApi。

在工作区根执行：

```powershell
mvn -f ruoyi-backend/pom.xml -pl ruoyi-paiagent -am -DskipTests compile
mvn -f ruoyi-backend/pom.xml -pl ruoyi-paiagent -am '-Dtest=com.ruoyi.paiagent.**.*Test' '-Dsurefire.failIfNoSpecifiedTests=false' test
mvn -f ruoyi-backend/pom.xml -pl ruoyi-paiagent -am '-Dtest=PaiAgentModuleIsolationTest' '-Dsurefire.failIfNoSpecifiedTests=false' test
```

业务测试使用内存 Mapper/受控本地 HTTP 响应，不需要原项目数据库和账号。原 Spring Boot 全上下文烟测和独立认证测试由若依装配/身份验证替代；LangGraph 原业务场景改为离线注入测试，保留原断言含义。

`PaiAgentModuleIsolationTest`验证默认关闭及启用后21执行器、双引擎和控制器的装配，使用平台依赖和内存替身，不替代Admin全依赖验证。DashScope SDK携带的`slf4j-simple`已排除，统一使用若依Logback。当前共享工作树的Admin主代码聚合编译已通过；完整测试、实际运行及业务验收继续按记录的真实范围判断。功能、修复、证据与源码对应见[代码迁移核对记录](../../文档/项目/PaiAgent智能体编排项目/代码迁移核对记录.md)。

## 配置与数据库脚本

`application-paiagent.yml` 默认 `paiagent.enabled=false`，不连接模型、不执行 SQL、不启动 MCP。开启前必须核实已有业务 MySQL 目标及平台授权，不能因为模块独立而新建或复制共享基础服务。模块 MyBatis-Plus 使用独立 SqlSessionFactory，沿用平台 dynamicDataSource，mapper namespace 和表前缀隔离；Bean 显式命名避免相邻业务冲突。

新目标 schema 使用 `src/main/resources/db/paiagent/schema.sql`，表均为 `paiagent_` 前缀，包含节点定义种子。该文件已移除建库与选库语句。它包含完整新表结构，**不要再叠加执行两份历史 ALTER/快照增量脚本**；历史增量随源码迁入仅供核对老版本结构。已有数据迁移应先核实旧结构、ID、JSON、媒体与凭据映射，再单独制定增量，不执行原项目建库脚本。本次未执行任何脚本。

模型表使用 `secret_ref`，不保存明文 `api_key`。工作流增加 `owner_id` 关联若依用户；新建写入当前用户，普通用户列表与ID访问限本人，管理员按平台规则管理。模型/知识库/MCP为本模块共享资源，由对应 edit 权限维护、query/list 权限读取，运行时资源服务再次检查对应查询权限；它们不是跨项目共享表。

模型配置只接受平台 `ai.paiagent.*` 托管用途，服务端核实 `projectCode=paiagent`；`apiKey` 仅作为不持久化、不序列化的运行态字段。流程保存拒绝内嵌明文密钥。MCP预设使用 `secretRef`；自定义环境凭据使用 `${secret:ai.paiagent.xxx}`，只在进程启动前解析。MCP需额外开启 `paiagent.mcp.enabled` 并设置管理员批准的 `paiagent.mcp.allowed-commands`，默认均禁用。

对象存储配置位于 `paiagent.minio.*`，使用环境变量提供当前批准存储连接，没有原 minioadmin 默认凭据。模型生成与上传会产生真实副作用，须在对应环境范围内运行。网页和生成资源读取增加公网 DNS 校验、禁重定向、超时及大小上限；不挂载原无归属 `/audio/**` 文件目录，原TTS本身已使用对象存储输出。

## 接口与若依权限

所有业务端点保留原后缀并统一前缀 `/paiagent`，响应保留 `{code,message,data}` 以保持原业务字段兼容：

| 路径 | 用途 | 权限前缀 |
|---|---|---|
| `/paiagent/workflows` | 流程增删改查、执行、最新记录、快照、变量与DAG续跑 | `paiagent:workflow:list/query/add/edit/remove/run/resume` |
| `/paiagent/llm-config` | 模型配置与默认配置 | `paiagent:model:list/query/edit` |
| `/paiagent/knowledge-bases` | 文本导入、切片、索引与检索 | `paiagent:knowledge:list/query/edit` |
| `/paiagent/mcp-tools` | MCP配置、预设和测试 | `paiagent:mcp:list/query/edit/test` |
| `/paiagent/node-types`、`/paiagent/skills` | 节点定义和技能摘要/正文/引用 | `paiagent:workflow:query`、`paiagent:skill:list/query` |
| `/paiagent/media/images` | 参考图上传 | `paiagent:media:upload` |

流执行入口改为 `POST /paiagent/workflows/{id}/execute/stream`，JSON `{ "inputData": "..." }`，使用若依 Authorization 请求头；不会把 token 或提示词拼进URL。SSE使用有界线程池并传递安全上下文；关闭连接仍不等于取消原执行。身份由若依提供，没有 `/paiagent/auth` 登录入口。

## 原能力边界与待逐项核对内容

本次是全代码迁入和若依适配，不以此声明真实模型或全部业务验收通过。原已知缺口继续保留为待核对项：记忆仍为进程内算法（已按用户隔离，重启不持久）；LangGraph静态边/首入口出口及DAG专用续跑仍按原实现；执行未冻结流程版本，续跑仍有副作用重复风险；原知识检索为Java内计算，索引外部调用仍须后续可靠性核对；没有新增循环、子工作流、调度、协作或市场能力。

原业务源码、技能参考文件、ORM XML、SQL与业务测试均迁入对应目录。独立启动类、AuthController/AuthService/JWT/刷新令牌拦截器与默认账号配置由若依替代；自动SchemaMigrationRunner和ConfigValidationRunner由显式配置/手动脚本核对替代；静态文件目录不对外发布。来源仍可在工作区只读参考项目逐文件追溯，没有删除来源文件。

本次未启动真实服务、查询或写入业务数据库、创建存储桶、调用付费模型、运行外部MCP进程、部署或执行Git写入。源码许可仍需按原项目缺失LICENSE事实核实，迁入不代表已具备公开分发许可。

迁移测试适配说明：原视频测试没有设置mockConfig.provider、对非spy执行器使用doReturn、共用的input字段未初始化，而且旧进度断言只有3事件，已落后于源码的提交前/已提交/轮询/完成/转存步骤。迁入测试修正这些fixture，并按当前完整事件序列断言；生产轮询仍保留5秒等待，测试仅通过受保护等待方法替换时间，不跳过60次轮询或错误/结果判断。
