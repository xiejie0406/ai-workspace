# 密询社交业务模块

本模块将密询业务接入当前若依 Java 17 / Spring Boot 4 容器。项目唯一方案与状态见[完整迁移设计](../../文档/项目/密询社交项目/完整迁移设计.md)。模块默认关闭，不启动旧 Netty、Kafka、RabbitMQ、分库分表或真实支付通道。

## 接入范围

- 业务代码使用 `com.ruoyi.mixun`，会员 API 为 `/mixun/api/**`，后台为 `/mixun/admin/**`，聊天为同一 HTTP 容器的 `/mixun/ws`。
- 后台复用若依管理员鉴权、权限、菜单、操作日志与导出。会员令牌与管理员身份分开校验，会员令牌不能访问后台。
- 原平台无运行引用的公共类和已替换传输代码仅作为脱敏源材料保全，不参与编译。来源及转换记录在 [import-manifest.json](import-manifest.json)。
- 关闭状态、映射装配、命名业务连接、模拟支付、提现归属和补偿、密码与令牌、消息投递及 JSON 标识精度有定向技术测试；这些不能替代实际业务验收。

## 业务连接与安全配置

用户本次明确批准将密询业务表迁入当前若依 `ry-vue` 库。迁移和字段审查完成后，可显式选择 `ruoyi` 模式，复用平台已有的 `dynamicDataSource`，不新建连接池或数据库：

```text
MIXUN_ENABLED=true
MIXUN_DATABASE_SOURCE=ruoyi
MIXUN_DATABASE_SCHEMA=ry-vue
```

该模式同时核对平台 `spring.datasource.druid.master.url`、实际默认连接及动态路由的全部目标库名。显式库名、平台配置和实际连接不一致时拒绝启动；它不是通用回退机制。密询表仍保留独立命名客户端和事务管理器，平台事务默认候选不受替换。表/字段执行范围与数据保护见项目[结构分析](../../文档/项目/密询社交项目/证据/数据库迁移/结构分析.json)。

原 `configured` 模式仍为默认，仅接受已经核对的既有 `mixun` 或 `mixun_test` 业务库，不因新授权自动放开其他库。该模式共享已有 MySQL 实例和 Redis 服务，不新建、克隆或初始化数据库。

直接使用标准环境变量：

```text
MIXUN_ENABLED=true
MIXUN_DATABASE_SOURCE=configured
MIXUN_DATABASE_URL=指向已有MySQL实例和既有密询库的JDBC URL
MIXUN_DATABASE_SCHEMA=mixun或mixun_test
MIXUN_DATABASE_USERNAME=已授权的业务账号
MIXUN_DATABASE_PASSWORD=通过运行环境提供的密码
```

也可显式加载 [mixun-connection.example.yml](src/main/resources/mixun-connection.example.yml) 并使用文件中列明的变量。示例没有真实连接或凭据，不自动加载。URL 库名必须与显式库名一致；缺少配置、库名不符或以 `configured` 模式指向平台库均拒绝开启。

若复用已登记的业务连接 Bean，设置 `mixun.database.source=existing`，并注册 `@Bean(name="mixunBusinessDataSource", defaultCandidate=false)`。仍须设置并核对 `mixun.database.schema`。模块的 `mixunDataSource`、`mixunSqlSessionFactory`、`mixunJdbcTemplate` 和 `mixunTransactionManager` 统一绑定该业务连接，排除默认候选，不替换平台默认连接或事务。业务写入使用 `@MixunTransactional`。

Redis 复用平台现有 Standalone 连接参数。原固定 AES/DES 传输密钥不迁入；如确需兼容加密业务资料，数据密钥通过 `MIXUN_DATA_ENCRYPTION_KEY` 提供，未配置时明确失败。账号密码入口只接受有效 BCrypt 密码；无法确认格式的历史密码需要按后续授权重置，不自动改库或放行。

