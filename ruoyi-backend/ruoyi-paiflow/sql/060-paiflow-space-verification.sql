-- 删除空间必须当前平台所有者、准确空间revision及实际验证码端口；仅源码，不执行。
CREATE TABLE paiflow_space_verification (
 id VARCHAR(36) PRIMARY KEY, space_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL, space_revision BIGINT NOT NULL,
 request_key VARCHAR(128) NOT NULL, mobile_hash CHAR(64) NOT NULL, state VARCHAR(32) NOT NULL,
 encryption_key_id VARCHAR(128) NULL, challenge_nonce VARBINARY(32) NULL, challenge_ciphertext BLOB NULL,
 send_proof_hash CHAR(64) NULL, verify_proof_hash CHAR(64) NULL, attempts INT NOT NULL DEFAULT 0,
 expires_at DATETIME(3) NULL, create_time DATETIME(3) NOT NULL, update_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_space_verification_request(space_id,owner_user_id,request_key),
 KEY ix_paiflow_space_verification_rate(owner_user_id,create_time),
 CONSTRAINT ck_paiflow_space_verification_state CHECK(state IN ('SENDING','SENT','VERIFYING','VERIFIED','CONSUMED','EFFECT_UNKNOWN')),
 CONSTRAINT ck_paiflow_space_verification_attempts CHECK(attempts>=0 AND attempts<=5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_space_verification_attempt (
 challenge_id VARCHAR(36) NOT NULL, request_key VARCHAR(128) NOT NULL, request_hash CHAR(64) NOT NULL,
 state VARCHAR(32) NOT NULL, create_time DATETIME(3) NOT NULL,
 PRIMARY KEY(challenge_id,request_key),
 CONSTRAINT ck_paiflow_space_verification_attempt_state CHECK(state IN ('VERIFYING','INVALID','VERIFIED','EFFECT_UNKNOWN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
