-- 单Repo只读授权，不授源空间成员，不复制Repo，不执行旧数据导入。
CREATE TABLE IF NOT EXISTS paiflow_knowledge_acl (
 id BIGINT NOT NULL AUTO_INCREMENT,source_repo_id BIGINT NOT NULL,source_space_id BIGINT NOT NULL,source_owner_user_id BIGINT NOT NULL,
 target_user_id BIGINT NOT NULL,target_run_space_id BIGINT NOT NULL DEFAULT 0,
 state VARCHAR(16) NOT NULL,revision BIGINT NOT NULL DEFAULT 0,create_time DATETIME NOT NULL,update_time DATETIME NOT NULL,
 PRIMARY KEY(id),UNIQUE KEY uk_knowledge_acl(source_repo_id,target_user_id,target_run_space_id),
 CONSTRAINT ck_knowledge_acl CHECK(source_repo_id>0 AND source_space_id>0 AND source_owner_user_id>0 AND target_user_id>0 AND target_run_space_id>=0 AND revision>=0 AND state IN ('ACTIVE','REVOKED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS paiflow_knowledge_acl_source (
 source_instance VARCHAR(128) NOT NULL,legacy_id BIGINT NOT NULL,legacy_owner_uid VARCHAR(128) NOT NULL,legacy_target_uid VARCHAR(128) NOT NULL,
 acl_id BIGINT NOT NULL,source_hash CHAR(64) NOT NULL,imported_by BIGINT NOT NULL,create_time DATETIME NOT NULL,
 PRIMARY KEY(source_instance,legacy_id),CONSTRAINT ck_knowledge_acl_source CHECK(legacy_id>0 AND acl_id>0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
