-- 原工具市场/收藏/反馈与访问记录迁入中心。没有原用户uid=3特例，不自动发布任何工具。
CREATE TABLE paiflow_tool_publication (
 tool_id BIGINT NOT NULL PRIMARY KEY, version_id BIGINT NOT NULL,
 owner_user_id BIGINT NOT NULL, space_id BIGINT NOT NULL,
 public_name VARCHAR(128) NOT NULL,
 state VARCHAR(16) NOT NULL, revision BIGINT NOT NULL DEFAULT 0,
 create_time DATETIME(3) NOT NULL, update_time DATETIME(3) NOT NULL,
 CONSTRAINT ck_paiflow_tool_publication CHECK(state IN ('ACTIVE','WITHDRAWN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_workflow_feedback (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 run_id VARCHAR(64) NOT NULL, workflow_id BIGINT NOT NULL, flow_id VARCHAR(64) NOT NULL,
 agent_id BIGINT NOT NULL, space_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL,
 user_name VARCHAR(128) NOT NULL, description VARCHAR(2000) NOT NULL, pic_url VARCHAR(2048) NOT NULL,
 run_state VARCHAR(32) NOT NULL, start_time DATETIME(3) NULL, end_time DATETIME(3) NULL,
 cost_time BIGINT NULL, error_code VARCHAR(128) NULL, create_time DATETIME(3) NOT NULL,
 KEY ix_paiflow_feedback_scope(space_id,owner_user_id,workflow_id,id),
 KEY ix_paiflow_feedback_run(run_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_tool_favorite (
 user_id BIGINT NOT NULL, resource_kind VARCHAR(8) NOT NULL, resource_id VARCHAR(255) NOT NULL,
 deleted TINYINT NOT NULL DEFAULT 0, favorite_events BIGINT NOT NULL DEFAULT 1,
 create_time DATETIME(3) NOT NULL, update_time DATETIME(3) NOT NULL,
 PRIMARY KEY(user_id,resource_kind,resource_id),
 CONSTRAINT ck_paiflow_tool_favorite_kind CHECK(resource_kind IN ('HTTP','MCP'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_tool_visit (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 user_id BIGINT NOT NULL, resource_kind VARCHAR(8) NOT NULL, resource_id VARCHAR(255) NOT NULL,
 create_time DATETIME(3) NOT NULL,
 KEY ix_paiflow_tool_visit(user_id,resource_kind,resource_id,create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_tool_feedback (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL,
 resource_id VARCHAR(255) NULL, name VARCHAR(255) NOT NULL, remark VARCHAR(2000) NOT NULL,
 create_time DATETIME(3) NOT NULL,
 KEY ix_paiflow_tool_feedback(user_id,create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
