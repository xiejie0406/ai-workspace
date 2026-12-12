# 密询本地化 · 计划一：本地地基 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让 `mixun-api`、`mixun-admin`、`netty-chat` 三个服务全部连上本地 MySQL + Redis，为后续 SPI 改造扫清基础设施障碍。

**Architecture:** 先用测试库备份重建完整表结构（106 张已有表 + 10 张从实体类反推的缺失表），灌入脱敏种子数据；再把三个服务的数据源/缓存配置统一切到 `local` profile 指向 localhost，并移除只为一张不存在的表而引入的 ShardingSphere。全程在 `refactor/local` 分支上小步提交。

**Tech Stack:** Java 17 / Spring Boot 2.7.5 / Maven / MyBatis-Plus 3.5.2 / MySQL 8.0 / Redis 7 / Redisson 3.15.6 / Druid（admin）/ HikariCP（api）

## Global Constraints

- **原地改造**：所有改动发生在仓库 `d:\mixun\app10-15\app` 内，**不新建工程、不复制出新目录**。
- **生产数据禁入**：`D:\mixun\mixun.sql`（111 MB 生产全量，含真实 PII）**不导入本地库、不复制进仓库**。只使用 `D:\mixun\mixun_test.sql` 的**建表语句**与 `sys_*` 配置数据。
- **密钥占位符化**：新增/修改的配置文件中，第三方密钥一律写成空值或 `CHANGE_ME` 占位符，禁止出现任何真实 AK/SK、私钥、生产域名、生产 IP。
- **字符集**：所有建表语句使用 `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4`。
- **数据库名**：本地库统一命名 `mixun`。
- **本地凭据**：MySQL `root` / `root`，端口 `3306`；Redis 无密码，端口 `6379`（与 `mixun-admin/application-dev.yml` 现有取值一致，减少改动面）。
- **端口**：`mixun-api` 10010、`mixun-admin` 10020（context-path `/api`）、`netty-chat` 8088。
- **提交粒度**：每个 Task 结束提交一次，commit message 用中文，前缀 `chore:` / `feat:` / `fix:` / `refactor:` / `docs:`。
- **本项目无自动化测试**。所有 Task 的"测试"步骤 = 执行给定命令并比对给定的期望输出。**未看到期望输出前，不得勾选完成、不得进入下一个 Task。**

## 前置条件

执行者本机需已具备（任选其一）：

- **方式 A（推荐）**：Docker Desktop 可用 → Task 4 会创建 `docker-compose.yml` 一键起 MySQL 8 + Redis 7
- **方式 B**：本机已装 MySQL 8.0 与 Redis，且 root 密码为 `root`

另需：JDK 17、Maven 3.6+、`mysql` 命令行客户端。

## File Structure

| 文件 | 职责 |
|---|---|
| `app/db/schema.sql` | **新建**。全部 116 张表的建表语句，唯一的表结构真相来源 |
| `app/db/seed.sql` | **新建**。RuoYi 后台运行必需的配置数据 + 合成的业务演示数据 |
| `app/db/README.md` | **新建**。数据库初始化步骤说明 |
| `app/docker-compose.yml` | **新建**。本地 MySQL 8 + Redis 7 |
| `app/mixun/mixun-api/src/main/resources/application-local.yml` | **新建**。api 的本地数据源/Redis/Redisson 配置 |
| `app/mixun/mixun-api/src/main/resources/application.yml` | **改**。默认 profile 指向 local；关闭请求加密；清除密钥 |
| `app/mixun/mixun-api/pom.xml` | **改**。移除 `sharding-jdbc-spring-boot-starter` |
| `app/mixun/mixun-admin/src/main/resources/application.yml` | **改**。修复 `spring.profiles.active: druid` → `local`；清除提现密钥 |
| `app/mixun/mixun-admin/src/main/resources/application-local.yml` | **新建**。由 `application-dev.yml` 复制改造 |
| `app/netty-chat/src/main/resources/application-local.yml` | **改**。数据源切 localhost，移除 RabbitMQ 死配置与线上凭据 |
| `app/mixun/sql/*.sql` | **删**。2023-02 的过期快照，与当前代码完全不匹配 |

---

## Task 1: 建立 git 基线与工作分支

工作区当前有 15+ 个未提交的历史改动。必须先固化成基线，否则后续任何 `git revert` 都会连带回滚这些改动。

**Files:**
- Modify: 无（仅 git 操作）

**Interfaces:**
- Consumes: 无
- Produces: `refactor/local` 分支；干净的工作区（`git status --porcelain` 输出为空）

- [ ] **Step 1: 查看当前未提交改动的完整清单**

```bash
cd /d/mixun/app10-15/app
git status --porcelain
```

期望：输出若干 ` M ` / `AM ` / `?? ` 开头的行。**把这个输出保存下来**，它是基线内容的记录。

- [ ] **Step 2: 确认没有敏感文件将被误提交**

```bash
cd /d/mixun/app10-15/app
git status --porcelain | grep -E '\.(pem|key|crt|p12|jks)$|id_rsa|\.env$' || echo "OK: 无密钥类文件待提交"
```

期望：输出 `OK: 无密钥类文件待提交`。若列出了文件名，先把该文件加入 `.gitignore` 并 `git rm --cached <file>`，再重跑本步。

- [ ] **Step 3: 提交现有改动作为基线**

```bash
cd /d/mixun/app10-15/app
git add -A
git commit -m "chore: 本地化重构前的基线快照"
```

期望：输出 `[master <hash>] chore: 本地化重构前的基线快照` 并列出变更文件数。

- [ ] **Step 4: 验证工作区已干净**

```bash
cd /d/mixun/app10-15/app
git status --porcelain
```

期望：**无任何输出**（空）。

- [ ] **Step 5: 创建并切换到工作分支**

```bash
cd /d/mixun/app10-15/app
git checkout -b refactor/local
git branch --show-current
```

期望：输出 `refactor/local`。

- [ ] **Step 6: 提交设计文档与本计划**

```bash
cd /d/mixun/app10-15/app
git add docs/
git commit -m "docs: 新增本地化重构设计文档与计划一"
git log --oneline -3
```

期望：最新一条为 `docs: 新增本地化重构设计文档与计划一`。

---

## Task 2: 从测试库备份抽取 106 张表的建表语句

`D:\mixun\mixun_test.sql` 是 5 MB 的测试库导出（Navicat 格式，MySQL 8.0），含 106 个 `CREATE TABLE` 与 15272 条 `INSERT`。本 Task 只取建表语句，**丢弃全部 INSERT**。

**Files:**
- Create: `app/db/schema.sql`

**Interfaces:**
- Consumes: Task 1 的 `refactor/local` 分支
- Produces: `app/db/schema.sql`，含 106 组 `DROP TABLE IF EXISTS` + `CREATE TABLE` 语句

- [ ] **Step 1: 创建目录**

```bash
mkdir -p /d/mixun/app10-15/app/db
```

- [ ] **Step 2: 抽取建表语句**

Navicat 导出结构为：每张表前有 `DROP TABLE IF EXISTS \`x\`;`，随后 `CREATE TABLE \`x\` (` … `) ENGINE=...;`。用 awk 按语句块抽取，跳过 `INSERT` 与注释段。

