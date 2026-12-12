-- 原广场与个人收藏迁移；仅脚本，不自动初始化或执行真实数据库。
-- 目录展示不代表外部渠道发布、模型调用授权或正式聊天已启用。
CREATE TABLE paiflow_catalog (
 id BIGINT NOT NULL AUTO_INCREMENT,agent_id BIGINT NOT NULL,space_id BIGINT NOT NULL,owner_user_id BIGINT NOT NULL,
 workflow_version_id BIGINT NOT NULL,preparation_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 revision BIGINT NOT NULL DEFAULT 0,name VARCHAR(64) NOT NULL,description VARCHAR(2000),avatar VARCHAR(2560),
 creator_name VARCHAR(64),bot_type INT,version INT NOT NULL,allow_copy TINYINT NOT NULL DEFAULT 0,tags_json TEXT NOT NULL,visibility VARCHAR(16) NOT NULL DEFAULT 'PUBLIC',state VARCHAR(16) NOT NULL,create_time DATETIME(3) NOT NULL,
 PRIMARY KEY(id),UNIQUE KEY uq_paiflow_catalog_preparation(preparation_id),KEY ix_paiflow_catalog_browse(state,bot_type,create_time),
 CONSTRAINT fk_paiflow_catalog_agent FOREIGN KEY(agent_id) REFERENCES paiflow_agent(id),
 CONSTRAINT fk_paiflow_catalog_space FOREIGN KEY(space_id) REFERENCES paiflow_space(id),
 CONSTRAINT fk_paiflow_catalog_version FOREIGN KEY(workflow_version_id) REFERENCES paiflow_workflow_version(id),
 CONSTRAINT fk_paiflow_catalog_preparation FOREIGN KEY(preparation_id) REFERENCES paiflow_publication_preparation(id),
 CONSTRAINT ck_paiflow_catalog_state CHECK(state IN('ACTIVE','WITHDRAWN')),
 CONSTRAINT ck_paiflow_catalog_visibility CHECK(visibility IN('PUBLIC','PRIVATE')),
 CONSTRAINT ck_paiflow_catalog_revision CHECK(revision>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_catalog_favorite (
 catalog_id BIGINT NOT NULL,user_id BIGINT NOT NULL,create_time DATETIME(3) NOT NULL,
 PRIMARY KEY(catalog_id,user_id),KEY ix_paiflow_catalog_favorite_user(user_id,create_time),
 CONSTRAINT fk_paiflow_catalog_favorite FOREIGN KEY(catalog_id) REFERENCES paiflow_catalog(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
