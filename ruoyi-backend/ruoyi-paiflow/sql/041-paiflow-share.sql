-- 分享链接只定位资源，不替代若依权限/空间成员资格；不保存明文能力令牌。
CREATE TABLE paiflow_share (
 id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL PRIMARY KEY,
 space_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL, agent_id BIGINT NOT NULL,
 agent_revision BIGINT NOT NULL, token_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 allowed_user_ids_json TEXT NOT NULL,
 encryption_key_id VARCHAR(128) NOT NULL, token_nonce VARBINARY(32) NOT NULL, token_ciphertext BLOB NOT NULL,
 state VARCHAR(16) NOT NULL, expires_at DATETIME(3) NOT NULL, revision BIGINT NOT NULL DEFAULT 0,
 create_time DATETIME(3) NOT NULL, update_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_share_token(token_hash),
 KEY ix_paiflow_share_owner(space_id,owner_user_id,agent_id,state),
 CONSTRAINT ck_paiflow_share_state CHECK(state IN ('ACTIVE','REVOKED')),
 CONSTRAINT ck_paiflow_share_revision CHECK(revision>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
