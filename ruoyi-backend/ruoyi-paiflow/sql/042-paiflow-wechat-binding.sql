-- 微信第三方平台真实授权绑定与签名回调账本；不包含测试种票入口，不自动执行。
CREATE TABLE paiflow_wechat_binding (
 id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL PRIMARY KEY,
 component_app_id VARCHAR(32) CHARACTER SET ascii NOT NULL,authorizer_app_id VARCHAR(32) CHARACTER SET ascii NOT NULL,
 space_id BIGINT NOT NULL,owner_user_id BIGINT NOT NULL,agent_id BIGINT NOT NULL,agent_revision BIGINT NOT NULL,
 state VARCHAR(24) NOT NULL,revision BIGINT NOT NULL DEFAULT 0,credential_version INT NOT NULL,
 encryption_key_id VARCHAR(128) NOT NULL,token_nonce VARBINARY(32) NOT NULL,token_ciphertext BLOB NOT NULL,
 access_expires_at DATETIME(3) NOT NULL,last_event_at BIGINT NOT NULL,local_revoked_at BIGINT NOT NULL DEFAULT 0,
 provider_receipt_hash CHAR(64) CHARACTER SET ascii NOT NULL,purpose_alias VARCHAR(128) NOT NULL,purpose_version INT NOT NULL,
 create_time DATETIME(3) NOT NULL,update_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_wechat_account(component_app_id,authorizer_app_id),KEY ix_paiflow_wechat_agent(space_id,agent_id,state),
 CONSTRAINT fk_paiflow_wechat_space FOREIGN KEY(space_id) REFERENCES paiflow_space(id),
 CONSTRAINT fk_paiflow_wechat_agent FOREIGN KEY(agent_id) REFERENCES paiflow_agent(id),
 CONSTRAINT ck_paiflow_wechat_state CHECK(state IN('AUTHORIZED','LOCAL_REVOKED','PROVIDER_REVOKED')),
 CONSTRAINT ck_paiflow_wechat_revision CHECK(revision>=0 AND credential_version>=1 AND local_revoked_at>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- 回调先保全再访问Provider；binding_id是候选关联，允许在真实绑定创建前保存，不设前置外键。
CREATE TABLE paiflow_wechat_event (
 event_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL PRIMARY KEY,
 component_app_id VARCHAR(32) CHARACTER SET ascii NOT NULL,authorizer_app_id VARCHAR(32) CHARACTER SET ascii,
 info_type VARCHAR(64) NOT NULL,provider_created_at BIGINT NOT NULL,
 state VARCHAR(24) NOT NULL,attempts INT NOT NULL DEFAULT 1,binding_id VARCHAR(36) CHARACTER SET ascii,
 space_id BIGINT,owner_user_id BIGINT,agent_id BIGINT,outcome_code VARCHAR(64),
 create_time DATETIME(3) NOT NULL,update_time DATETIME(3) NOT NULL,
 CONSTRAINT ck_paiflow_wechat_event_state CHECK(state IN('PROCESSING','APPLIED','IGNORED','FAILED','EFFECT_UNKNOWN')),
 CONSTRAINT ck_paiflow_wechat_event_attempt CHECK(attempts BETWEEN 1 AND 3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
