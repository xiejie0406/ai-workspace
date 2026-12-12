-- RPA项目不可变目录与唯一执行账本。原RPA物理服务为外部依赖，不自动启动或执行。
CREATE TABLE paiflow_rpa_project_version (
 id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL PRIMARY KEY,
 assistant_id BIGINT NOT NULL,assistant_revision BIGINT NOT NULL,project_id VARCHAR(128) NOT NULL,
 source_version_json VARCHAR(512) NOT NULL,version_key CHAR(64) NOT NULL,
 definition_json MEDIUMTEXT NOT NULL,definition_hash CHAR(64) NOT NULL,directory_profile_hash CHAR(64) NOT NULL,
 create_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_rpa_project(assistant_id,assistant_revision,project_id,version_key,directory_profile_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_rpa_project_current (
 assistant_id BIGINT NOT NULL,project_id VARCHAR(128) NOT NULL,project_snapshot_id VARCHAR(36) NOT NULL,
 PRIMARY KEY(assistant_id,project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_rpa_operation (
 id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL PRIMARY KEY,
 run_id VARCHAR(64) NULL,lease_id VARCHAR(64) NULL,attempt INT NULL,node_id VARCHAR(255) NULL,
 space_id BIGINT NOT NULL,owner_user_id BIGINT NOT NULL,project_snapshot_id VARCHAR(36) NOT NULL,
 debug_key_hash CHAR(64) NULL,request_key_hash CHAR(64) NOT NULL,request_hash CHAR(64) NOT NULL,
 request_json MEDIUMTEXT NOT NULL,binding_json MEDIUMTEXT NOT NULL,profile_json MEDIUMTEXT NOT NULL,
 provider_payload_json MEDIUMTEXT NOT NULL,timeout_seconds INT NOT NULL,
 state VARCHAR(32) NOT NULL,dispatch_started TINYINT NOT NULL DEFAULT 0,
 last_seq BIGINT NOT NULL DEFAULT 0,first_error_seq BIGINT NULL,failure_kind VARCHAR(32) NULL,
 stop_confirmed TINYINT NOT NULL DEFAULT 0,stop_proof_id VARCHAR(128) NULL,
 producer_instance VARCHAR(36) NULL,producer_until DATETIME(3) NULL,
 stop_attempts INT NOT NULL DEFAULT 0,stop_until DATETIME(3) NULL,
 revision BIGINT NOT NULL DEFAULT 0,create_time DATETIME(3) NOT NULL,update_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_rpa_operation_request(run_id,lease_id,attempt,request_key_hash),
 UNIQUE KEY uq_paiflow_rpa_operation_node(run_id,lease_id,attempt,node_id),
 UNIQUE KEY uq_paiflow_rpa_debug_request(space_id,owner_user_id,debug_key_hash),
 KEY ix_paiflow_rpa_pending(state,update_time),
 CONSTRAINT ck_paiflow_rpa_operation_state CHECK(state IN('PREPARED','RUNNING','CANCEL_REQUESTED','COMPLETED','FAILED','CANCELLED','EFFECT_UNKNOWN')),
 CONSTRAINT ck_paiflow_rpa_operation_flags CHECK(dispatch_started IN(0,1) AND stop_confirmed IN(0,1)),
 CONSTRAINT ck_paiflow_rpa_stopped CHECK(stop_confirmed=0 OR(state IN('COMPLETED','FAILED','CANCELLED') AND stop_proof_id IS NOT NULL)),
 CONSTRAINT ck_paiflow_rpa_operation_budget CHECK(timeout_seconds>0 AND timeout_seconds<=86400 AND last_seq>=0 AND last_seq<=10000 AND stop_attempts>=0 AND stop_attempts<=3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_rpa_frame (
 operation_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 seq BIGINT NOT NULL,frame_json MEDIUMTEXT NOT NULL,frame_bytes INT NOT NULL,
 PRIMARY KEY(operation_id,seq),
 CONSTRAINT ck_paiflow_rpa_frame_budget CHECK(seq>0 AND seq<=10000 AND frame_bytes>0 AND frame_bytes<=262144)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- 取消可先于调试登记到达；同空间锁及本表阻止之后的迟到请求派发物理机器人。
CREATE TABLE paiflow_rpa_debug_stop (
 space_id BIGINT NOT NULL,owner_user_id BIGINT NOT NULL,request_key_hash CHAR(64) NOT NULL,
 create_time DATETIME(3) NOT NULL,
 PRIMARY KEY(space_id,owner_user_id,request_key_hash),
 KEY ix_paiflow_rpa_debug_stop_owner(owner_user_id,create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- 仅业务准入互斥行，不是第二套用户账号；跨空间也按原当前用户限制一项未停止的调试。
CREATE TABLE paiflow_rpa_debug_actor (
 owner_user_id BIGINT NOT NULL PRIMARY KEY
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