本人信息读取允许空头像，缺资料时明确返回业务失败；未配置图域时保留相对路径。会员 `User.password` 与 `sessionKey` 不参与 Jackson / Fastjson 响应或 `toString` 输出，输入绑定、Java 密码校验及 ORM 持久化仍可使用原字段。

本阶段按用户决定暂缓无环境的供应商能力。短信使用 `mixun.external.sms-enabled=false`；微信、极光登录、极光推送、百度内容审核、抖音、实名认证分别由 `mixun.integrations` 下的 `wechat-enabled`、`jiguang-login-enabled`、`jpush-enabled`、`baidu-audit-enabled`、`tiktok-enabled`、`real-name-enabled` 控制，均默认关闭。源码和入口保留，调用时明确返回未启用，不制造登录、审核、认证或投递成功。供应商开关不是本阶段的启用建议；实际环境、账号、权限和回调需后续单独核对。

密码登录不依赖微信 SDK、百度 SDK、极光 SDK、离线 IP 数据或资料加密密钥。IP 数据缺失时只保留原始 IP，不伪造地点；加密资料缺少密钥时不能加解密。实名认证还拒绝旧的非生产 profile 跳过校验路径，不因此写认证通过或赠送钱包余额。钉钉旧凭据、发送队列和线程已移除，仅记录脱敏本地诊断元数据。用户已要求移除广告：四个旧广告接口只返回“广告功能已移除”；不注入广告供应商、不采集广告设备信息、不写广告事件。广告专属九个类型仅保留非编译来源；其他用户、登录、充值、邀请、公告和共享渠道事件继续保留。

## 模拟资金流程

以下接口均需要当前会员会话，不接受客户端指定他人 UID 或决定金额：

| 接口 | 输入与行为 |
|---|---|
| `POST /mixun/api/wallet/recharge` | 沿用 `rechargeProductId` 商品编号；服务端读取商品并保存快照，固定模拟渠道 `99`，返回字符串 `orderId` 和 `paymentMode=MOCK` |
| `POST /mixun/api/wallet/mock-confirm` | `{orderId}`；校验归属和状态，同事务更新订单、各类余额及流水，按原有效规则更新会员等级和首充/渠道事件，重复确认不重复入账 |
| `POST /mixun/api/wallet/mock-cancel` | `{orderId}`；仅取消本人待确认订单 |
| `POST /mixun/api/wallet/mock-withdraw` | `withdrawRmb` 为正整数元；固定 `99`/`MOCK` 账号，保留成熟收益、余额和待审约束，冻结与流水在同一事务内 |
| `POST /mixun/api/wallet/cancelWithdrawal` | 本人申请编号 `id`；锁定申请和钱包，状态条件更新，只返还一次并追加补偿流水 |
| `POST /mixun/admin/audit/handleWithdraw` | 后台受权审核申请编号，仅模拟渠道 `99` 可处理；无真实转账，历史真实渠道拒绝模拟出款 |

资金余额、订单和提现记录的通用增改删接口拒绝写入；查询与导出继续按后台权限处理。模拟流程不会将用户标成真实实名认证通过，也不会调用支付宝、微信、抖音或苹果支付。原提现认证与其他第三方业务入口保留，未具备真实环境时不能宣称已接通。

## 离线 SQL

- [mixun-local-event.sql](src/main/resources/db/sql/mixun-local-event.sql)：本地持久事件账本，保留渠道事件，不启动 Kafka。
- [mixun-chat-delivery.sql](src/main/resources/db/sql/mixun-chat-delivery.sql)：聊天请求幂等和每接收人可靠投递状态；业务消息仍由原业务消息表保存。
- [mixun-schema-compat.sql](src/main/resources/db/sql/mixun-schema-compat.sql)：基于生产结构和当前实际调用补11缺列及说说分组表；须先逐项检查目标列/表是否存在，不能无预检重复执行，也不以创建未调用模型的空表代替业务实现。

