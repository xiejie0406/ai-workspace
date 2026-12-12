-- MySQL8未执行增量草案；正式代码操作仍位于唯一PaiFlow业务库，不创建数据库。
-- 容器网关只报告物理执行/停止事实；中心保存同Run/lease/node幂等与可信输出。
CREATE TABLE paiflow_sandbox_operation (
 id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 run_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 lease_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 attempt INT NOT NULL,node_id VARCHAR(255) NOT NULL,resource_id VARCHAR(255) NOT NULL,
 request_key_hash CHAR(64) CHARACTER SET ascii NOT NULL,request_hash CHAR(64) CHARACTER SET ascii NOT NULL,
 input_hash CHAR(64) CHARACTER SET ascii NOT NULL,code_hash CHAR(64) CHARACTER SET ascii NOT NULL,
 gateway_request_hash CHAR(64) CHARACTER SET ascii NOT NULL,profile_hash CHAR(64) CHARACTER SET ascii NOT NULL,
 binding_json LONGTEXT NOT NULL,parameters_json LONGTEXT NOT NULL,
 state VARCHAR(32) CHARACTER SET ascii NOT NULL,proof_json LONGTEXT NULL,proof_hash CHAR(64) CHARACTER SET ascii NULL,released TINYINT NOT NULL DEFAULT 0,
 output_text LONGTEXT NULL,output_hash CHAR(64) CHARACTER SET ascii NULL,
 deadline DATETIME(3) NOT NULL,revision BIGINT NOT NULL DEFAULT 0,
 create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),update_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 PRIMARY KEY(id),UNIQUE KEY uq_sandbox_request(run_id,lease_id,attempt,request_key_hash),
 UNIQUE KEY uq_sandbox_node(run_id,lease_id,attempt,node_id),KEY ix_sandbox_run(run_id,state),
 CONSTRAINT ck_sandbox_attempt CHECK(attempt>0),CONSTRAINT ck_sandbox_revision CHECK(revision>=0),
 CONSTRAINT ck_sandbox_state CHECK(state IN('DISPATCHING','RUNNING','COMPLETED','FAILED','CANCEL_REQUESTED','CANCELLED','EFFECT_UNKNOWN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
