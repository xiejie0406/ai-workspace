-- 密询业务结构兼容候选，供主会话审查后在已批准的ry-vue执行；本模块不自动运行。
-- 前提：已备份目标库；已安全导入批准的原业务表结构；逐列INFORMATION_SCHEMA预检仅执行缺失项。
-- MySQL 8.0 ALTER ADD COLUMN不是重复运行幂等语句，不能不预检整文件重复执行。
-- 不建库、不DROP、不UPDATE历史行、不导入任何配置凭据、不覆盖任何若依平台表。
-- 类型依据：当前实体Java Long->BIGINT，Integer->INT，Date->DATETIME，未知长度正文->TEXT。
-- 新列均NULL，保留历史未知状态；不得以默认0/1凭空赋予会员次数、禁言状态或认证结果。

-- AppSmsTestMobile继承SuperEntityWithOperator；后台现有CRUD会读取/填写这4个审计字段。
ALTER TABLE `w_app_sms_test_mobile`
  ADD COLUMN `create_by` VARCHAR(255) NULL COMMENT '密询后台创建者',
  ADD COLUMN `create_time` DATETIME NULL COMMENT '密询后台创建时间',
  ADD COLUMN `update_by` VARCHAR(255) NULL COMMENT '密询后台更新者',
  ADD COLUMN `update_time` DATETIME NULL COMMENT '密询后台更新时间';

-- SingleBottleUser是MP全字段查询模型；当前源码未定义旧行这两个值的重建规则。
ALTER TABLE `w_single_bottle_user`
  ADD COLUMN `status` INT NULL COMMENT '来源未提供的状态，保留未知',
  ADD COLUMN `member_times` INT NULL COMMENT '来源未提供的会员次数，不能赠送默认次数';

-- User模型及其MP全字段查询需要；旧行没有证据可推断禁言/发言状态或解封日期。
ALTER TABLE `w_user`
  ADD COLUMN `unlock_time` DATETIME NULL COMMENT '解封时间，未知留空',
  ADD COLUMN `gag_status` INT NULL COMMENT '禁言状态，未知留空',
  ADD COLUMN `talk_status` INT NULL COMMENT '发言状态，未知留空';

-- UserComplainInfo.relatedId为Long，不能用INT截断雪花ID，也不伪造跨业务外键。
ALTER TABLE `w_user_complain_info`
  ADD COLUMN `related_id` BIGINT NULL COMMENT '投诉关联业务记录ID';

-- Userinfo.personalSign为String，无可确认长度约束；TEXT避免迁移时任意截断内容。
ALTER TABLE `w_user_info`
  ADD COLUMN `personal_sign` TEXT NULL COMMENT '个性签名';

-- 唯一已证实活跃的缺表：NearbyTalkApi.add/modify/delete/queryTalkGroup及分组内容维护。
-- NearbyTalkGroup@TableId AUTO + Long id/uid；talk_ids保存JSON数组字符串，不改为另一套关系。
-- uid查询列表使用普通复合索引，主键仍独立id；不加未经历史规则证明的唯一约束。
CREATE TABLE `w_nearby_talk_group` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '分组ID',
  `uid` BIGINT NOT NULL COMMENT '所属密询会员UID',
  `talk_ids` LONGTEXT NULL COMMENT '原协议的说说ID数组字符串',
  `group_name` TEXT NULL COMMENT '分组名称，沿用当前无长度契约',
  PRIMARY KEY (`id`),
  KEY `idx_mixun_talk_group_uid_id` (`uid`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='密询会员说说分组';

-- 其余15个缺失模型表不据实体存在就创建：
-- m_app_area/m_app_info/m_app_update/m_app_wx_pay_info/m_user_device_blacklist/m_user_device_white/
-- m_user_ext_info/m_user_idcard_blacklist/m_user_invite_reward/m_user_login_record/m_user_mobile_blacklist/
-- m_user_wx_info/w_chat_circle_online_records/w_user_ad/w_user_search_record。
-- 理由和调用链分类见项目证据/数据库迁移/结构分析.json.compatibilityReview。
-- 原sys_token包含厂商凭据而非会员会话；没有已证明需要的活跃缓存写入链，不在此造同名表。
-- 其他新技术表分别使用mixun-local-event.sql与mixun-chat-delivery.sql，不重复在此声明。