这些脚本不自动执行。历史业务表结构及缺口以项目的结构核对记录为准；须先核对既有业务库、备份和执行授权，不能仅凭源码或脚本存在判断数据库已就绪。

## 检查与来源核对

从工作区运行 `python ruoyi-backend/ruoyi-mixun/verify-import.py`，默认只读核对原始来源和目标 SHA。只有完成实际审查后才使用 `--refresh-reviewed-targets` 刷新目标哈希。`import-sources.py` 在已有清单时拒绝覆盖，避免重跑抹掉当前适配。

常规定向技术检查使用 `mvn -f ruoyi-backend/pom.xml -pl ruoyi-mixun -am test`。本工作区并发构建时，可通过 `-Dmixun.build.directory=<绝对路径>` 隔离本模块产物；默认仍为模块 `target`，不得清理其他业务或共享输出。技术测试使用模拟依赖，不连接真实 MySQL、Redis 或厂商服务；实际联机、页面验收、并发容量和用户接受仍须另行执行。

聊天 H5 默认来源白名单含本机 `localhost`/`127.0.0.1` 的 `9096`、`5173`、`8080`，没有通配来源。其他入口须显式设置 `mixun.websocket.allowed-origins`。JSON 中的身份/业务标识以字符串传输，金额、计数和消息类型保持数值。

新增 HTTP API 跨域和 WebSocket 预检仅允许 `http://localhost:9096`、`http://127.0.0.1:9096`，方法限 GET/POST/OPTIONS，请求头限 Content-Type、X-App-Common、X-App-Token、Authorization。合法预检在会员认证前回应，实际会员 API 仍校验会话。真实 WebSocket GET 继续采用上一段的原握手来源白名单与会员校验。平台后台的原认证/CORS规则未变；平台预检成功不代表后台业务已授权。真实联机记录见[本地跨域联机](../../文档/项目/密询社交项目/证据/后端兼容检查/本地跨域联机.json)。

说说和评论支持用户明确批准的本地直接发布模式：`mixun.content.nearby-publish-mode=LOCAL_DIRECT`。仅 `/mixun/api/nearbyTalk/save`、`saveV3`、`comment` 使用此策略；保留原发布状态和可见性规则，不伪造供应商审核结果，也不修改实名认证或问答审核。默认 `SUPPLIER` 仍要求原供应商审核可用。会员可 POST `nearbyTalk/publishingPolicy` 读取 `mode`、`automaticAudit` 和 `notice`；本地模式成功提示明确为“本地直接发布，未接入内容审核”。

说说可见性统一按当前会员判断：仅本人、粉丝、近三天圈参与、会员等级及精确UID名单，并检查转发原文；旧表 `only_circle=0` 表示未指定圈，不要求加入圈0。权限设置只允许作者且以id和uid单条SQL更新。列表不共享按页码缓存的授权结果。编号列表、搜索、本人/他人主页、喜欢、分组及相关评论/通知采用同一有界可见分页：page为1–100，size为1–50，原排序追加id稳定次序；每批100候选，至多处理5000候选，先去重和鉴权再切页。达到安全上限时明确提示缩小搜索范围，不以短页或空页冒充没有更多可见数据。

消息关联说说请求在逐ID查询前验证页范围及最多100个正数ID，先去重再鉴权，超限明确失败。评论删除限定id与当前uid，使用密询命名事务；remove=false不返回成功，计数或已有通知删除失败回滚，同说说新增评论的计数操作使用同一行锁。保持原单条删除语义，本轮未新增级联删除规则，父子回复并发未作完整验收。

群、圈子和附近在线统计统一只读现有Spring WS会话：至少一个open连接、90秒内已验证帧/心跳、token仍归属该uid且账号可用。先筛open/心跳再查身份，圈及附近人数为原成员UID去重集合与真实连接交集，不把旧HTTP30分钟活动缓存、旧ZSET或成员总数当在线人数。未新增presence表或第二套状态；旧传输派生记录不作为当前在线查询真相。