```bash
cd /d/mixun
awk '
  /^DROP TABLE IF EXISTS `/ { print; next }
  /^CREATE TABLE `/ { inct=1 }
  inct { print }
  inct && /^\) ENGINE/ { inct=0; print "" }
' mixun_test.sql > /d/mixun/app10-15/app/db/schema.sql
```

- [ ] **Step 3: 验证抽取结果**

```bash
cd /d/mixun/app10-15/app/db
echo "CREATE 语句数: $(grep -c '^CREATE TABLE' schema.sql)"
echo "DROP 语句数:   $(grep -c '^DROP TABLE' schema.sql)"
echo "残留 INSERT:   $(grep -c '^INSERT' schema.sql)"
echo "文件大小:      $(wc -c < schema.sql) 字节"
```

期望，四项必须**全部**符合：

```
CREATE 语句数: 106
DROP 语句数:   106
残留 INSERT:   0
文件大小:      (10 万 ~ 30 万字节之间)
```

若 `残留 INSERT` 不为 0，用 `grep -n '^INSERT' schema.sql | head` 定位后修正 awk 规则。

- [ ] **Step 4: 加头尾说明**

在 `app/db/schema.sql` **最顶部**插入：

```sql
-- ============================================================
-- 密询（Mixun）本地开发库 · 表结构
-- ------------------------------------------------------------
-- 来源：测试库备份 mixun_test.sql（2024-08-01）的建表语句，
--       外加 10 张从实体类反推补齐的表（见文件末尾"补齐表"段落）。
-- 不含任何业务数据；演示数据见同目录 seed.sql。
-- 用法：mysql -uroot -proot mixun < schema.sql
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

```

在文件**末尾**追加：

```sql

SET FOREIGN_KEY_CHECKS = 1;
```

- [ ] **Step 5: 提交**

```bash
cd /d/mixun/app10-15/app
git add db/schema.sql
git commit -m "feat: 新增本地库表结构 schema.sql（106 张表，取自测试库备份）"
```

---

## Task 3: 补齐 10 张缺失表的建表语句

设计文档 §3.3 已确认：84 个实体声明的表中有 16 张不在备份里，其中 6 张零代码引用（留待计划三删除），**另外 10 张有活代码引用，必须补建表**。

字段由实体类反推，命名遵循 MyBatis-Plus 默认策略（驼峰 → 下划线）。基类字段链：

- `SuperEntityWithConvert` → 无字段
- `SuperEntityWithId` → `id`（`bigint AUTO_INCREMENT` 主键）
- `SuperEntityWithTime` → `id` + `create_time` + `update_time`
- `SuperEntityWithOperator` → `id` + `create_by` + `create_time` + `update_by` + `update_time`

（`remark` 与 `params` 标了 `@TableField(exist = false)`，**不是列**。）

**Files:**
- Modify: `app/db/schema.sql`（在末尾 `SET FOREIGN_KEY_CHECKS = 1;` **之前**追加）

**Interfaces:**
- Consumes: Task 2 的 `app/db/schema.sql`
- Produces: `app/db/schema.sql` 升级为 116 张表

- [ ] **Step 1: 追加 10 张表的 DDL**

把以下全部内容插入 `app/db/schema.sql` 末尾的 `SET FOREIGN_KEY_CHECKS = 1;` 这一行**之前**：

