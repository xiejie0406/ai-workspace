# 密询（Mixun）线上项目本地化重构设计

- 日期：2026-07-26
- 状态：待评审
- 仓库根：`d:\mixun\app10-15\app`（git repo，master 分支）

---

## 1. 背景与目标

密询是一个已上线但推广失败的社交 App 后端（社交聊天 + 附近说说 + 问答 + 钱包充值提现）。现在要把它从"依赖一堆云服务的线上项目"改造成"**克隆下来就能在本地跑起来的个人简历项目**"。

**目标**

1. 剥离全部线上/云端依赖，只保留本地可一键启动的基础组件（MySQL + Redis）。
2. **功能不丢**——外部能力用本地实现替代，不是删掉。支付、短信、存储、推送的业务链路必须完整保留。
3. 清除全部不属于本人的密钥、证书和账号。
4. 产出一个架构叙事清晰、能撑起技术面试的仓库。

**非目标（明确不做）**

- 不做高并发、高性能优化（不引入分库分表、多级缓存、限流熔断）。
- 不做容器编排、CI/CD、监控告警。
- 不写 C 端（App/小程序）前端——本仓库里本来就没有。
- 不重写业务逻辑。这是"换基础设施"，不是"重做产品"。

---

## 2. 硬性约束

| # | 约束 | 说明 |
|---|---|---|
| C1 | **原地改造，不另起新项目** | 直接在 `d:\mixun\app10-15\app` 上改。`D:\mixun\PROJECT_MAP.md` 里描述的 `D:\mixun\mixun-next` 新项目方案**三个目录全部不存在**，是一次未落地的尝试，本次明确不走这条路。该文件需同步更新或删除，避免误导后续开发。 |
| C2 | 每一步可回滚 | 全程小步提交。删除代码前先 commit，误删可 `git revert`。 |
| C3 | 生产数据不入库、不入仓 | `D:\mixun\mixun.sql`（111 MB 生产全量，含真实手机号/身份证/聊天记录/支付流水）**不导入、不复制进仓库**。 |
| C4 | 密钥零残留 | 现有配置里的第三方密钥全部替换为占位符；且需处理 **git 历史**中的残留（见 §7.3）。 |

---

## 3. 现状盘点

### 3.1 模块结构

| 模块 | 端口 | 规模 | 技术栈 | 说明 |
|---|---|---|---|---|
| `mixun-api` | 10010 | 598 文件 / 43.7k 行 | Java 17 / Boot 2.7.5 | C 端 API，主战场 |
| `mixun-admin` | 10020（`/api`） | 62 文件 / 6.7k 行 | Java 17 / Boot 2.7.5 | RuoYi 3.8.4 后台 |
| `mixun-admin-service` | — | 62 文件 / 5.3k 行 | — | 后台业务层 |
| `mixun-entity` | — | 182 文件 / 11.1k 行 | — | 87 个实体类（84 个用 `@TableName` 声明表名，3 个经 Mapper XML 映射）+ 43 个 Mapper XML |
| `mixun-common` | — | 145 文件 / 19.7k 行 | — | 工具类 |
| `mixun-framework` / `system` / `quartz` / `generator` | — | 127 文件 / 15.2k 行 | — | RuoYi 骨架 |
| `ruoyi-ui` | 80 | Vue2 | — | 后台前端，`node_modules` 已被提交进仓库 |
| `netty-chat` | 8088 | 128 文件 / 14.2k 行 | **Java 8 / Boot 2.3.3** | Netty WebSocket 即时通讯，技术栈与主项目不一致 |

合计约 **11.6 万行 Java**。

### 3.2 外部依赖清单

