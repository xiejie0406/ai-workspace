-- 仅旧邀请ID到已迁入中心邀请的显式对应；本脚本不导入账号、不接受邀请、不发送消息。
CREATE TABLE IF NOT EXISTS paiflow_legacy_invitation_reference (
 source_instance VARCHAR(128) NOT NULL,
 legacy_id BIGINT NOT NULL,
 invitation_id BIGINT NOT NULL,
 owner_user_id BIGINT NOT NULL,
 invitee_user_id BIGINT NOT NULL,
 space_id BIGINT NULL,
 team_id BIGINT NULL,
 source_hash CHAR(64) NOT NULL,
 imported_by BIGINT NOT NULL,
 create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 PRIMARY KEY(source_instance,legacy_id),
 UNIQUE KEY uq_paiflow_legacy_invitation_target(source_instance,invitation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
