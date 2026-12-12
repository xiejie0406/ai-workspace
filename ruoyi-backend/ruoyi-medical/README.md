# 智慧医疗后端模块

业务目标、迁移范围和后续工作以[完整迁移设计](../../文档/项目/智慧医疗项目/完整迁移设计.md)为唯一正文。本文件只说明模块装配和兼容边界。

## 运行入口

- 由 `ruoyi-admin` 装配；默认 `medical.enabled=false`，不注册医疗数据源、Mapper、Service 或路由。
- 启用时必须显式提供原医疗 MySQL 的 `medical.datasource.url/username/password`，不能回落到平台数据库。模板见 `src/main/resources/medical-example.properties`。
- `medicalSqlSessionFactory`、`medicalTransactionManager` 和 MyBatis-Plus MySQL 分页插件只作用于本模块；未引入 MP starter 自动配置。
- 医疗数据源、会话工厂和事务管理器均标记 `defaultCandidate=false`，仅通过明确名称或限定符使用；启用医疗时仍保留 Boot 4 对平台默认事务管理器的自动配置，避免平台无限定事务被医疗库接管。
- 医疗启用时在 Bean 初始化阶段预热若依既有 `UserAgentUtils`，将已复现的 Yauaa 首次装载耗时移到监听就绪前；不修改登录、验证码、token 或其他通道，不通过扩大前端超时掩盖首登问题。
- 登录、注册和 Bearer token 沿用若依；平台是否开放注册仍由既有配置决定。旧 MD5/JWT/角色/菜单体系不注册为运行设施。
- 所有管理接口为 `/medical/legacy` 加原路径，并要求 `medical:legacy:manage`。本模块不自动授权任何角色。
- 患者接口为 `/medical/app` 加原路径，采用明确白名单。所有接口均要求已登录及 `medical_user_link` 中唯一有效绑定，旧账号 ID 绝不从平台 ID 推断。
- 绑定表脚本位于 `src/main/resources/db/manual/medical-user-link.sql`，只供审查，不自动执行、不自动创建绑定、不设置跨库外键。
- 原医疗数据库缺失时，可审查 `db/manual/medical-development-schema.sql` 及配套 `.metadata.json`：从 21 个原实体、`BaseEntity` 和 Mapper 推导的开发结构草案，不能当作原 schema 或历史数据恢复证明。生成器为 `scripts/infer_development_schema.py`，不连接数据库；SQL 默认只提示，只有操作者在同一会话明确设置确认变量且当前数据库为原名时才创建不存在的表，不建库、不删表、不写业务样本。

## 迁入与替代

`migration-source-map.json` 列出每个原后端文件的活跃目标或完整保全位置。`migrate_legacy.py` 只用于机械转换来源；重跑会刷新迁入的 legacy 文件，不应覆盖其后的手工业务改动。原始项目位于 `参考项目/智慧医疗原始工程/medical-v1`，原代码并未因未注册而丢弃。

医疗科室、医生、排班、挂号、就诊人、病历、费用、住院、体检、文章、视频目录、HPV、核酸、新冠、优惠券及统计业务代码已迁入。旧管理 API 保留原业务模型，路径与权限改用若依；医生 Excel 导出改为内存流，不向源码目录写文件；文章列表移除原递归锁等待，缓存键增加医疗前缀。

文章、文章详情、体检和优惠券分页保留旧查询参数 `name`，匹配实体实际 `title`；订单的 `name` 匹配关联优惠券标题，无匹配券时返回空结果。日期查询不再将 `Date/LocalDate` 与空字符串比较：普通日期使用 `yyyy-MM-dd`，排班起止使用 `yyyy-MM-dd HH:mm:ss`；医生工作日期筛选对应真实排班开始时间，住院入院/出院筛选分别使用各自字段。

患者端使用专属业务适配：就诊人和预约按已绑定旧账号过滤，病历、费用与住院通过本人就诊人集合过滤。新建和取消不接受客户端指定所有者、医嘱、已支付状态或结算金额。挂号验证医生与当天排班，HPV 从项目取价，体检从项目取价；预约查重与保存使用医疗事务。原模型未定义挂号容量、疫苗库存及资格规则，当前沿用该不足，不宣称已提供这些控制。

