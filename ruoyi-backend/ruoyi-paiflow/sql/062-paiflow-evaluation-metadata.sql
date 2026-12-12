-- 原effect_eval_set/版本/样本元数据；不建立训练或评测执行系统，不执行SQL或外部评测。
CREATE TABLE paiflow_eval_set (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, workflow_id BIGINT NOT NULL, space_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL,
 source_instance VARCHAR(128) NOT NULL, legacy_uid VARCHAR(255) NOT NULL, legacy_id BIGINT NOT NULL, legacy_workflow_id BIGINT NOT NULL, source_hash CHAR(64) NOT NULL,
 name VARCHAR(255) NOT NULL, description TEXT NOT NULL, current_ver VARCHAR(128) NULL, ver_count INT NOT NULL,
 deleted TINYINT NOT NULL, create_time DATETIME(3) NOT NULL, update_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_eval_source(source_instance,legacy_uid,legacy_id), KEY ix_paiflow_eval_workflow(workflow_id,space_id),
 CONSTRAINT ck_paiflow_eval_deleted CHECK(deleted IN(0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_eval_set_version (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, eval_set_id BIGINT NOT NULL, legacy_id BIGINT NOT NULL,
 ver VARCHAR(128) NOT NULL, description TEXT NOT NULL, filename VARCHAR(255) NULL, storage_ref VARCHAR(128) NULL,
 deleted TINYINT NOT NULL, basic_ver TINYINT NULL, create_time DATETIME(3) NOT NULL, update_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_eval_version_source(eval_set_id,legacy_id),
 CONSTRAINT ck_paiflow_eval_ver_deleted CHECK(deleted IN(0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_eval_set_data (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, eval_set_ver_id BIGINT NOT NULL, legacy_id BIGINT NOT NULL,
 seq INT NOT NULL, question LONGTEXT NOT NULL, expected_answer LONGTEXT NULL, source_sid VARCHAR(128) NULL,
 deleted TINYINT NOT NULL, auto_add TINYINT NOT NULL, source INT NULL, create_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_eval_data_source(eval_set_ver_id,legacy_id),
 CONSTRAINT ck_paiflow_eval_data_flags CHECK(deleted IN(0,1) AND auto_add IN(0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_workflow_eval_state (
 workflow_id BIGINT NOT NULL PRIMARY KEY, space_id BIGINT NOT NULL, first_time TINYINT NULL,
 update_by BIGINT NOT NULL, update_time DATETIME(3) NOT NULL,
 CONSTRAINT ck_paiflow_eval_first_time CHECK(first_time IS NULL OR first_time IN(0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
