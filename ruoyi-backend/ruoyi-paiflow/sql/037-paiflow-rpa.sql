-- RPA 助手元数据归中心；凭据只存托管引用，不复制原明文字段表。不自动执行。
CREATE TABLE paiflow_rpa_assistant (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 space_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL, platform_id BIGINT NOT NULL,
 assistant_name VARCHAR(128) NOT NULL, icon VARCHAR(2048) NOT NULL DEFAULT '',
 remarks VARCHAR(2000) NOT NULL DEFAULT '', credential_ref VARCHAR(256) NOT NULL,
 status TINYINT NOT NULL DEFAULT 1, revision BIGINT NOT NULL DEFAULT 0,
 deleted TINYINT NOT NULL DEFAULT 0,
 active_name VARCHAR(128) GENERATED ALWAYS AS (IF(deleted=0,assistant_name,NULL)) STORED,
 create_time DATETIME(3) NOT NULL, update_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_rpa_name(space_id,active_name),
 KEY ix_paiflow_rpa_owner(owner_user_id,space_id,deleted),
 CONSTRAINT ck_paiflow_rpa_status CHECK(status IN (0,1)),
 CONSTRAINT ck_paiflow_rpa_deleted CHECK(deleted IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
