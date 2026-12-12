-- 专业知识固定版本、一次派发及原SSE账本；不自动执行DDL/启动原RAG服务。
CREATE TABLE paiflow_knowledge_pro_operation (
 id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL PRIMARY KEY,
 run_id VARCHAR(64) NOT NULL,lease_id VARCHAR(64) NOT NULL,attempt INT NOT NULL,node_id VARCHAR(255) NOT NULL,
 space_id BIGINT NOT NULL,owner_user_id BIGINT NOT NULL,resource_id VARCHAR(255) NOT NULL,
 request_key_hash CHAR(64) NOT NULL,request_hash CHAR(64) NOT NULL,
 request_json MEDIUMTEXT NOT NULL,binding_json MEDIUMTEXT NOT NULL,profile_json MEDIUMTEXT NOT NULL,
 provider_payload_json MEDIUMTEXT NOT NULL,timeout_seconds INT NOT NULL,
 state VARCHAR(32) NOT NULL,dispatch_started TINYINT NOT NULL DEFAULT 0,
 last_seq BIGINT NOT NULL DEFAULT 0,first_error_seq BIGINT NULL,failure_kind VARCHAR(32) NULL,
 stop_confirmed TINYINT NOT NULL DEFAULT 0,stop_proof_id VARCHAR(128) NULL,
 producer_instance VARCHAR(36) NULL,producer_until DATETIME(3) NULL,
 stop_attempts INT NOT NULL DEFAULT 0,stop_until DATETIME(3) NULL,
 revision BIGINT NOT NULL DEFAULT 0,create_time DATETIME(3) NOT NULL,update_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_knowledge_pro_operation_request(run_id,lease_id,attempt,request_key_hash),
 UNIQUE KEY uq_paiflow_knowledge_pro_operation_node(run_id,lease_id,attempt,node_id),
 KEY ix_paiflow_knowledge_pro_pending(state,update_time),
 CONSTRAINT ck_paiflow_knowledge_pro_operation_state CHECK(state IN('PREPARED','RUNNING','CANCEL_REQUESTED','COMPLETED','FAILED','CANCELLED','EFFECT_UNKNOWN')),
 CONSTRAINT ck_paiflow_knowledge_pro_operation_flags CHECK(dispatch_started IN(0,1) AND stop_confirmed IN(0,1)),
 CONSTRAINT ck_paiflow_knowledge_pro_stopped CHECK(stop_confirmed=0 OR(state IN('COMPLETED','FAILED','CANCELLED') AND stop_proof_id IS NOT NULL)),
 CONSTRAINT ck_paiflow_knowledge_pro_operation_budget CHECK(timeout_seconds>0 AND timeout_seconds<=3600 AND last_seq>=0 AND last_seq<=10000 AND stop_attempts>=0 AND stop_attempts<=3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_knowledge_pro_frame (
 operation_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 seq BIGINT NOT NULL,frame_json MEDIUMTEXT NOT NULL,frame_bytes INT NOT NULL,
 PRIMARY KEY(operation_id,seq),
 CONSTRAINT ck_paiflow_knowledge_pro_frame_budget CHECK(seq>0 AND seq<=10000 AND frame_bytes>0 AND frame_bytes<=262144)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
