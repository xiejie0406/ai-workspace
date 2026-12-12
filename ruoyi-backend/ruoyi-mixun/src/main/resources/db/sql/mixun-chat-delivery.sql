-- 仅提供迁移脚本，不在应用启动时自动建表；由主迁移脚本在明确授权环境中执行。
-- 业务正文仍保存于 w_chat_message_1 / w_chat_group_message；本表承载可靠投递和请求幂等。
-- 一个发送请求只保留一份不可变投递快照，群图片不会按每个接收者重复存储正文。
CREATE TABLE IF NOT EXISTS w_mixun_chat_request (
  message_key VARCHAR(180) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  request_hash CHAR(64) NOT NULL,
  sender_uid BIGINT NOT NULL,
  payload MEDIUMTEXT NOT NULL,
  created_at DATETIME NOT NULL,
  PRIMARY KEY (message_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS w_mixun_chat_delivery (
  id BIGINT NOT NULL AUTO_INCREMENT,
  message_key VARCHAR(180) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
  recipient_uid BIGINT NOT NULL,
  status VARCHAR(12) NOT NULL DEFAULT 'PENDING',
  attempts INT NOT NULL DEFAULT 0,
  next_attempt_at DATETIME NOT NULL,
  created_at DATETIME NOT NULL,
  ack_at DATETIME NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_message_recipient (message_key, recipient_uid),
  KEY ix_recipient_pending (recipient_uid,status,next_attempt_at,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
