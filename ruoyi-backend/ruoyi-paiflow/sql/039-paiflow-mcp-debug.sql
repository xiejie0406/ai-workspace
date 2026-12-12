-- 仅提供显式迁移脚本；不自动执行、不导入原远端账号或凭据。
-- 平台按钮权限：paiflow:mcp:query、paiflow:mcp:debug；角色分配沿若依菜单机制另行执行。
CREATE TABLE IF NOT EXISTS paiflow_mcp_debug_operation (
 id VARCHAR(64) NOT NULL PRIMARY KEY,
 space_id BIGINT NOT NULL,
 owner_user_id BIGINT NOT NULL,
 request_key VARCHAR(64) NOT NULL,
 request_hash CHAR(64) NOT NULL,
 profile_hash CHAR(64) NOT NULL,
 server_id VARCHAR(128) NOT NULL,
 tool_name VARCHAR(255) NOT NULL,
 state VARCHAR(32) NOT NULL,
 result_json MEDIUMTEXT NULL,
 create_time DATETIME NOT NULL,
 update_time DATETIME NOT NULL,
 UNIQUE KEY uk_paiflow_mcp_debug_request(space_id,owner_user_id,request_key),
 KEY idx_paiflow_mcp_debug_space(space_id,create_time),
 CONSTRAINT ck_paiflow_mcp_debug_state CHECK(state IN ('RUNNING','COMPLETED','FAILED','EFFECT_UNKNOWN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
