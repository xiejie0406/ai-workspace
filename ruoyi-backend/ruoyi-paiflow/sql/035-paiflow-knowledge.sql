-- PaiFlow 知识中心业务表；复用既有业务 MySQL。仅提供迁移脚本，不自动执行。
CREATE TABLE paiflow_knowledge_repo (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 space_id BIGINT NOT NULL,
 owner_user_id BIGINT NOT NULL,
 name VARCHAR(255) NOT NULL,
 tags_json LONGTEXT NULL,
 description VARCHAR(2000) NOT NULL,
 icon VARCHAR(1024) NOT NULL,
 color VARCHAR(128) NOT NULL,
 embedded_model VARCHAR(255) NOT NULL,
 index_type VARCHAR(128) NOT NULL,
 tag VARCHAR(128) NOT NULL,
 enabled TINYINT NOT NULL DEFAULT 1,
 visibility INT NOT NULL DEFAULT 0,
 enable_audit TINYINT NOT NULL DEFAULT 0,
 is_top TINYINT NOT NULL DEFAULT 0,
 revision BIGINT NOT NULL DEFAULT 0,
 deleted TINYINT NOT NULL DEFAULT 0,
 create_time DATETIME NOT NULL,
 update_time DATETIME NOT NULL,
 KEY ix_knowledge_space(space_id,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_knowledge_file (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 repo_id BIGINT NOT NULL,
 parent_id BIGINT NOT NULL DEFAULT 0,
 name VARCHAR(255) NOT NULL,
 tags_json LONGTEXT NULL,
 source_id VARCHAR(128) NOT NULL,
 index_document_id VARCHAR(128) NOT NULL DEFAULT '',
 type VARCHAR(128) NOT NULL,
 size BIGINT NOT NULL DEFAULT 0,
 content LONGTEXT NOT NULL,
 is_file TINYINT NOT NULL,
 status INT NOT NULL DEFAULT 0,
 enabled TINYINT NOT NULL DEFAULT 1,
 state VARCHAR(32) NOT NULL,
 reason VARCHAR(2000) NOT NULL,
 slice_config TEXT NOT NULL,
 revision BIGINT NOT NULL DEFAULT 0,
 deleted TINYINT NOT NULL DEFAULT 0,
 create_time DATETIME NOT NULL,
 update_time DATETIME NOT NULL,
 UNIQUE KEY uk_knowledge_source(source_id), KEY ix_knowledge_file_repo(repo_id,parent_id,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_knowledge_chunk (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 repo_id BIGINT NOT NULL,
 file_id BIGINT NOT NULL,
 content LONGTEXT NOT NULL,
 payload_json LONGTEXT NULL,
 chunk_index INT NOT NULL,
 enabled TINYINT NOT NULL DEFAULT 1,
 revision BIGINT NOT NULL DEFAULT 0,
 deleted TINYINT NOT NULL DEFAULT 0,
 create_time DATETIME NOT NULL,
 update_time DATETIME NOT NULL,
 KEY ix_knowledge_chunk_file(file_id,deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_knowledge_job (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 repo_id BIGINT NOT NULL,
 file_id BIGINT NOT NULL,
 owner_user_id BIGINT NOT NULL,
 kind VARCHAR(32) NOT NULL,
 state VARCHAR(32) NOT NULL,
 reason VARCHAR(2000) NOT NULL,
 response_json LONGTEXT NOT NULL,
 revision BIGINT NOT NULL DEFAULT 0,
 create_time DATETIME NOT NULL,
 update_time DATETIME NOT NULL,
 KEY ix_knowledge_job_file(file_id,state)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_knowledge_hit (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 repo_id BIGINT NOT NULL,
 owner_user_id BIGINT NOT NULL,
 query VARCHAR(8000) NOT NULL,
 response_json LONGTEXT NOT NULL,
 create_time DATETIME NOT NULL,
 KEY ix_knowledge_hit_repo(repo_id,owner_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 同一租约/节点的真实检索回执；Worker自报完成不构成来源。
CREATE TABLE paiflow_knowledge_operation (
 id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL PRIMARY KEY,
 run_id VARCHAR(64) NOT NULL,lease_id VARCHAR(64) NOT NULL,attempt INT NOT NULL,node_id VARCHAR(255) NOT NULL,
 request_key_hash CHAR(64) NOT NULL,request_hash CHAR(64) NOT NULL,binding_json LONGTEXT NOT NULL,
 state VARCHAR(32) NOT NULL,response_json LONGTEXT NULL,failure_kind VARCHAR(32) NULL,revision BIGINT NOT NULL DEFAULT 0,
 create_time DATETIME NOT NULL,update_time DATETIME NOT NULL,
 UNIQUE KEY uk_knowledge_operation_request(run_id,lease_id,attempt,request_key_hash),
 UNIQUE KEY uk_knowledge_operation_node(run_id,lease_id,attempt,node_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
