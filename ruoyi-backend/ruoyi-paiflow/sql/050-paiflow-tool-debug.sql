-- 工具只读调试台账；快照仅供此次调试，不能作为工作流正式ToolVersion。
-- 仅写入迁移源码，不自动安装。回退须停止调试入口并保留记录核对外部未知结果。
CREATE TABLE paiflow_tool_debug (
 id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL PRIMARY KEY,
 owner_user_id BIGINT NOT NULL,space_id BIGINT NOT NULL,tool_id BIGINT NOT NULL,tool_revision BIGINT NOT NULL,
 request_key VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,request_hash CHAR(64) CHARACTER SET ascii NOT NULL,
 source_version VARCHAR(128),operation_id VARCHAR(128) NOT NULL,resource_id VARCHAR(512) NOT NULL,configuration_hash CHAR(64) CHARACTER SET ascii NOT NULL,
 descriptor_json LONGTEXT NOT NULL,configuration_json LONGTEXT NOT NULL,payload_json LONGTEXT NOT NULL,
 state VARCHAR(24) NOT NULL,response_json LONGTEXT,failure_kind VARCHAR(64),create_time DATETIME NOT NULL,update_time DATETIME NOT NULL,
 UNIQUE KEY uk_paiflow_tool_debug_request(owner_user_id,tool_id,request_key),KEY idx_paiflow_tool_debug_scope(space_id,tool_id,create_time),
 CONSTRAINT fk_paiflow_tool_debug_space FOREIGN KEY(space_id) REFERENCES paiflow_space(id),
 CONSTRAINT fk_paiflow_tool_debug_tool FOREIGN KEY(tool_id) REFERENCES paiflow_tool(id),
 CONSTRAINT ck_paiflow_tool_debug_revision CHECK(tool_revision>=0),
 CONSTRAINT ck_paiflow_tool_debug_state CHECK(state IN('RUNNING','COMPLETED','FAILED','EFFECT_UNKNOWN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
