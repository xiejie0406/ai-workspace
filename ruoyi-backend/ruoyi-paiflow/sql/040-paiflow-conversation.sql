-- 正式会话及分支归中心；关联实际应用Run，不复制Worker会话真相。脚本不自动执行。
-- 平台权限沿若依菜单分配：paiflow:chat:query/create/remove/run。
CREATE TABLE paiflow_conversation (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 space_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL, agent_id BIGINT NOT NULL,
 root_chat_id BIGINT NULL, parent_chat_id BIGINT NULL, title VARCHAR(64) NOT NULL,
 enabled TINYINT NOT NULL DEFAULT 1, deleted TINYINT NOT NULL DEFAULT 0,
 sticky TINYINT NOT NULL DEFAULT 0, revision BIGINT NOT NULL DEFAULT 0,
 create_time DATETIME(3) NOT NULL, update_time DATETIME(3) NOT NULL,
 KEY ix_paiflow_chat_owner(space_id,owner_user_id,deleted,update_time),
 KEY ix_paiflow_chat_root(root_chat_id,owner_user_id,id),
 CONSTRAINT ck_paiflow_chat_flags CHECK(enabled IN (0,1) AND deleted IN (0,1) AND sticky IN (0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_conversation_run (
 chat_id BIGINT NOT NULL, run_id VARCHAR(64) NOT NULL,
 space_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL,
 application_id VARCHAR(64) NOT NULL, workflow_version_id BIGINT NOT NULL,
 request_key VARCHAR(128) NOT NULL, request_hash CHAR(64) NOT NULL,
 create_time DATETIME(3) NOT NULL,
 PRIMARY KEY(chat_id,request_key), UNIQUE KEY uq_paiflow_chat_run(run_id),
 KEY ix_paiflow_chat_run_scope(space_id,owner_user_id,chat_id,create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
