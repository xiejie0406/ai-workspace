-- 未执行MySQL8增量草案；扩展既有不可变版本的单节点调试来源，不建第二套Run。
ALTER TABLE paiflow_workflow_version DROP CHECK ck_paiflow_debug_snapshot;
ALTER TABLE paiflow_workflow_version ADD CONSTRAINT ck_paiflow_debug_snapshot CHECK (
    (debug_mode IS NULL AND debug_owner_user_id IS NULL AND debug_comparison_id IS NULL
      AND debug_request_key IS NULL AND debug_request_hash IS NULL AND debug_agent_id IS NULL)
    OR (debug_mode IS NOT NULL AND debug_mode IN ('ordinary','comparison','node')
      AND debug_owner_user_id IS NOT NULL AND debug_owner_user_id > 0
      AND debug_request_key IS NOT NULL AND CHAR_LENGTH(debug_request_key) BETWEEN 8 AND 128
      AND debug_request_hash IS NOT NULL AND CHAR_LENGTH(debug_request_hash)=64
      AND (debug_agent_id IS NULL OR debug_agent_id > 0)
      AND ((debug_mode IN ('ordinary','node') AND debug_comparison_id IS NULL)
        OR (debug_mode='comparison' AND debug_comparison_id IS NOT NULL AND CHAR_LENGTH(debug_comparison_id)=36)))
  );

-- 同一主体请求串行化与先注册前取消意向；只有Run保存运行事实，本表不镜像运行状态。
CREATE TABLE paiflow_node_debug_actor (owner_user_id BIGINT NOT NULL PRIMARY KEY) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_node_debug_request (
 owner_user_id BIGINT NOT NULL,request_key_hash CHAR(64) CHARACTER SET ascii NOT NULL,
 space_id BIGINT NOT NULL,stop_requested TINYINT NOT NULL DEFAULT 0,run_id VARCHAR(64) CHARACTER SET ascii NULL,
 create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 PRIMARY KEY(owner_user_id,request_key_hash),UNIQUE KEY uq_paiflow_node_debug_run(run_id),
 CONSTRAINT ck_paiflow_node_debug_stop CHECK(stop_requested IN(0,1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
