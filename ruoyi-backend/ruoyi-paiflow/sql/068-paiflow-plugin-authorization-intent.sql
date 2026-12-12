-- 仅本地待授权挑战意向；不代表OAuth换令牌、Provider安装或已授权。无真实Provider源码时端口未配置并拒绝。
-- 不保存授权URL/Provider凭据/访问令牌；nonce仅本地抗串意向状态。
CREATE TABLE paiflow_plugin_authorization_intent (
 id VARCHAR(36) NOT NULL PRIMARY KEY,space_id BIGINT NOT NULL,owner_user_id BIGINT NOT NULL,
 request_key VARCHAR(128) NOT NULL,tool_id BIGINT NOT NULL,tool_revision BIGINT NOT NULL,
 tool_version VARCHAR(128) NOT NULL,configuration_hash CHAR(64) NOT NULL,profile_hash CHAR(64) NOT NULL,
 secret_version INT NOT NULL,authorization_hash CHAR(64) NOT NULL,nonce VARCHAR(64) NOT NULL,expires_at BIGINT NOT NULL,create_time DATETIME NOT NULL,
 UNIQUE KEY uk_plugin_authorization_request(space_id,owner_user_id,request_key),KEY idx_plugin_authorization_owner(space_id,owner_user_id,expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
