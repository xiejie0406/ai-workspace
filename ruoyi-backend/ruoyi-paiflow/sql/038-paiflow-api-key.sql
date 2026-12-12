-- 中心调用密钥、应用绑定与请求额度；只交付脚本，不执行真实数据库。
CREATE TABLE paiflow_api_key (
 id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 space_id BIGINT NOT NULL,owner_user_id BIGINT NOT NULL,
 token_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,token_prefix VARCHAR(16) CHARACTER SET ascii NOT NULL,
 name VARCHAR(64) NOT NULL,description VARCHAR(500),state VARCHAR(16) NOT NULL,revision BIGINT NOT NULL DEFAULT 0,
 request_limit BIGINT NOT NULL,used_requests BIGINT NOT NULL DEFAULT 0,window_seconds BIGINT NOT NULL,window_started_at DATETIME(3) NOT NULL,create_time DATETIME(3) NOT NULL,expires_at DATETIME(3),
 PRIMARY KEY(id),UNIQUE KEY uq_paiflow_api_key_hash(token_hash),KEY ix_paiflow_api_key_owner(space_id,owner_user_id,create_time),
 CONSTRAINT fk_paiflow_api_key_space FOREIGN KEY(space_id) REFERENCES paiflow_space(id),
 CONSTRAINT ck_paiflow_api_key_state CHECK(state IN('ACTIVE','REVOKED')),
 CONSTRAINT ck_paiflow_api_key_quota CHECK(request_limit>=0 AND used_requests>=0 AND window_seconds BETWEEN 1 AND 31536000 AND revision>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_api_key_application (
 key_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,application_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,workflow_version_id BIGINT NOT NULL,
 PRIMARY KEY(key_id),CONSTRAINT fk_paiflow_api_key_application_key FOREIGN KEY(key_id) REFERENCES paiflow_api_key(id),
 CONSTRAINT fk_paiflow_api_key_application_app FOREIGN KEY(application_id) REFERENCES paiflow_application(id),
 CONSTRAINT fk_paiflow_api_key_application_version FOREIGN KEY(workflow_version_id) REFERENCES paiflow_workflow_version(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_api_publication (
 application_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,preparation_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 workflow_version_id BIGINT NOT NULL,application_revision BIGINT NOT NULL,owner_user_id BIGINT NOT NULL,state VARCHAR(16) NOT NULL,rate_limit_per_minute INT NOT NULL,minute_used BIGINT NOT NULL DEFAULT 0,minute_started_at DATETIME(3) NOT NULL,create_time DATETIME(3) NOT NULL,
 PRIMARY KEY(application_id),CONSTRAINT fk_paiflow_api_publication_app FOREIGN KEY(application_id) REFERENCES paiflow_application(id),
 CONSTRAINT fk_paiflow_api_publication_preparation FOREIGN KEY(preparation_id) REFERENCES paiflow_publication_preparation(id),
 CONSTRAINT fk_paiflow_api_publication_version FOREIGN KEY(workflow_version_id) REFERENCES paiflow_workflow_version(id),
 CONSTRAINT ck_paiflow_api_publication_state CHECK(state IN('ACTIVE','WITHDRAWN')),
 CONSTRAINT ck_paiflow_api_publication_rate CHECK(rate_limit_per_minute BETWEEN 1 AND 1000000 AND minute_used>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE paiflow_api_key_request (
 key_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,application_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
 request_key VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,request_hash CHAR(64) CHARACTER SET ascii NOT NULL,
 run_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,create_time DATETIME(3) NOT NULL,
 PRIMARY KEY(key_id,request_key),CONSTRAINT fk_paiflow_api_key_request_key FOREIGN KEY(key_id) REFERENCES paiflow_api_key(id),
 CONSTRAINT fk_paiflow_api_key_request_run FOREIGN KEY(run_id) REFERENCES paiflow_run(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
