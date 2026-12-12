-- 仅PaiFlow开源版界面偏好；不得用作套餐、容量、付费或RuoYi授权依据。
-- 安装于业务库；不自动执行。回退前应先部署不读取该字段的旧程序。
ALTER TABLE paiflow_user_preference
  ADD COLUMN enterprise_service_type TINYINT NOT NULL DEFAULT 0 COMMENT '界面偏好：0未选择，1团队，2企业',
  ADD CONSTRAINT ck_paiflow_preference_edition CHECK (enterprise_service_type IN (0,1,2));
-- 回退（人工核对后执行）：
-- ALTER TABLE paiflow_user_preference DROP CHECK ck_paiflow_preference_edition, DROP COLUMN enterprise_service_type;
