-- 固定子流程与父子Run关系，复用既有Run/版本/事件真相。仅提供增量，不自动执行。
CREATE TABLE paiflow_subworkflow_operation (
 id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL PRIMARY KEY,
 parent_run_id VARCHAR(36) NOT NULL,parent_lease_id VARCHAR(36) NOT NULL,parent_attempt INT NOT NULL,
 node_id VARCHAR(255) NOT NULL,root_run_id VARCHAR(36) NOT NULL,depth INT NOT NULL,
 child_run_id VARCHAR(36) NOT NULL,child_workflow_id BIGINT NOT NULL,child_version_id BIGINT NOT NULL,
 request_key_hash CHAR(64) NOT NULL,request_hash CHAR(64) NOT NULL,binding_json LONGTEXT NOT NULL,
 create_time DATETIME(6) NOT NULL,
 UNIQUE KEY uk_subworkflow_child(child_run_id),
 UNIQUE KEY uk_subworkflow_request(parent_run_id,parent_lease_id,parent_attempt,request_key_hash),
 UNIQUE KEY uk_subworkflow_node(parent_run_id,parent_lease_id,parent_attempt,node_id),
 KEY ix_subworkflow_root(root_run_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
