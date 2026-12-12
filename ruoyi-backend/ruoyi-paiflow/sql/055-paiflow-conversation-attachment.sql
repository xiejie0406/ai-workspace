-- 正式会话附件归属；只迁代码，不执行。物理私有存储须由运维显式批准，禁止公共/profile目录。
CREATE TABLE paiflow_owned_file (
 id VARCHAR(64) NOT NULL PRIMARY KEY, chat_id BIGINT NULL, business_context VARCHAR(16) NOT NULL DEFAULT 'CHAT', resource_id BIGINT NOT NULL DEFAULT 0, space_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL,
 file_name VARCHAR(255) NOT NULL, content_type VARCHAR(128) NOT NULL, expected_bytes BIGINT NOT NULL,
 actual_bytes BIGINT NULL, sha256 CHAR(64) NULL, storage_profile_hash CHAR(64) NOT NULL,
 state VARCHAR(32) NOT NULL, upload_key VARCHAR(128) NOT NULL, business_key VARCHAR(128) NULL, revision BIGINT NOT NULL DEFAULT 0,
 expires_at DATETIME(3) NOT NULL, create_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_attachment_upload(chat_id,upload_key),
 UNIQUE KEY uq_paiflow_owned_file_upload(space_id,owner_user_id,business_context,resource_id,upload_key),
 KEY ix_paiflow_attachment_owner(space_id,owner_user_id,chat_id),
 UNIQUE KEY uq_paiflow_attachment_business(chat_id,business_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 语音签名签发账本不保存密钥/签名或音频，不能当作供应商调用成功/实际费用证明。
CREATE TABLE paiflow_voice_signature (
 id VARCHAR(64) NOT NULL PRIMARY KEY, space_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL,
 request_key VARCHAR(128) NOT NULL, profile_hash CHAR(64) NOT NULL, secret_version INT NOT NULL,
 signature_timestamp BIGINT NOT NULL, create_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_voice_signature(space_id,owner_user_id,request_key),
 KEY ix_paiflow_voice_quota(space_id,owner_user_id,create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