| 类别 | 现状 | 代码影响面 |
|---|---|---|
| 消息队列 | 腾讯云 CKafka（SASL 账号密码明文） | 2 处用途，见 §4.2 |
| 消息队列 | RabbitMQ | **代码全部注释**，纯死代码 |
| 数据库 | 阿里云 RDS MySQL 8.0（`mixun` / `mixun_test`） | 全局 |
| DB 中间件 | ShardingSphere 4.1.1 | 只给 `m_user_invite_reward` 分了 10 片，而该表**既不在备份里、也无任何代码引用** |
| 缓存 | 阿里云 Redis + Redisson | 缓存 / 分布式锁 / 验证码，**保留，换本地** |
| 对象存储 | 阿里云 OSS | **仅 11 处调用，分布在 7 个文件** |
| 支付 | 支付宝、微信支付、抖音支付、Apple Pay | 下单 + 回调 + 加币链路 |
| 提现 | 支付宝转账（私钥 + 3 个 `.crt`，路径硬编码 `/root/...`） | 审核 + 打款链路 |
| 短信 | 阿里云 SMS | **已有 `SmsProvider` 接口**，替换成本极低 |
| 推送 | 极光 JPush + 极光一键登录 | |
| IM | 融云 SDK | 消息同步回调 |
| 内容审核 | 百度 AIP、阿里云人脸 facebody | |
| 三方登录 | 微信公众号/小程序、抖音小程序 | |
| 服务治理 | Nacos、Spring Cloud OpenFeign | **均已注释/无实现**，死依赖 |
| 其他 | 广告服务 `adcor.yxrl.cc`、IP 库 `ip.dat`（绝对路径）、图片域名 `img.yxrl.cc` 硬编码 | |

### 3.3 数据库现状（最关键）

