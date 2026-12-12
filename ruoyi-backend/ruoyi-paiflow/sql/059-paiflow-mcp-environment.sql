-- 原MCP环境发布的受控操作账本；仅源码，不执行。环境值不进入此表。
CREATE TABLE paiflow_mcp_environment_operation (
 id VARCHAR(64) PRIMARY KEY, space_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL,
 server_id VARCHAR(128) NOT NULL, request_key VARCHAR(128) NOT NULL, request_hash CHAR(64) NOT NULL,
 profile_hash CHAR(64) NOT NULL, state VARCHAR(32) NOT NULL, published_server_id VARCHAR(255) NULL,
 completed_stage VARCHAR(32) NOT NULL DEFAULT 'NONE', shorten_receipt_hash CHAR(64) NULL,
 register_receipt_hash CHAR(64) NULL, authorize_receipt_hash CHAR(64) NULL,
 create_time DATETIME(3) NOT NULL, update_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_mcp_environment_request(space_id,owner_user_id,request_key),
 CONSTRAINT ck_paiflow_mcp_environment_state CHECK(state IN ('DISPATCHING','PUBLISHED','FAILED','EFFECT_UNKNOWN')),
 CONSTRAINT ck_paiflow_mcp_environment_stage CHECK(completed_stage IN ('NONE','SHORTENED','REGISTERED','AUTHORIZED')),
 CONSTRAINT ck_paiflow_mcp_environment_published CHECK(state<>'PUBLISHED' OR (completed_stage='AUTHORIZED' AND published_server_id IS NOT NULL AND shorten_receipt_hash IS NOT NULL AND register_receipt_hash IS NOT NULL AND authorize_receipt_hash IS NOT NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
