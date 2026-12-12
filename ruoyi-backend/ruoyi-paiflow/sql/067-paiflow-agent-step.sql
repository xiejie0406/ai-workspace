-- 原Agent策略中心私有重放能力账本。只提供可审查源码，不自动执行。
CREATE TABLE IF NOT EXISTS paiflow_agent_step (
 step_id VARCHAR(64) NOT NULL PRIMARY KEY,
 operation_id VARCHAR(64) NOT NULL,
 ordinal_no BIGINT NOT NULL,
 kind VARCHAR(16) NOT NULL,
 resource_id VARCHAR(512) NOT NULL,
 request_json LONGTEXT NOT NULL,
 request_hash CHAR(64) NOT NULL,
 snapshot_hash CHAR(64) NOT NULL,
 transcript_hash CHAR(64) NOT NULL,
 state VARCHAR(24) NOT NULL,
 result_json LONGTEXT NULL,
 stop_proof_id VARCHAR(256) NULL,
 failure_kind VARCHAR(64) NULL,
 created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uq_paiflow_agent_step_ordinal(operation_id,ordinal_no),
 CONSTRAINT ck_paiflow_agent_step_kind CHECK(kind IN ('MODEL','TOOL','MCP','WORKFLOW','KNOWLEDGE')),
 CONSTRAINT ck_paiflow_agent_step_ordinal CHECK(ordinal_no>=0 AND ordinal_no<256),
 CONSTRAINT ck_paiflow_agent_step_state CHECK(state IN ('DISPATCHING','COMPLETED','EFFECT_UNKNOWN','CANCELLED','FAILED')),
 CONSTRAINT ck_paiflow_agent_step_result CHECK(state<>'COMPLETED' OR (result_json IS NOT NULL AND stop_proof_id IS NOT NULL AND CHAR_LENGTH(stop_proof_id)>0)),
 CONSTRAINT ck_paiflow_agent_step_stop CHECK(state<>'CANCELLED' OR (stop_proof_id IS NOT NULL AND CHAR_LENGTH(stop_proof_id)>0))
);
CREATE TABLE IF NOT EXISTS paiflow_agent_step_frame (
 step_id VARCHAR(64) NOT NULL,
 sequence_no BIGINT NOT NULL,
 raw_json LONGTEXT NOT NULL,
 raw_hash CHAR(64) NOT NULL,
 created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 PRIMARY KEY(step_id,sequence_no),
 CONSTRAINT ck_paiflow_agent_step_frame_sequence CHECK(sequence_no>=1 AND sequence_no<=10000)
);