**可用备份**（在仓库外，`D:\mixun\`）：

| 文件 | 大小 | 表数 | 数据 | 来源 |
|---|---|---|---|---|
| `mixun.sql` | 111 MB | 108 | 生产全量 | 生产 RDS，2024-07-30，MySQL 8.0.13 |
| `mixun_test.sql` | 5 MB | 106 | 15272 条 INSERT | 测试库，2024-08-01 |

仓库内 `app/mixun/sql/*.sql` 是 **2023-02 的更旧快照**（只有 `bill`/`login`/`points`/`userinfo` 等老表），与当前代码完全对不上，**已废弃，应删除**。

**实体 ↔ 备份差异分析**：84 个实体声明的表中，68 个在备份里存在，16 个缺失。逐个核对引用情况后：

| 表名 | 实体类 | 被引用文件数 | 处置 |
|---|---|---|---|
| `m_user_device_blacklist` | `UserDeviceBlacklist` | 0 | **删除实体** |
| `m_user_device_white` | `UserDeviceWhite` | 0 | **删除实体** |
| `m_user_idcard_blacklist` | `UserIdcardBlacklist` | 0 | **删除实体** |
| `m_user_invite_reward` | `UserInviteReward` | 0 | **删除实体**（连带 ShardingSphere 配置） |
| `m_user_login_record` | `UserLoginRecord` | 0 | **删除实体** |
| `m_user_mobile_blacklist` | `UserMobileBlacklist` | 0 | **删除实体** |
| `m_app_info` | `AppInfo` | **5** | **补 DDL** |
| `m_app_area` | `AppArea` | 1 | **补 DDL** |
| `m_app_update` | `AppUpdateInfo` | 1 | **补 DDL** |
| `m_app_wx_pay_info` | `AppWxPayInfo` | 1 | **补 DDL** |
| `m_user_ext_info` | `UserExtInfo` | 1 | **补 DDL** |
| `m_user_wx_info` | `UserWxInfo` | 1 | **补 DDL** |
| `w_chat_circle_online_records` | `ChatCircleOnlineRecords` | 1 | **补 DDL** |
| `w_nearby_talk_group` | `NearbyTalkGroup` | 3 | **补 DDL** |
| `w_user_ad` | `UserAd` | 2 | **补 DDL** |
| `w_user_search_record` | `UserSearchRecord` | 2 | **补 DDL** |

→ **删 6 个死实体，补 10 张表的建表语句**。

### 3.4 现存缺陷

| 缺陷 | 位置 | 影响 |
|---|---|---|
| `spring.profiles.active: druid` 但**不存在** `application-druid.yml` | `mixun-admin/src/main/resources/application.yml:68` | admin 启动时数据源配置缺失 |
| 请求体加密默认开启 | `mixun-api` `application.yml` `crypto.request.encrypt.enabled: true` | Swagger 直接调用被 `@NeedCrypto` 标注的接口会失败，本地演示需可关 |
| `ip138.ipFilePath` 硬编码绝对路径 | `application-dev.yml` = `D:\ip.dat`，`prod` = `/root/mixun/api/ip.dat` | 文件实际在 `D:\mixun\上线配置\apitest\ip.dat` |
| `ruoyi-ui/node_modules` 被提交进仓库 | | 仓库臃肿 |

---

## 4. 目标架构

### 4.1 总体

保持 **三服务边界不变**，只替换基础设施层：

```
┌─────────────┐   ┌──────────────┐   ┌──────────────┐
│ mixun-api   │   │ mixun-admin  │   │ netty-chat   │
│   :10010    │   │   :10020     │   │    :8088     │
│  Knife4j    │   │  ruoyi-ui    │   │  WebSocket   │
└──────┬──────┘   └──────┬───────┘   └──────┬───────┘
       │                 │                  │
       └────────┬────────┴──────────────────┘
                │
     ┌──────────┴──────────┐        ┌────────────────────┐
     │  MySQL 8.0  │ Redis │        │  本地 SPI 实现      │
     │   :3306     │ :6379 │        │  文件存储/支付/短信 │
     └─────────────────────┘        │  /推送/审核/埋点    │
                                    └────────────────────┘
```

三个服务共用同一个 MySQL 库和 Redis 实例（与线上一致）。

### 4.2 Kafka 拆解

Kafka 有两处**性质完全不同**的用途，分别处理：

**用途一：渠道埋点上报**

- 现状：所有调用收敛在 `mixun-api/.../service/kafka/ChannelKafkaSendFacadeService.java` 一个门面类，12 个方法，全是 fire-and-forget 的 JSON 上报。
- 方案：新增 `EventTracker` 接口，本地实现 `DbEventTracker` 写入 `w_event_track_log` 表（**该表和 `EventTrackLog` 实体都已存在，直接复用**）。
- 改动：门面类内部 12 处 `kafkaSender.sendChannelKafka(topic, json)` → `eventTracker.track(topic, json)`。**所有业务代码零改动。**

**用途二：IM 消息广播（关键发现）**

- 现状：`netty-chat/.../handler/JsonWebSocketFrameHandler.java:491` 把消息发到 topic `message_rego`，然后**同一个 JVM 进程内**的 `netty-chat/.../listener/ChatMsgKafkaListener.java:59` 消费掉，再通过 WebSocket 推给在线用户。
- 判断：单实例部署下这是一个**自产自消的环路**——消息绕经外部 Kafka 集群再回到本进程，没有跨实例扇出，Kafka 在此不提供任何实际价值。
- 方案：改用 Spring `ApplicationEventPublisher` + `@EventListener`。定义 `ChatBroadcastEvent`，发布端替换 `kafkaTemplate.send(...)`，消费端把 `@KafkaListener` 换成 `@EventListener`，**内部消息处理逻辑一行不动**。
- 保留可扩展性：发布行为收敛到 `ChatMessageBroadcaster` 接口，将来要做多实例扇出，只需换一个实现（Redis Pub/Sub 或重新接回 Kafka），消费端不变。

> 这一条是本次重构最有技术含量的部分：**识别出被误用的中间件，用等价的进程内机制替换，同时保留发布/订阅抽象以便未来水平扩展**。

### 4.3 六类外部能力 → 本地 SPI

统一放在 `mixun-common` 的新包 `com.ruoyi.common.spi` 下，接口 + 本地实现，通过 `@ConditionalOnProperty` 选择实现，默认 local。

| # | 接口 | 本地实现 | 行为 |
|---|---|---|---|
| S1 | `FileStorage` | `LocalFileStorage` | 写入 `${mixun.storage.local-dir}`，通过 Spring 静态资源映射对外暴露 `http://localhost:10010/files/**` |
| S2 | `PayGateway` | `MockPayGateway` | 下单返回假 `prepayId` / 支付参数；提供调试接口 `POST /debug/pay/notify/{orderNo}` 手动触发回调。**订单→回调→加币→钱包流水链路完整保留** |
| S3 | `TransferGateway` | `MockTransferGateway` | 提现打款直接标记成功并扣减余额，**审核流程保留** |
| S4 | `SmsProvider`（**已存在**） | `LocalSmsProvider` | 验证码固定 `1111`，打印日志，不发真实短信 |
| S5 | `PushNotifier` | `LogPushNotifier` | 只打日志（覆盖极光推送、融云消息同步） |
| S6 | `ContentAuditor` | `PassThroughAuditor` | 默认放行（覆盖百度 AIP 文本/图片审核、阿里云人脸） |
| S7 | `EventTracker` | `DbEventTracker` | 写 `w_event_track_log`（见 §4.2） |

三方登录（微信/抖音）不属于上述任一类，单独处理：新增 `MockThirdPartyLoginService`，按传入的 `code` 生成确定性的假 `openid`/`unionid`，使登录链路可完整走通。

### 4.4 技术栈统一

`netty-chat` 从 **Java 8 + Boot 2.3.3** 升级到 **Java 17 + Boot 2.7.5**，并入主项目 Maven 反应堆（在根 `pom.xml` 的 `<modules>` 中增加，改为继承 `com.mixun:mixun` 父 POM）。

理由：一套 JDK、一次 `mvn install`、一个仓库。Spring Boot 2.3 官方不支持 Java 17，不统一就必须装双 JDK。

风险点：`netty-chat` 目前用 `log4j 1.2.12`（已 EOL）、`druid 1.0.18`、`mysql-connector-java`（旧坐标）、`fastjson 1.2.76`（有已知漏洞）。升级时一并对齐主项目版本。

### 4.5 配置管理

统一为 **`application.yml`（公共） + `application-local.yml`（本地，入库） + `application-local-secret.yml`（可选，gitignore）** 结构：

- 删除所有 `application-dev.yml` / `application-prod.yml` 中的线上地址与密钥。
- 保留 `prod` profile 文件作为**结构模板**，值全部替换为 `${XXX:}` 占位符形式，便于将来接回真实服务。
- 新增 `application-local.yml.example` 说明每一项该填什么。
- 修复 `mixun-admin` 的 `spring.profiles.active: druid` → `local`。
- `crypto.request.encrypt.enabled` 在 local 下设为 `false`，保证 Knife4j 能直接调通。

---

## 5. 分阶段实施计划

每个阶段结束都必须**可编译、可启动**，并单独 commit。

### 阶段 0：安全兜底（必须最先做）

1. 提交当前所有未提交改动（`git status` 显示有 15+ 个已修改文件），建立干净基线。
2. 创建工作分支 `refactor/local`。
3. 备份现有配置文件到仓库外。

### 阶段 1：数据库地基

1. 从 `D:\mixun\mixun_test.sql` **只抽取建表语句**（106 张表），生成 `app/db/schema.sql`。
2. 从实体类 + Mapper XML 反推 §3.3 中 **10 张缺失表**的 DDL，追加进 `schema.sql`。
3. 编写 `app/db/seed.sql`：
   - 后台必需配置数据（`sys_menu` / `sys_dict_*` / `sys_config` / `sys_role` / `sys_user` 管理员账号）——从 `mixun_test.sql` 中挑出，这部分不含用户隐私。
   - 十几条自造的假用户、假帖子、假聊天记录、假订单，覆盖主要演示路径。
4. 删除仓库内过期的 `app/mixun/sql/*.sql`。
5. 编写 `app/db/README.md` 说明初始化步骤。

**验收**：本地 MySQL 8.0 执行 `schema.sql` + `seed.sql` 成功，无报错。

### 阶段 2：本地基础设施接通

1. 新建 `local` profile，MySQL / Redis 指向 `localhost`。
2. **移除 ShardingSphere**：改回普通 HikariCP 数据源（其唯一分片表已确认无用）。
3. Redis / Redisson 指向本地，去掉密码。
4. 修复 `mixun-admin` 的 profile 缺陷。
5. 提供本地 MySQL + Redis 的启动方式说明（Docker Compose 或原生安装二选一，见 §8 待定项）。

**验收**：`mixun-api` 与 `mixun-admin` 能启动并连上库（此时第三方功能尚未处理，可能有 Bean 创建失败，逐个用阶段 3 解决）。

### 阶段 3：外部能力 SPI 化

按 §4.3 逐个落地 S1–S7 + 三方登录，**每个 SPI 一个 commit**。顺序按启动阻塞程度排：

1. `EventTracker`（解除 Kafka 启动依赖，配合阶段 4）
2. `SmsProvider`（已有接口，最快）
3. `FileStorage`
4. `ContentAuditor`、`PushNotifier`（no-op，简单）
5. `PayGateway`、`TransferGateway`（最复杂，涉及回调链路）
6. 三方登录 Mock

**验收**：`mixun-api` 完整启动，Knife4j 可访问。

### 阶段 4：Kafka 下线

1. 埋点侧：改 `ChannelKafkaSendFacadeService` 的 12 处调用。
2. IM 侧：`netty-chat` 引入 `ChatBroadcastEvent` + `ChatMessageBroadcaster`，替换发布/消费两端。
3. 移除 `spring-kafka` 依赖、`KafkaConfig` / `ChannelKafkaConfig` / `ExtKafkaConfig` / `KafkaSender` / `KafkaTopic`。
4. 删除全注释的 RabbitMQ 代码与 `spring-boot-starter-amqp` 依赖。

**验收**：三服务均无 Kafka/RabbitMQ 依赖，聊天消息端到端可达。

### 阶段 5：netty-chat 升级并入

1. 改 `netty-chat/pom.xml` 继承主项目父 POM，Java 8 → 17，Boot 2.3.3 → 2.7.5。
2. 依赖对齐：`log4j 1.x` → `logback`、`mysql-connector-java` → `mysql-connector-j`、`fastjson` → 主项目版本、druid 版本对齐。
3. 修复编译错误与配置项变更。
4. 加入根 `pom.xml` 的 `<modules>`。

**验收**：仓库根 `mvn clean install -DskipTests` 一次性通过，`netty-chat` 在 JDK 17 下启动。

### 阶段 6：清理与收尾

1. 删除 6 个死实体（§3.3）及其 Mapper。
2. 移除 Nacos、OpenFeign、无用的云 SDK 依赖（阿里云 OSS/geoip/facebody、支付宝 SDK、极光、融云、百度 AIP、weixin-java-*）。
3. 处理硬编码：`img.yxrl.cc`、`adcor.yxrl.cc`、`ip.dat` 路径。
4. `ruoyi-ui/node_modules` 从 git 索引移除（`.gitignore` 已有规则但文件仍被跟踪）。
5. 更新/删除 `D:\mixun\PROJECT_MAP.md`（约束 C1）。
6. 编写仓库根 `README.md`：项目介绍、架构图、本地启动步骤、演示路径、**重构说明（这是简历叙事的核心）**。

**验收**：全部 §6 验收标准通过。

---

## 6. 验收标准

| # | 标准 |
|---|---|
| A1 | 全新环境：装 JDK 17 + MySQL 8 + Redis，执行 `db/schema.sql` + `db/seed.sql`，`mvn clean install`，三个服务全部正常启动 |
| A2 | Knife4j（`http://localhost:10010/doc.html`）可访问，能走通：**获取验证码 → 登录 → 发说说 → 发起聊天 → 充值下单 → 触发模拟支付回调 → 查看钱包余额与流水 → 发起提现** |
| A3 | 后台 `ruoyi-ui` 能登录，能查看/管理用户、说说、订单、提现审核 |
| A4 | WebSocket 用测试页面（或 Postman/wscat）连接 `ws://localhost:8088`，两个用户间消息互通 |
| A5 | 文件上传返回本地 URL 且可访问 |
| A6 | **工作区**内 `grep` 不到任何真实密钥、AK/SK、私钥、生产域名、生产 IP。（git 历史中的残留属于发布前的独立动作，见 §7.3，不计入本条） |
| A7 | `pom.xml` 中不再存在 Kafka、RabbitMQ、ShardingSphere、Nacos、OpenFeign 及各云厂商 SDK |
| A8 | 仓库根 `README.md` 完整，包含架构说明与重构叙事 |

---

## 7. 风险与对策

### 7.1 反推 DDL 可能不准

10 张缺失表的字段类型/长度/索引靠实体类推断，可能与线上真实结构有出入。

**对策**：这些表都是低频辅助表（App 信息、地区、扩展信息、搜索记录等），字段类型按 Java 类型保守映射（`String`→`varchar(255)`、`Long`→`bigint`、`Date`→`datetime`），跑通即可，不追求与线上一致。若某表在运行时报字段问题，按报错逐个修正。

### 7.2 "死代码"误删

判断依据是引用计数，可能漏掉反射/配置/XML 中的引用。

**对策**：删除操作全部集中在阶段 6，且每类一个独立 commit；删完必须 `mvn clean install` + 三服务启动 + 走一遍 A2 演示路径。有问题直接 `git revert`。

### 7.3 密钥已存在于 git 历史中（重要）

当前配置文件里的阿里云 AK/SK、支付宝私钥、微信/抖音 secret、极光密钥、RDS 与 Redis 密码、Kafka SASL 账号，**已经在历史提交里了**。只改当前文件不足以清除——`git log -p` 仍能翻出来。

**对策**：

1. 本次重构在新分支上进行，密钥替换为占位符。
2. **若要推到 GitHub 等公开平台**，必须先用 `git filter-repo`（或 BFG）重写历史，或者更干净的做法：**以当前状态为起点创建一个 orphan 分支**，抛弃全部旧历史。
3. 无论哪种方式，这些密钥都应视为**已泄露**——它们本来就不属于本人，建议在文档中说明"已全部替换为本地模拟实现"。
4. 仓库外的 `D:\mixun\上线配置\alipay\*.pem` 等私钥文件不要复制进仓库。

> 注意：这一条与"不另起项目"（C1）不冲突——C1 说的是**不新建一个从零重写的工程**，而这里说的是**发布时的 git 历史处理**，是最后一步的可选动作。

### 7.4 支付回调链路复杂

支付宝/微信/抖音/Apple Pay 四套回调，各有签名校验与订单状态机。

**对策**：`MockPayGateway` 只替换"调用第三方"和"验签"两个动作，回调入口 Controller（`WxPayCallbackApi` / `AlipayCallbackHandler` / `TikTokPayCallbackApi`）与其后的订单状态流转全部保留。调试接口直接构造一个已验签通过的回调对象喂给原有处理逻辑。

### 7.5 工作量

11.6 万行代码，6 个阶段。阶段 1–4 是主线（跑通），阶段 5–6 是加分项（统一 + 清理）。若时间紧张，可在阶段 4 结束后先产出可演示版本。

---

## 8. 待确认项

| # | 问题 | 默认取值 |
|---|---|---|
| Q1 | 本地 MySQL/Redis 用 Docker Compose 起，还是机器上已装好原生服务？ | 默认提供 `docker-compose.yml`，同时在 README 写原生安装说明，两种都支持 |
| Q2 | 是否需要保留 `ip138` IP 归属地功能？源文件 `D:\mixun\上线配置\apitest\ip.dat` 实测 **41 MB**，不宜入库 | 已定：本地放置到 `app/mixun/mixun-api/data/ip.dat` 并加入 `.gitignore`，在 `db/README.md` 中说明获取方式；缺文件时该功能降级不可用，不阻塞其余演示 |
| Q3 | 后台前端 `ruoyi-ui` 是否需要重新构建跑起来？（`node_modules` 已在仓库里，但 Vue2 老依赖可能装不上） | 默认尝试跑起来；若依赖问题严重，退化为"只演示 API + Knife4j" |

---

## 9. 简历叙事要点

改造完成后，这个项目可讲的点：

1. **中间件误用识别**：发现 IM 服务在单实例内经由外部 Kafka 集群做自产自消的消息广播，用 Spring 事件机制等价替换，去掉外部依赖的同时通过 `ChatMessageBroadcaster` 接口保留了水平扩展能力。
2. **基础设施可插拔化**：将文件存储、支付、短信、推送、内容审核、埋点六类第三方能力抽象为 SPI，本地实现与云实现通过配置切换，使项目从"必须有云账号才能跑"变成"克隆即可运行"。
3. **技术债清理**：识别并移除了 ShardingSphere（为一张不存在的表配置分片）、RabbitMQ（全量注释的死代码）、Nacos/OpenFeign（引入但未启用）等无效依赖。
4. **异构技术栈收敛**：将 Java 8 + Spring Boot 2.3 的 IM 服务升级并入 Java 17 + Spring Boot 2.7 的主工程，统一构建与依赖管理。
5. **数据库资产重建**：面对代码与备份 schema 存在 16 张表差异的情况，通过引用分析区分死实体与缺失表，反推 DDL 补齐，并用脱敏种子数据替代生产数据。
