-- 原Java TTS音频复用055唯一私有文件登记；仅加可信Tool操作来源，不另建执行状态。
ALTER TABLE paiflow_owned_file ADD COLUMN source_run_id VARCHAR(64) NULL;
ALTER TABLE paiflow_owned_file ADD COLUMN source_operation_id VARCHAR(64) NULL;
CREATE UNIQUE INDEX uq_paiflow_owned_audio_operation ON paiflow_owned_file(source_operation_id);
