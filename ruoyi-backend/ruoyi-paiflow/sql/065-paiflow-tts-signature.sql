-- 原外部 /iflygpt/api/tts_sign 的若依托管握手签发账本；仅迁移草案，本轮未执行。
-- 不保存签名URL、Authorization、API密钥或文本原文。握手签发量不代表Provider实际合成或用量。
CREATE TABLE IF NOT EXISTS paiflow_tts_signature (
 id varchar(36) NOT NULL, space_id bigint NOT NULL, owner_user_id bigint NOT NULL,
 request_key varchar(128) NOT NULL, profile_hash varchar(64) NOT NULL, request_hash varchar(64) NOT NULL,
 key_version int NOT NULL, secret_version int NOT NULL, signature_timestamp bigint NOT NULL,
 create_time datetime NOT NULL, PRIMARY KEY(id), UNIQUE KEY uk_tts_request(space_id,owner_user_id,request_key),
 KEY idx_tts_daily(space_id,owner_user_id,create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