核酸、新冠可保存原预约记录；原模型没有权威价目表，客户端价格不作为计费事实写入。图文问诊可保存记录，返回邮件未发送的状态；原字段 `consultation.user_id` 实际存所选就诊人 ID，本轮明确校验归属后保留该关联，`doctorId` 可空表示待分诊。优惠券领取在同一事务内锁定券行、检查重复、扣库存并创建未支付订单；不调用支付平台。就诊人删除改为 DELETE；本人就诊人、预约、病历和费用删除沿用原实体的删除语义（标有 `@TableLogic` 的实体逻辑删除），增加归属校验，不自行增加归档或保留规则，不修改付款状态、不触发退款。原模型的状态、保留和历史关联治理仍需下一阶段业务核对。

非问诊管理公开图片上传复用若依 `FileUploadUtils` 和平台 `profile` 目录，返回绝对平台 URL；患者问诊图片经 `/medical/app/uploads/image` 上传，管理问诊图片经 `POST /medical/legacy/admin/consultation/attachment/{patientId}` 上传，返回需要 Bearer token 的私有读取地址。患者附件保存到 `profile` 旁的 `<profile目录名>-medical-private`，不位于匿名 `/profile/**` 之下，目录按已绑定旧账号隔离。新患者问诊只接受本人已上传附件引用；管理阅图按 `recordId` 查回就诊人及其所属账号，并要求 `medical:legacy:manage`。限制为 8MB 的 JPG/PNG/GIF/BMP，检查扩展名、实际图片格式、MIME 与尺寸，使用 UUID 文件名。

旧短信、OSS 历史资产、VOD 播放凭证和视频上传、二维码、支付宝支付及邮件实际发送仍须受管配置和真实联机核验。代码/配置全部保全，但未复制旧密钥、旧回调地址或假短信成功逻辑。VOD 凭证/视频上传返回明确未接通，不用本地 URL 冒充云 `playId`；短信、二维码、支付原入口不作为匿名接口注册。视频目录可查询不代表云视频可播放。历史 OSS 图片不由后端任意代理抓取。

## 依赖

| 依赖 | 版本与用途 | 来源与许可 |
|---|---|---|
| MyBatis-Plus extension / spring / jsqlparser | 3.5.15；兼容旧 BaseMapper/IService，局部分页与会话工厂 | Maven 坐标固定，前两项本机已有缓存；[官方源码](https://github.com/baomidou/mybatis-plus)，Apache-2.0 |
| swagger-annotations | 1.6.16；只保留旧源码说明注解，不引入旧 Swagger/Knife4j 自动配置 | Maven 坐标固定；[官方源码](https://github.com/swagger-api/swagger-core)，Apache-2.0 |
| Lombok | 沿用平台 BOM 管理版本；编译期实体访问器 | [官方来源与许可](https://projectlombok.org/license)，MIT |
| 若依框架、Druid、POI、Fastjson2、Spring Security/JDBC | 沿用本工作区管理版本 | 不复制原 Boot 2、Fastjson 1、MD5、Redis 认证或云 SDK 依赖树 |

MyBatis-Plus 3.5.9 起分页依赖独立的 `mybatis-plus-jsqlparser`，依据[官方分页说明](https://baomidou.com/plugins/pagination/)配置，版本与 extension/spring 保持一致。

## 检查

定向执行 `mvn -f ruoyi-backend/ruoyi-medical/pom.xml clean test`。测试覆盖默认关闭、专用 Mapper 工厂与分页、无数据库连接的 XML 解析、缺绑定拒绝、就诊人双归属条件、患者禁止越权管理/删除他人病历及上传内容和附件归属校验。它们不证明真实数据库结构、历史数据映射、页面流程或外部支付/短信/媒体链路已通过；实际运行结果由项目唯一实施记录维护。


医疗启用时在 Spring 初始化阶段预热现有 UserAgentUtils，避免首次登录才初始化解析器超出客户端等待时间；未启用医疗时不注册该组件，不改变认证、验证码或超时设置。HPV price/cid 使用 Integer 保留部分更新的未提供字段，显式 0 仍可更新。挂号列表科室经医生 dept_id 关联现有 Dept 优先读取，不要求回填旧冗余 dept_name。体检预约 name 沿原页面契约保存已归属就诊人姓名，套餐标题由项目ID读取。

新冠 phone/idCard 改为 String，源码推导开发结构相应为 VARCHAR(32)/VARCHAR(64)。已有合成开发库使用 `src/main/resources/db/manual/medical-xinguan-identifiers.sql` 审查转换，受库名、空表、旧列类型和显式确认护栏限制；脚本不会自行执行。该修复保留新的文本输入及前导零，无法恢复旧 BIGINT 已丢失的字符。原始源码与类型仍保全供追溯。