```sql
-- ============================================================
-- 补齐表：以下 10 张表在 mixun_test.sql 备份中缺失，
--        字段由 mixun-entity 的实体类反推生成。
-- ============================================================

DROP TABLE IF EXISTS `m_app_info`;
CREATE TABLE `m_app_info` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `pkg` varchar(128) DEFAULT NULL COMMENT '应用包名',
  `pkg_name` varchar(128) DEFAULT NULL COMMENT '应用名称',
  `wx_app_id` varchar(64) DEFAULT NULL COMMENT '微信APPID',
  `wx_app_secret` varchar(128) DEFAULT NULL COMMENT '微信secret',
  `wx_pay_param` varchar(512) DEFAULT NULL COMMENT '微信参数',
  `jiguang_key` varchar(128) DEFAULT NULL COMMENT '极光key',
  `jiguang_secret` varchar(128) DEFAULT NULL COMMENT '极光secret',
  `activity_recharge_enabled` int DEFAULT '0' COMMENT '开启首充活动',
  `activity_recharge_product_id` varchar(64) DEFAULT NULL COMMENT '折扣充值商品id',
  `activity_recharge_discount` int DEFAULT NULL COMMENT '折扣配置',
  `daily_sign_enabled` int DEFAULT '0' COMMENT '开启每日签到',
  `daily_task_enabled` int DEFAULT '0' COMMENT '开启每日任务',
  `init_recharge_diamond_amount` int DEFAULT '0' COMMENT '充值钻石数',
  `init_free_diamond_amount` int DEFAULT '0' COMMENT '免费钻石数',
  `discount_seq_no` int DEFAULT NULL COMMENT '折扣活动序号',
  `wx_pay_info_id` int DEFAULT NULL COMMENT '微信支付配置信息id',
  `init_user_vcard_num` int DEFAULT '0' COMMENT '初始赠送视频卡数量',
  `auto_answer_enabled` int DEFAULT '0' COMMENT '通话浮窗自动接通',
  `ui_template` int DEFAULT NULL COMMENT 'UI模板',
  `chat_freely_card_enabled` int DEFAULT '0' COMMENT '开放畅聊卡开通',
  `settle_ratio` int DEFAULT NULL COMMENT '默认收益比例',
  `download_page` varchar(255) DEFAULT NULL COMMENT '下载页地址',
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(64) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_pkg` (`pkg`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应用信息';

DROP TABLE IF EXISTS `m_app_area`;
CREATE TABLE `m_app_area` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `province` varchar(64) DEFAULT NULL COMMENT '省',
  `city` varchar(64) DEFAULT NULL COMMENT '市',
  `area` varchar(64) DEFAULT NULL COMMENT '区',
  `street` varchar(128) DEFAULT NULL COMMENT '街道',
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(64) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_city` (`city`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='地区信息';

DROP TABLE IF EXISTS `m_app_update`;
CREATE TABLE `m_app_update` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `app_id` bigint DEFAULT NULL COMMENT '应用ID',
  `version_name` varchar(32) DEFAULT NULL COMMENT '版本名',
  `version_code` int DEFAULT NULL COMMENT '版本号',
  `forced` tinyint(1) DEFAULT '0' COMMENT '是否强制更新',
  `release_time` varchar(32) DEFAULT NULL COMMENT '发布时间',
  `release_desc` varchar(1024) DEFAULT NULL COMMENT '更新说明',
  `download_url` varchar(512) DEFAULT NULL COMMENT '下载地址',
  PRIMARY KEY (`id`),
  KEY `idx_app_id` (`app_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应用更新信息';

DROP TABLE IF EXISTS `m_app_wx_pay_info`;
CREATE TABLE `m_app_wx_pay_info` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `app_id` varchar(64) DEFAULT NULL COMMENT '应用ID',
  `mch_id` varchar(64) DEFAULT NULL COMMENT '商户号',
  `mch_key` varchar(128) DEFAULT NULL COMMENT '密钥',
  `sign_type` varchar(16) DEFAULT NULL COMMENT '加密算法',
  `key_path` varchar(255) DEFAULT NULL COMMENT 'key路径',
  `sub_app_id` varchar(64) DEFAULT NULL COMMENT '子APPID',
  `sub_mch_id` varchar(64) DEFAULT NULL COMMENT '子商户号',
  `status` int DEFAULT '0' COMMENT '状态',
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(64) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应用微信支付配置';

DROP TABLE IF EXISTS `m_user_ext_info`;
CREATE TABLE `m_user_ext_info` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `uid` bigint DEFAULT NULL COMMENT '用户ID',
  `ext_info` text COMMENT '扩展信息JSON',
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_uid` (`uid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户扩展信息';

DROP TABLE IF EXISTS `m_user_wx_info`;
CREATE TABLE `m_user_wx_info` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `uid` bigint DEFAULT NULL COMMENT '用户ID',
  `open_id` varchar(64) DEFAULT NULL COMMENT 'Openid',
  `union_id` varchar(64) DEFAULT NULL COMMENT 'Unionid',
  `nickname` varchar(128) DEFAULT NULL COMMENT '微信昵称',
  `sex` varchar(8) DEFAULT NULL COMMENT '微信性别 M-男 F-女',
  `head_img_url` varchar(512) DEFAULT NULL COMMENT '微信头像',
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(64) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_uid` (`uid`),
  KEY `idx_open_id` (`open_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户微信信息';

DROP TABLE IF EXISTS `w_chat_circle_online_records`;
CREATE TABLE `w_chat_circle_online_records` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `uids` varchar(255) DEFAULT NULL COMMENT '用户uid',
  `type` int DEFAULT NULL COMMENT '类型',
  `circle_id` varchar(64) DEFAULT NULL COMMENT '圈子id',
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_circle_id` (`circle_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天圈在线记录';

DROP TABLE IF EXISTS `w_nearby_talk_group`;
CREATE TABLE `w_nearby_talk_group` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `uid` bigint DEFAULT NULL COMMENT '用户ID',
  `talk_ids` varchar(1024) DEFAULT NULL COMMENT '说说ID集合',
  `group_name` varchar(128) DEFAULT NULL COMMENT '分组名称',
  PRIMARY KEY (`id`),
  KEY `idx_uid` (`uid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='附近说说分组';

DROP TABLE IF EXISTS `w_user_ad`;
CREATE TABLE `w_user_ad` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `uid` bigint DEFAULT NULL COMMENT '用户ID',
  `ad_id` bigint DEFAULT NULL COMMENT '广告ID',
  `name` varchar(64) DEFAULT NULL COMMENT '用户姓名',
  `phone` varchar(32) DEFAULT NULL COMMENT '手机号码',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_uid` (`uid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户广告记录';

DROP TABLE IF EXISTS `w_user_search_record`;
CREATE TABLE `w_user_search_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `uid` bigint DEFAULT NULL COMMENT '用户ID',
  `content` varchar(255) DEFAULT NULL COMMENT '搜索内容',
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_uid` (`uid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户搜索记录';
```

- [ ] **Step 2: 验证表总数**

```bash
cd /d/mixun/app10-15/app/db
echo "CREATE 语句数: $(grep -c '^CREATE TABLE' schema.sql)"
```

期望：

```
CREATE 语句数: 116
```

- [ ] **Step 3: 交叉验证——所有带 @TableName 的实体都能在 schema.sql 找到对应表**

```bash
cd /d/mixun/app10-15/app/mixun
grep -rhoP '@TableName\(\s*(value\s*=\s*)?"\K[^"]+' mixun-entity/src/main/java/com/ruoyi/domain/ | sort -u > /tmp/e.txt
grep -oiP '^CREATE TABLE `\K[^`]+' /d/mixun/app10-15/app/db/schema.sql | sort -u > /tmp/s.txt
echo "=== 实体有、schema 没有（应只剩 6 张待删死表）==="
comm -23 /tmp/e.txt /tmp/s.txt
```

期望**恰好**这 6 行，不多不少：

```
m_user_device_blacklist
m_user_device_white
m_user_idcard_blacklist
m_user_invite_reward
m_user_login_record
m_user_mobile_blacklist
```

- [ ] **Step 4: 提交**

```bash
cd /d/mixun/app10-15/app
git add db/schema.sql
git commit -m "feat: 补齐 10 张缺失表的建表语句（由实体类反推），schema 达 116 表"
```

---

## Task 4: 起本地 MySQL + Redis，导入并验证 schema

**Files:**
- Create: `app/docker-compose.yml`

**Interfaces:**
- Consumes: Task 3 的 `app/db/schema.sql`（116 表）
- Produces: 本地运行中的 MySQL 8（库 `mixun`，116 张空表）与 Redis 7

- [ ] **Step 1: 创建 `app/docker-compose.yml`**

```yaml
# 本地开发用的最小基础设施：MySQL 8 + Redis 7
# 启动：docker compose up -d
# 停止：docker compose down       （保留数据）
# 清空：docker compose down -v    （连数据卷一起删）
services:
  mysql:
    image: mysql:8.0
    container_name: mixun-mysql
    restart: unless-stopped
    environment:
      MYSQL_ROOT_PASSWORD: root
      MYSQL_DATABASE: mixun
      TZ: Asia/Shanghai
    command:
      - --character-set-server=utf8mb4
      - --collation-server=utf8mb4_general_ci
      - --default-time-zone=+08:00
    ports:
      - "3306:3306"
    volumes:
      - mixun-mysql-data:/var/lib/mysql
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost", "-uroot", "-proot"]
      interval: 5s
      timeout: 5s
      retries: 20

  redis:
    image: redis:7-alpine
    container_name: mixun-redis
    restart: unless-stopped
    ports:
      - "6379:6379"
    volumes:
      - mixun-redis-data:/data
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 5s
      timeout: 3s
      retries: 20

volumes:
  mixun-mysql-data:
  mixun-redis-data:
```

- [ ] **Step 2: 启动容器**

方式 A（Docker）：

```bash
cd /d/mixun/app10-15/app
docker compose up -d
docker compose ps
```

期望：`mixun-mysql` 与 `mixun-redis` 两行，`STATUS` 列均含 `healthy`（可能需等约 20 秒，未 healthy 则重跑 `docker compose ps`）。

方式 B（本机已装服务）：确认 MySQL 与 Redis 在运行，手动建库：

```bash
mysql -uroot -proot -e "CREATE DATABASE IF NOT EXISTS mixun DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_general_ci;"
```

- [ ] **Step 3: 验证两个服务可连通**

```bash
mysql -h127.0.0.1 -P3306 -uroot -proot -e "SELECT VERSION();"
redis-cli -h 127.0.0.1 -p 6379 ping
```

期望：MySQL 输出 `8.0.x`；Redis 输出 `PONG`。

- [ ] **Step 4: 导入表结构**

```bash
cd /d/mixun/app10-15/app
mysql -h127.0.0.1 -P3306 -uroot -proot mixun < db/schema.sql
```

期望：**无任何输出**（无输出即成功）。若报错，记录报错表名与行号，修正 `schema.sql` 后重跑。

- [ ] **Step 5: 验证表数量**

```bash
mysql -h127.0.0.1 -P3306 -uroot -proot -N -e \
  "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='mixun';"
```

期望：

```
116
```

- [ ] **Step 6: 抽查关键表结构**

```bash
mysql -h127.0.0.1 -P3306 -uroot -proot mixun -e "DESC w_user;" | head -5
mysql -h127.0.0.1 -P3306 -uroot -proot mixun -e "DESC m_app_info;" | head -5
```

期望：`w_user` 第一列为 `uid`；`m_app_info` 第一列为 `id` 且 `Extra` 为 `auto_increment`。

- [ ] **Step 7: 提交**

```bash
cd /d/mixun/app10-15/app
git add docker-compose.yml
git commit -m "feat: 新增本地 MySQL8 + Redis7 的 docker-compose 配置"
```

---

## Task 5: 生成 seed.sql（后台配置数据 + 合成演示数据）

RuoYi 后台不灌 `sys_menu` / `sys_dict_*` / `sys_role` 等配置数据就完全不可用。这部分从 `mixun_test.sql` 抽取（纯配置，无用户隐私）；业务演示数据全部手写合成值。

**Files:**
- Create: `app/db/seed.sql`

**Interfaces:**
- Consumes: Task 4 的已建表本地库
- Produces: `app/db/seed.sql`；执行后库中含可登录的后台账号与可演示的业务数据

- [ ] **Step 1: 抽取 RuoYi 后台配置数据**

```bash
cd /d/mixun
grep -E "^INSERT INTO \`(sys_menu|sys_dict_type|sys_dict_data|sys_config|sys_role|sys_role_menu|sys_user|sys_user_role|sys_dept|sys_post)\`" \
  mixun_test.sql > /d/mixun/app10-15/app/db/_sys_seed.tmp
wc -l /d/mixun/app10-15/app/db/_sys_seed.tmp
```

期望：行数 > 0。若为 0，先确认实际格式再调整正则：

```bash
grep -n "INSERT INTO \`sys_menu\`" /d/mixun/mixun_test.sql | head -3
```

- [ ] **Step 2: 检查配置数据里是否混有真实手机号**

```bash
cd /d/mixun/app10-15/app/db
grep -oE '1[3-9][0-9]{9}' _sys_seed.tmp | sort -u | head -20
echo "---- 命中手机号个数: $(grep -oE '1[3-9][0-9]{9}' _sys_seed.tmp | sort -u | wc -l)"
```

期望：命中个数为 `0`。若非 0，逐个查看所在行，把该手机号替换为 `13800000000`。

- [ ] **Step 3: 写入 seed.sql 头部**

创建 `app/db/seed.sql`，内容为：

```sql
-- ============================================================
-- 密询（Mixun）本地开发库 · 种子数据
-- ------------------------------------------------------------
-- 内容：
--   1) RuoYi 后台运行必需的配置数据（菜单/字典/角色/权限），取自测试库备份，不含用户隐私
--   2) 合成的业务演示数据（假用户、假应用配置），全部为编造值
-- 前置：先执行 schema.sql
-- 用法：mysql -uroot -proot mixun < seed.sql
-- 后台默认账号：admin / admin123
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

```

- [ ] **Step 4: 追加配置数据**

```bash
cd /d/mixun/app10-15/app/db
cat _sys_seed.tmp >> seed.sql
rm _sys_seed.tmp
```

- [ ] **Step 5: 追加合成业务数据**

把以下内容追加到 `app/db/seed.sql` 末尾：

```sql

-- ============================================================
-- 合成业务演示数据（全部为编造值，与真实用户无关）
-- ============================================================

DELETE FROM `w_user` WHERE `uid` BETWEEN 10001 AND 10003;
INSERT INTO `w_user` (`uid`, `nickname`, `icon`, `openid`, `openid_mp`, `mixun_id`, `phone`, `unionid`, `share_uid`, `create_time`, `ch`, `register_id`, `reward_count`, `focus_rewards`, `status`) VALUES
(10001, '演示用户01', '/files/avatar/demo1.png', 'mock_openid_10001', 'mock_openid_mp_10001', 'MX10001', '13800000001', 'mock_unionid_10001', NULL, '2026-01-01 10:00:00', 'local', 'reg_10001', 0, 0, 0),
(10002, '演示用户02', '/files/avatar/demo2.png', 'mock_openid_10002', 'mock_openid_mp_10002', 'MX10002', '13800000002', 'mock_unionid_10002', 10001, '2026-01-01 10:05:00', 'local', 'reg_10002', 0, 0, 0),
(10003, '演示用户03', '/files/avatar/demo3.png', 'mock_openid_10003', 'mock_openid_mp_10003', 'MX10003', '13800000003', 'mock_unionid_10003', 10001, '2026-01-01 10:10:00', 'local', 'reg_10003', 0, 0, 0);

DELETE FROM `w_user_info` WHERE `uid` BETWEEN 10001 AND 10003;
INSERT INTO `w_user_info` (`uid`, `nickname`, `icon`, `city`, `sex`, `age`, `mixun_id`, `phone`, `member_level`, `status`, `ip`, `ip_city`, `create_time`, `update_time`, `about_me`, `initialized`) VALUES
(10001, '演示用户01', '/files/avatar/demo1.png', '深圳', 1, 28, 'MX10001', '13800000001', 0, 0, '127.0.0.1', '本地', '2026-01-01 10:00:00', '2026-01-01 10:00:00', '这是一条演示用的个人简介', 1),
(10002, '演示用户02', '/files/avatar/demo2.png', '广州', 2, 25, 'MX10002', '13800000002', 0, 0, '127.0.0.1', '本地', '2026-01-01 10:05:00', '2026-01-01 10:05:00', '这是一条演示用的个人简介', 1),
(10003, '演示用户03', '/files/avatar/demo3.png', '北京', 2, 30, 'MX10003', '13800000003', 0, 0, '127.0.0.1', '本地', '2026-01-01 10:10:00', '2026-01-01 10:10:00', '这是一条演示用的个人简介', 1);

DELETE FROM `m_app_info` WHERE `pkg` = 'com.mixun.local';
INSERT INTO `m_app_info` (`pkg`, `pkg_name`, `wx_app_id`, `wx_app_secret`, `jiguang_key`, `jiguang_secret`,
  `activity_recharge_enabled`, `daily_sign_enabled`, `daily_task_enabled`,
  `init_recharge_diamond_amount`, `init_free_diamond_amount`, `settle_ratio`,
  `create_by`, `create_time`) VALUES
('com.mixun.local', '密询-本地演示', 'CHANGE_ME', 'CHANGE_ME', 'CHANGE_ME', 'CHANGE_ME',
  0, 1, 1, 0, 100, 70, 'seed', '2026-01-01 00:00:00');

SET FOREIGN_KEY_CHECKS = 1;
```

> 说明：`w_user` 与 `w_user_info` 除主键（`uid` / `id`）外所有列均可为 NULL（已用 `DESC` 核实），因此只填演示所需的列。若执行时报某列不存在，用 `DESC w_user;` 比对后删掉该列即可。

- [ ] **Step 6: 执行 seed.sql**

```bash
cd /d/mixun/app10-15/app
mysql -h127.0.0.1 -P3306 -uroot -proot mixun < db/seed.sql
```

期望：**无任何输出**。

- [ ] **Step 7: 验证数据已入库**

```bash
mysql -h127.0.0.1 -P3306 -uroot -proot mixun -N -e "
SELECT 'sys_menu',    COUNT(*) FROM sys_menu
UNION ALL SELECT 'sys_user',    COUNT(*) FROM sys_user
UNION ALL SELECT 'sys_role',    COUNT(*) FROM sys_role
UNION ALL SELECT 'w_user',      COUNT(*) FROM w_user
UNION ALL SELECT 'w_user_info', COUNT(*) FROM w_user_info
UNION ALL SELECT 'm_app_info',  COUNT(*) FROM m_app_info;"
```

期望：`sys_menu` / `sys_user` / `sys_role` 均 > 0；`w_user` ≥ 3；`w_user_info` ≥ 3；`m_app_info` ≥ 1。

- [ ] **Step 8: 确认后台管理员账号存在**

```bash
mysql -h127.0.0.1 -P3306 -uroot -proot mixun -e \
  "SELECT user_id, user_name, status FROM sys_user WHERE user_name='admin';"
```

期望：返回 1 行，`status` 为 `0`（正常）。若无此行，检查 Step 1 的正则是否漏掉了 `sys_user` 的 INSERT。

- [ ] **Step 9: 提交**

```bash
cd /d/mixun/app10-15/app
git add db/seed.sql
git commit -m "feat: 新增种子数据 seed.sql（后台配置数据 + 合成业务演示数据）"
```

---

## Task 6: mixun-api 切本地数据源，移除 ShardingSphere

`mixun-api` 当前通过 `spring.shardingsphere.datasource.ds0` 配置数据源，且给 `m_user_invite_reward` 配了 10 片分表。该表既不在任何备份中，也无任何代码引用（设计文档 §3.3 已核实），ShardingSphere 在本项目中不提供任何价值，直接换回普通 HikariCP。

**Files:**
- Create: `app/mixun/mixun-api/src/main/resources/application-local.yml`
- Modify: `app/mixun/mixun-api/src/main/resources/application.yml`
- Modify: `app/mixun/mixun-api/pom.xml`

**Interfaces:**
- Consumes: Task 5 的本地库（116 表 + 种子数据）
- Produces: `mixun-api` 可用 `--spring.profiles.active=local` 启动并连上本地 MySQL/Redis；产出 `_api-startup-blockers.txt` 供计划二使用

- [ ] **Step 1: 创建 `app/mixun/mixun-api/src/main/resources/application-local.yml`**

```yaml
# 本地开发环境配置
# 启动：mvn spring-boot:run -Dspring-boot.run.profiles=local
# 依赖：本地 MySQL 8（库 mixun，root/root）+ 本地 Redis（无密码）
spring:
  datasource:
    type: com.zaxxer.hikari.HikariDataSource
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/mixun?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
    username: root
    password: root
    hikari:
      minimum-idle: 5
      maximum-pool-size: 20
      idle-timeout: 300000
      max-lifetime: 900000
      connection-timeout: 60000
      connection-test-query: SELECT 1

  redis:
    host: localhost
    port: 6379
    database: 0
    timeout: 10s
    lettuce:
      pool:
        min-idle: 0
        max-idle: 8
        max-active: 8
        max-wait: -1ms

redisson:
  address: redis://localhost:6379
  database: 0
  connection-pool-size: 8
  connection-minimum-idle-size: 0
  pingConnectionInterval: 1000

# ---- 以下第三方能力在本地全部为占位符，将在计划二中替换为本地 SPI 实现 ----
sms:
  validation-time-in-seconds: 120
  access-key-id: CHANGE_ME
  access-key-secret: CHANGE_ME
  sign-name: 本地演示
  template-code-login: CHANGE_ME
  template-code-userinfo: CHANGE_ME
  template-code-withdraw: CHANGE_ME

wx:
  pay:
    notify:
      url: http://localhost:10010/wxpay/callback
    order:
      timeout: 30
  mp:
    appid: CHANGE_ME
    secret: CHANGE_ME
  miniprogram:
    appid: CHANGE_ME
    secret: CHANGE_ME

alipay:
  openApiDomain: https://openapi.alipay.com/gateway.do
  appId: CHANGE_ME
  privateKey: CHANGE_ME
  publicKey: CHANGE_ME
  notifyUrl: http://localhost:10010/alipay/callback
  returnUrl: http://localhost:10010/pay/done
  orderTimeout: 30m
  signType: RSA2

tiktok:
  miniprogram:
    appid: CHANGE_ME
    secret: CHANGE_ME
  pay:
    notify:
      url: http://localhost:10010/tiktokPay/callback
    order:
      timeout: 30

oss:
  accessKey: CHANGE_ME
  accessSecret: CHANGE_ME
  endpoint: CHANGE_ME
  linkDir: link/
  filedir: local/
  imgBucketName: mixun-img
  imgDomain: http://localhost:10010/files/

baidu:
  audit:
    appId: CHANGE_ME
    apiKey: CHANGE_ME
    secretKey: CHANGE_ME

jiguang:
  key: CHANGE_ME
  secret: CHANGE_ME
  privateKey: CHANGE_ME

jpush:
  appkey: CHANGE_ME
  secret: CHANGE_ME

aliface:
  accessKeyId: CHANGE_ME
  accessKeySecret: CHANGE_ME

ip138:
  ipFilePath: ./data/ip.dat
```

- [ ] **Step 1b: 放置 IP 归属地库文件并将其排除出 git**

上面 `ip138.ipFilePath` 指向 `./data/ip.dat`（相对于服务启动目录）。该文件在仓库外且**有 41 MB**，本地需要它，但**绝不能提交进 git**（会严重拖累仓库体积）。

```bash
mkdir -p /d/mixun/app10-15/app/mixun/mixun-api/data
cp "/d/mixun/上线配置/apitest/ip.dat" /d/mixun/app10-15/app/mixun/mixun-api/data/ip.dat
ls -lh /d/mixun/app10-15/app/mixun/mixun-api/data/ip.dat
```

期望：列出 `ip.dat`，大小 `41M`。

随后把它加入 `.gitignore`——在 `app/.gitignore` 末尾追加：

```gitignore

# IP 归属地库（41MB 二进制，本地放置，不入库）
mixun/mixun-api/data/ip.dat
```

- [ ] **Step 1c: 验证 ip.dat 不会被 git 跟踪**

```bash
cd /d/mixun/app10-15/app
git check-ignore -v mixun/mixun-api/data/ip.dat
git status --porcelain | grep 'ip.dat' && echo "错误：ip.dat 仍会被提交" || echo "OK: ip.dat 已被忽略"
```

期望：第一条命令输出 `.gitignore:<行号>:mixun/mixun-api/data/ip.dat	mixun/mixun-api/data/ip.dat`；第二条输出 `OK: ip.dat 已被忽略`。

> 若源文件不存在，把 `application-local.yml` 的 `ip138.ipFilePath` 留空，并在 Task 6 Step 8 观察 `IpLocationUtil` 是否成为启动阻塞项——若是，记入 `_api-startup-blockers.txt`，由计划二把它一并纳入 SPI 化（IP 归属地本质也是一项可插拔的外部能力，缺文件时应能优雅降级）。

- [ ] **Step 2: 修改 `application.yml` 的 profile 与加密开关**

第一处：当前 `spring.application.profiles.active` 写的是自引用的 `${spring.profiles.active}`。把：

```yaml
spring:
  application:
    name: playlet-story-api
    profiles:
      active: ${spring.profiles.active}
```

替换为：

```yaml
spring:
  profiles:
    active: local
  application:
    name: mixun-api
```

第二处：关闭请求体加密，否则 Knife4j 无法直接调用被 `@NeedCrypto` 标注的接口。把：

```yaml
crypto:
  request:
    encrypt:
      # 请求数据是否加密
      enabled: true
```

改为：

```yaml
crypto:
  request:
    encrypt:
      # 请求数据是否加密（本地演示关闭，便于 Knife4j 直接调试）
      enabled: false
```

- [ ] **Step 3: 清除 `application.yml` 中的真实密钥**

删除该文件中的 `sms:`、`wx:`、`baidu:` 三个块（这些已在 `application-local.yml` 中以占位符重新声明）。

`sensitive-secret-key` 改为占位值：

```yaml
sensitive-secret-key: LOCAL_DEMO_SECRET_KEY_32BYTES__
```

- [ ] **Step 4: 从 `pom.xml` 移除 ShardingSphere 依赖**

删除以下整个 `<dependency>` 块：

```xml
        <!--分库分表-->
        <dependency>
            <groupId>org.apache.shardingsphere</groupId>
            <artifactId>sharding-jdbc-spring-boot-starter</artifactId>
        </dependency>
```

- [ ] **Step 5: 验证 local 配置与 pom 中已无 ShardingSphere 残留**

```bash
cd /d/mixun/app10-15/app
grep -rn "shardingsphere\|ShardingSphere\|sharding-jdbc" \
  mixun/mixun-api/src/main/java \
  mixun/mixun-api/src/main/resources/application.yml \
  mixun/mixun-api/src/main/resources/application-local.yml \
  mixun/mixun-api/pom.xml 2>/dev/null
echo "---- 命中行数: $(grep -rn 'shardingsphere\|ShardingSphere\|sharding-jdbc' mixun/mixun-api/src/main/java mixun/mixun-api/src/main/resources/application.yml mixun/mixun-api/src/main/resources/application-local.yml mixun/mixun-api/pom.xml 2>/dev/null | wc -l)"
```

期望：命中行数为 `0`。

> `application-dev.yml` 与 `application-prod.yml` 中仍有 ShardingSphere 配置，属于**已知遗留**，由计划三统一处理。本步不检查它们。

- [ ] **Step 6: 编译**

```bash
cd /d/mixun/app10-15/app/mixun
mvn -q -pl mixun-api -am clean install -DskipTests
```

期望：以 `BUILD SUCCESS` 结束。若因 ShardingSphere 类找不到而失败，回到 Step 5 定位引用点。

- [ ] **Step 7: 启动并观察数据源是否就绪**

```bash
cd /d/mixun/app10-15/app/mixun
mvn -pl mixun-api spring-boot:run -Dspring-boot.run.profiles=local 2>&1 | tee /tmp/api-start.log
```

观察 60 秒后 `Ctrl+C` 终止，然后：

```bash
grep -E "HikariPool-1 - Start completed|Started ApiServiceApplication|APPLICATION FAILED TO START" /tmp/api-start.log
```

期望：**至少看到** `HikariPool-1 - Start completed`，说明数据源已连上本地 MySQL。

> **重要**：本 Task 的验收标准**仅到"数据源连通"**。此时 Kafka、OSS、支付宝等外部依赖仍未处理，应用**很可能仍无法完整启动**（会看到 `APPLICATION FAILED TO START` 或 Bean 创建异常）。这是**预期内**的，由计划二逐个解决。

- [ ] **Step 8: 记录启动失败的 Bean 清单（计划二的输入）**

```bash
cd /d/mixun/app10-15/app
grep -E "Error creating bean with name|Caused by:|Unable to connect|Failed to configure|APPLICATION FAILED TO START" /tmp/api-start.log \
  | head -40 > docs/superpowers/plans/_api-startup-blockers.txt
cat docs/superpowers/plans/_api-startup-blockers.txt
```

期望：文件生成。内容为空说明应用已完整启动（是好事）；有内容则**这份清单是计划二任务拆分的直接依据**。

- [ ] **Step 9: 提交**

```bash
cd /d/mixun/app10-15/app
git add mixun/mixun-api/src/main/resources/application.yml \
        mixun/mixun-api/src/main/resources/application-local.yml \
        mixun/mixun-api/pom.xml \
        .gitignore \
        docs/superpowers/plans/_api-startup-blockers.txt
git commit -m "refactor: mixun-api 切换本地数据源，移除 ShardingSphere 与线上密钥"
git show --stat HEAD | grep -c 'ip.dat' | grep -q '^0$' && echo "OK: 本次提交未包含 ip.dat" || echo "错误：ip.dat 被提交了，请 git reset 后修正 .gitignore"
```

---

## Task 7: mixun-admin 修复 profile 缺陷并切本地

`mixun-admin/application.yml` 第 68 行写着 `spring.profiles.active: druid`，但 `application-druid.yml` **并不存在**（只有 `application-dev.yml` 与 `application-prod.yml`），数据源配置根本加载不到。`application-dev.yml` 本身已指向 localhost，复制改名为 `local` 即可复用。

**Files:**
- Create: `app/mixun/mixun-admin/src/main/resources/application-local.yml`
- Modify: `app/mixun/mixun-admin/src/main/resources/application.yml`

**Interfaces:**
- Consumes: Task 5 的本地库
- Produces: `mixun-admin` 可启动并响应请求

- [ ] **Step 1: 基于 dev 创建 local profile**

```bash
cd /d/mixun/app10-15/app/mixun/mixun-admin/src/main/resources
cp application-dev.yml application-local.yml
```

- [ ] **Step 2: 清理 `application-local.yml` 中注释掉的线上连接串**

删除第 12–20 行那 4 组被注释的线上数据库地址与账号密码（含 `116.204.119.111`、`pc-wz900n5163hwoi0c5.rwlb.rds.aliyuncs.com`、`mixun-pdb.rwlb.rds.aliyuncs.com` 及对应用户名密码）。修改后 `spring.datasource.druid.master` 块应为：

```yaml
            # 主库数据源
            master:
                url: jdbc:mysql://localhost:3306/mixun?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true
                username: root
                password: root
```

> 注意：原值 `useSSL=true` 改为 `false`，并补 `allowPublicKeyRetrieval=true`，否则 MySQL 8 + 本地无 SSL 环境会连不上。

- [ ] **Step 3: 修改 `application.yml` 的激活 profile**

把第 68 行：

```yaml
    active: druid
```

改为：

```yaml
    active: local
```

- [ ] **Step 4: 移除 `application.yml` 末尾的提现密钥**

删除整个 `withdraw:` 块（含 `appId`、`privateKey` 及三个 `.crt` 证书路径），替换为：

```yaml
# 提现渠道配置（本地为占位符，实际实现将在计划二中替换为 MockTransferGateway）
withdraw:
  appId: CHANGE_ME
  privateKey: CHANGE_ME
  appCertPath: CHANGE_ME
  alipayPublicCertPath: CHANGE_ME
  rootCertPath: CHANGE_ME
```

- [ ] **Step 5: 编译**

```bash
cd /d/mixun/app10-15/app/mixun
mvn -q -pl mixun-admin -am clean install -DskipTests
```

期望：`BUILD SUCCESS`。

- [ ] **Step 6: 启动**

```bash
cd /d/mixun/app10-15/app/mixun
mvn -pl mixun-admin spring-boot:run 2>&1 | tee /tmp/admin-start.log &
sleep 90
grep -E "Started RuoYiApplication|Tomcat started on port|APPLICATION FAILED TO START" /tmp/admin-start.log
```

期望：看到 `Tomcat started on port(s): 10020` 与 `Started RuoYiApplication`。

- [ ] **Step 7: 验证后台接口可访问**

服务保持运行，执行：

```bash
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:10020/api/captchaImage
```

期望：输出 `200`。（RuoYi 的验证码接口，无需登录即可访问；能返回 200 说明 Spring 上下文、数据源、Redis 全部正常。）

验证完毕后停止服务：

```bash
kill %1 2>/dev/null || true
```

- [ ] **Step 8: 提交**

```bash
cd /d/mixun/app10-15/app
git add mixun/mixun-admin/src/main/resources/application.yml \
        mixun/mixun-admin/src/main/resources/application-local.yml
git commit -m "fix: 修复 mixun-admin 激活不存在的 druid profile，切换 local 并清理线上密钥"
```

---

## Task 8: netty-chat 切本地配置

`netty-chat/application-local.yml` 当前指向阿里云 RDS、腾讯云 CKafka 与阿里云 OSS。本 Task 只切数据源与 Redis，**Kafka 配置保留占位**（彻底下线属于计划二，现在直接删会导致 `KafkaTemplate` Bean 缺失而启动失败）。

**Files:**
- Modify: `app/netty-chat/src/main/resources/application-local.yml`

**Interfaces:**
- Consumes: Task 5 的本地库
- Produces: `netty-chat` 配置中无任何线上凭据，数据源与 Redis 指向 localhost

- [ ] **Step 1: 数据源改本地**

把 `spring.datasource` 块替换为：

```yaml
  datasource:
      url: jdbc:mysql://localhost:3306/mixun?autoReconnect=true&useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&zeroDateTimeBehavior=CONVERT_TO_NULL&allowPublicKeyRetrieval=true
      username: root
      password: root
      driver-class-name: com.mysql.cj.jdbc.Driver
```

（原配置指向 `mixun-pdb.rwlb.rds.aliyuncs.com` 的 `mixun` 库、账号 `mxpdb`——全部移除。）

- [ ] **Step 2: 连接池调成本地合理值**

`spring.hikari` 的 `maximum-pool-size: 256` 对本地过大，改为：

```yaml
  hikari:
      type: com.zaxxer.hikari.HikariDataSource
      pool-name: Mixun_HikariCP
      minimum-idle: 2
      idle-timeout: 600000
      maximum-pool-size: 20
      auto-commit: true
      max-lifetime: 1800000
      connection-timeout: 30000
      connection-test-query: SELECT 1
```

- [ ] **Step 3: 删除 RabbitMQ 死配置**

`netty-chat` 的 RabbitMQ Java 代码已全部注释（`MsgProducer` / `RabbitConfig` / `MsgReceiver` 等），配置块是死配置。删除整个 `spring.rabbitmq` 块。

- [ ] **Step 4: Kafka 凭据换成本地占位**

删除 SASL 认证段落（腾讯云账号密码），把 `spring.kafka` 块替换为：

```yaml
  # 渠道kafka（将在计划二中彻底移除，此处仅保留占位以维持 Bean 装配）
  kafka:
    bootstrap-servers: localhost:9092
    producer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.apache.kafka.common.serialization.StringSerializer
      acks: 1
      retries: 0
      properties:
        linger.ms: 100
        max.block.ms: 2000
    consumer:
      key-serializer: org.apache.kafka.common.serialization.StringSerializer
      value-serializer: org.apache.kafka.common.serialization.StringSerializer
      enable-auto-commit: false
      max-poll-records: 50
      auto-offset-reset: latest
```

> `max.block.ms: 2000` 很关键：Kafka 生产者默认连不上会阻塞 60 秒，设成 2 秒可让本地发消息快速失败而不卡死 WebSocket 线程。

- [ ] **Step 5: OSS 换成占位符**

```yaml
oss:
  accessKey: CHANGE_ME
  accessSecret: CHANGE_ME
  endpoint: CHANGE_ME
  linkDir: link/
  filedir: local/
  imgBucketName: mixun-img
  imgDomain: http://localhost:10010/files/
```

- [ ] **Step 6: 验证配置文件中已无线上凭据**

```bash
cd /d/mixun/app10-15/app
grep -nE "aliyuncs|tencentcloud|mxpdb|mxwww|LTAI|ckafka" netty-chat/src/main/resources/application-local.yml
echo "---- 命中行数: $(grep -cE 'aliyuncs|tencentcloud|mxpdb|mxwww|LTAI|ckafka' netty-chat/src/main/resources/application-local.yml)"
```

期望：命中行数为 `0`。

- [ ] **Step 7: 验证配置中的连接串确实可用**

`netty-chat` 仍是 Java 8 项目（技术栈统一属于计划三），本步不启动服务，只验证连接串有效：

```bash
mysql -h127.0.0.1 -P3306 -uroot -proot mixun -N -e \
  "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='mixun';"
redis-cli -h 127.0.0.1 -p 6379 ping
```

期望：依次输出 `116` 和 `PONG`。

- [ ] **Step 8: 提交**

```bash
cd /d/mixun/app10-15/app
git add netty-chat/src/main/resources/application-local.yml
git commit -m "refactor: netty-chat 数据源切本地，移除 RabbitMQ 死配置与线上凭据"
```

---

## Task 9: 清理过期 SQL、编写 db/README.md、里程碑验收

**Files:**
- Delete: `app/mixun/sql/mixun.sql`、`app/mixun/sql/mixun1.sql`、`app/mixun/sql/quartz.sql`、`app/mixun/sql/ry_20220822.sql`
- Create: `app/db/README.md`

**Interfaces:**
- Consumes: Task 1–8 全部产物
- Produces: 计划一里程碑达成；`app/db/` 成为唯一的数据库真相来源

- [ ] **Step 1: 确认旧 SQL 无人引用**

```bash
cd /d/mixun/app10-15/app
grep -rn "sql/mixun\|sql/quartz\|ry_20220822" --include=*.java --include=*.xml --include=*.yml . 2>/dev/null | grep -v node_modules | grep -v '/target/'
echo "---- 命中行数: $(grep -rn 'sql/mixun\|sql/quartz\|ry_20220822' --include=*.java --include=*.xml --include=*.yml . 2>/dev/null | grep -v node_modules | grep -v '/target/' | wc -l)"
```

期望：命中行数为 `0`。

- [ ] **Step 2: 删除过期 SQL**

```bash
cd /d/mixun/app10-15/app
git rm -r mixun/sql
```

期望：输出 4 行 `rm 'mixun/sql/...'`。

- [ ] **Step 3: 创建 `app/db/README.md`**

````markdown
# 本地数据库初始化

本目录是本项目**唯一**的数据库真相来源。

| 文件 | 内容 |
|---|---|
| `schema.sql` | 全部 116 张表的建表语句 |
| `seed.sql` | RuoYi 后台配置数据 + 合成的业务演示数据 |

## 前置：启动 MySQL 与 Redis

**方式 A — Docker（推荐）**

```bash
cd ..                # 切到 app/ 目录
docker compose up -d
docker compose ps    # 等两个容器都变成 healthy
```

**方式 B — 本机已装 MySQL 8 / Redis**

确认 MySQL 监听 3306（root/root）、Redis 监听 6379（无密码），然后建库：

```bash
mysql -uroot -proot -e "CREATE DATABASE IF NOT EXISTS mixun DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_general_ci;"
```

## 初始化

```bash
mysql -h127.0.0.1 -P3306 -uroot -proot mixun < schema.sql
mysql -h127.0.0.1 -P3306 -uroot -proot mixun < seed.sql
```

## 验证

```bash
mysql -h127.0.0.1 -P3306 -uroot -proot -N -e \
  "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='mixun';"
# 期望输出：116
```

## 默认账号

| 用途 | 账号 | 密码 |
|---|---|---|
| 后台管理（`mixun-admin`） | `admin` | `admin123` |
| 演示 C 端用户 | uid `10001` / `10002` / `10003`，手机号 `13800000001` ~ `13800000003` | 验证码在计划二接入本地短信 SPI 后固定为 `1111` |

## 表结构的来源

- 其中 106 张表来自测试库备份的建表语句。
- 另外 10 张（`m_app_info`、`m_app_area`、`m_app_update`、`m_app_wx_pay_info`、`m_user_ext_info`、`m_user_wx_info`、`w_chat_circle_online_records`、`w_nearby_talk_group`、`w_user_ad`、`w_user_search_record`）在备份中缺失，由 `mixun-entity` 的实体类反推生成，字段类型按 Java 类型保守映射。若运行时出现字段不匹配，以实体类为准修正 `schema.sql`。
- 还有 6 张实体（`m_user_device_blacklist`、`m_user_device_white`、`m_user_idcard_blacklist`、`m_user_invite_reward`、`m_user_login_record`、`m_user_mobile_blacklist`）经引用分析确认为死代码，未建表，将在计划三中连同实体类一并删除。

## 数据来源与隐私

本目录**不含任何生产数据**。`seed.sql` 中的用户、手机号、openid 全部为编造值。

## 其他本地依赖：IP 归属地库

`mixun-api` 的 IP 归属地功能需要一个 41 MB 的二进制库文件。该文件**因体积过大未纳入版本控制**，需手动放置到：

```
app/mixun/mixun-api/data/ip.dat
```

没有这个文件时该功能不可用，但不影响其余功能演示。
````

- [ ] **Step 4: 端到端复验——从零重建数据库**

验证 `schema.sql` + `seed.sql` 在全新库上可重复执行：

```bash
cd /d/mixun/app10-15/app
mysql -h127.0.0.1 -P3306 -uroot -proot -e "DROP DATABASE IF EXISTS mixun_verify; CREATE DATABASE mixun_verify DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_general_ci;"
mysql -h127.0.0.1 -P3306 -uroot -proot mixun_verify < db/schema.sql
mysql -h127.0.0.1 -P3306 -uroot -proot mixun_verify < db/seed.sql
echo "表数: $(mysql -h127.0.0.1 -P3306 -uroot -proot -N -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='mixun_verify';")"
echo "演示用户数: $(mysql -h127.0.0.1 -P3306 -uroot -proot -N -e "SELECT COUNT(*) FROM mixun_verify.w_user;")"
mysql -h127.0.0.1 -P3306 -uroot -proot -e "DROP DATABASE mixun_verify;"
```

期望：

```
表数: 116
演示用户数: 3
```

且全程无报错。

- [ ] **Step 5: 密钥残留扫描**

```bash
cd /d/mixun/app10-15/app
FILES="mixun/mixun-api/src/main/resources/application.yml \
mixun/mixun-api/src/main/resources/application-local.yml \
mixun/mixun-admin/src/main/resources/application.yml \
mixun/mixun-admin/src/main/resources/application-local.yml \
netty-chat/src/main/resources/application-local.yml"
PAT="LTAI[0-9A-Za-z]{10,}|aliyuncs\.com|ckafka|tencentcloudmq|mxwwwpdb|Mixun@88|Mixun008|yxrl\.cc"
echo "=== 命中明细 ==="
grep -rnE "$PAT" $FILES 2>/dev/null
echo "---- 命中行数: $(grep -rhE "$PAT" $FILES 2>/dev/null | wc -l)"
```

期望：命中行数为 `0`。

> `application-dev.yml` 与 `application-prod.yml` 中仍有大量密钥，属**已知遗留**，由计划三统一处理为占位符模板。

- [ ] **Step 6: 提交**

```bash
cd /d/mixun/app10-15/app
git add db/README.md
git add -u
git commit -m "chore: 删除 2023 年过期 SQL 快照，新增 db/README 初始化说明"
git log --oneline master..refactor/local
```

期望：列出本计划产生的 8~9 条提交。

---

## 里程碑验收

全部 Task 完成后逐条核对：

| # | 验收项 | 验证方式 | 期望 |
|---|---|---|---|
| M1 | 本地库 `mixun` 有 116 张表 | `SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='mixun'` | `116` |
| M2 | 后台管理员账号可用 | `SELECT user_name FROM sys_user WHERE user_name='admin'` | 1 行 |
| M3 | `mixun-admin` 启动成功并响应请求 | `curl -o /dev/null -w "%{http_code}" http://localhost:10020/api/captchaImage` | `200` |
| M4 | `mixun-api` 数据源连通 | 启动日志含 `HikariPool-1 - Start completed` | 命中 |
| M5 | ShardingSphere 已从 api 移除 | `grep -c sharding mixun/mixun-api/pom.xml` | `0` |
| M6 | 新增/修改的配置文件无线上凭据 | Task 9 Step 5 | 命中行数 `0` |
| M7 | 数据库可从零重建 | Task 9 Step 4 | 无报错，输出 116 / 3 |
| M8 | 改动都在 `refactor/local` 分支，`master` 未被污染 | `git branch --show-current` | `refactor/local` |

