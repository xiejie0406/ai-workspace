-- 原正式消息归中心并准确关联同一Run；结果/终态只读取Run及已接受原帧，不保存第二套执行状态。
CREATE TABLE paiflow_conversation_message (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 chat_id BIGINT NOT NULL, space_id BIGINT NOT NULL, owner_user_id BIGINT NOT NULL,
 application_id VARCHAR(64) NOT NULL, application_revision BIGINT NOT NULL,
 workflow_version_id BIGINT NOT NULL, run_id VARCHAR(64) NOT NULL,
 request_key VARCHAR(128) NOT NULL, request_hash CHAR(64) NOT NULL,
 question_hash CHAR(64) NOT NULL, reanswer_of BIGINT NULL,
 create_time DATETIME(3) NOT NULL,
 UNIQUE KEY uq_paiflow_message_request(chat_id,request_key),
 UNIQUE KEY uq_paiflow_message_run(run_id),
 KEY ix_paiflow_message_scope(space_id,owner_user_id,chat_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
