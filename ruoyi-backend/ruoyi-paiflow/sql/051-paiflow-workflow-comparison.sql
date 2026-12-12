-- 提示词比较正文及已删除比较构建标识。只迁代码；不删除正式版本、运行或旧证据。
CREATE TABLE paiflow_workflow_comparison (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 workflow_id BIGINT NOT NULL, flow_id VARCHAR(64) NOT NULL, space_id BIGINT NOT NULL,
 owner_user_id BIGINT NOT NULL, prompt_id BIGINT NOT NULL, prompt_key VARCHAR(64) NOT NULL,
 comparison_type INT NOT NULL, data_json LONGTEXT NOT NULL,
 create_time DATETIME(3) NOT NULL, update_time DATETIME(3) NOT NULL,
 KEY ix_paiflow_comparison_scope(space_id,owner_user_id,workflow_id),
 KEY ix_paiflow_comparison_prompt(space_id,owner_user_id,prompt_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_comparison_retirement (
 workflow_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL,
 comparison_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 create_time DATETIME(3) NOT NULL,
 PRIMARY KEY(workflow_id,owner_user_id,comparison_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