---

## 本计划的边界与后续

**本计划结束时项目处于什么状态：**

- ✅ 数据库地基完备，可从零重建
- ✅ `mixun-admin` 完整可用（能启动、能响应）
- ⚠️ `mixun-api` **数据源已通但很可能仍无法完整启动**——Kafka/OSS/支付宝/极光等外部依赖未处理
- ⚠️ `netty-chat` 仍是 Java 8 技术栈，本计划未验证其启动

**后续计划：**

| 计划 | 覆盖设计文档章节 | 目标 |
|---|---|---|
| **计划二：外部能力 SPI 化与 Kafka 下线** | §5 阶段 3–4 | 依据 Task 6 Step 8 产出的 `_api-startup-blockers.txt`，逐个落地 7 个 SPI 与三方登录 Mock，拆除 Kafka 两处用途。目标：`mixun-api` 完整启动，Knife4j 走通完整演示链路 |
| **计划三：技术栈统一与清理** | §5 阶段 5–6 | `netty-chat` 升级 Java 17 + Boot 2.7.5 并入主 Maven 反应堆；删 6 个死实体、清云 SDK 依赖、处理 `dev`/`prod` profile 残留密钥、写仓库 README |

**计划二必须在本计划 Task 6 Step 8 完成后才能编写**——那份启动失败清单是它的任务拆分依据。
