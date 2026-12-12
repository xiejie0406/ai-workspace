-- 原ModelCustomCategory/ModelCommon元数据迁移。只交付源码，不执行真实数据库导入。
CREATE TABLE IF NOT EXISTS paiflow_model_custom_category (
 id BIGINT NOT NULL AUTO_INCREMENT,space_id BIGINT NOT NULL,owner_user_id BIGINT NOT NULL,
 dimension_key VARCHAR(40) NOT NULL,parent_category_id BIGINT NOT NULL,name VARCHAR(200) NOT NULL,
 name_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 PRIMARY KEY(id),UNIQUE KEY uk_model_custom_name(space_id,owner_user_id,dimension_key,name_hash),
 CONSTRAINT ck_model_custom_dimension CHECK(dimension_key IN ('modelCategory','modelScenario'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS paiflow_model_category_binding (
 model_version_id BIGINT NOT NULL,model_id BIGINT NOT NULL,space_id BIGINT NOT NULL,
 dimension_key VARCHAR(40) NOT NULL,source_kind VARCHAR(10) NOT NULL,category_id BIGINT NOT NULL,
 PRIMARY KEY(model_version_id,dimension_key,source_kind,category_id),
 CONSTRAINT ck_model_category_source CHECK(source_kind IN ('SYSTEM','CUSTOM'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS paiflow_model_common_source (
 id BIGINT NOT NULL AUTO_INCREMENT,source_instance VARCHAR(128) NOT NULL,legacy_id BIGINT NOT NULL,
 legacy_owner_uid VARCHAR(128),mapped_owner_user_id BIGINT,source_json LONGTEXT NOT NULL,source_hash CHAR(64) NOT NULL,
 model_id BIGINT NOT NULL,model_version_id BIGINT NOT NULL,model_revision BIGINT NOT NULL,space_id BIGINT NOT NULL,
 imported_by BIGINT NOT NULL,create_time DATETIME NOT NULL,
 PRIMARY KEY(id),UNIQUE KEY uk_model_common_source(source_instance,legacy_id),
 CONSTRAINT ck_model_common_binding CHECK(legacy_id>0 AND model_id>0 AND model_version_id>0 AND model_revision>=0 AND space_id>0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
