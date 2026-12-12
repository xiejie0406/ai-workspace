-- 仅迁移源码，不执行。DatasetInfo与Repo保留独立主键空间；禁止按数值相等猜测来源。
CREATE TABLE paiflow_dataset_info (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, space_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL,
 name VARCHAR(255) NOT NULL, description TEXT NOT NULL, file_num INT NOT NULL,
 status INT NOT NULL, source_instance VARCHAR(128) NOT NULL, legacy_uid VARCHAR(255) NOT NULL, legacy_id BIGINT NOT NULL, legacy_index VARCHAR(512) NOT NULL, revision BIGINT NOT NULL DEFAULT 0,
 create_time DATETIME(3) NOT NULL, update_time DATETIME(3) NOT NULL,
 KEY ix_paiflow_dataset_owner(space_id,owner_user_id,status),
 CONSTRAINT ck_paiflow_dataset_status CHECK (status IN (-1,0,1,2,3)),
 CONSTRAINT ck_paiflow_dataset_files CHECK (file_num>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_knowledge_source_mapping (
 source_instance VARCHAR(128) NOT NULL, legacy_uid VARCHAR(255) NOT NULL, source_kind VARCHAR(32) NOT NULL,
 legacy_id BIGINT NOT NULL, target_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL, space_id BIGINT NOT NULL,
 source_hash CHAR(64) NOT NULL, create_time DATETIME(3) NOT NULL,
 PRIMARY KEY(source_instance,legacy_uid,source_kind,legacy_id),
 CONSTRAINT ck_paiflow_knowledge_source_kind CHECK(source_kind IN ('DATASET_INFO','REPO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_agent_knowledge_binding (
 agent_id BIGINT NOT NULL, source_kind VARCHAR(32) NOT NULL, resource_id BIGINT NOT NULL,
 resource_revision BIGINT NOT NULL, space_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL,
 dataset_index_snapshot VARCHAR(512) NOT NULL, binding_order INT NOT NULL, create_time DATETIME(3) NOT NULL,
 PRIMARY KEY(agent_id,source_kind,resource_id),
 KEY ix_paiflow_agent_knowledge_resource(source_kind,resource_id),
 CONSTRAINT ck_paiflow_agent_knowledge_kind CHECK(source_kind IN ('DATASET_INFO','REPO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
