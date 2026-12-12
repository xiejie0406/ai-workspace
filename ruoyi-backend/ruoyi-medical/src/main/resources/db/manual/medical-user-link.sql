-- 仅供人工审查后在原医疗业务库执行；不自动运行、不修改若依 sys_user。
CREATE TABLE IF NOT EXISTS medical_user_link (
    platform_user_id BIGINT NOT NULL COMMENT '若依平台用户ID',
    legacy_user_id BIGINT NOT NULL COMMENT '原医疗sys_user.id，仅作历史关联',
    enabled TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (platform_user_id),
    UNIQUE KEY uk_medical_legacy_user (legacy_user_id)
) COMMENT='医疗档案与若依身份显式绑定；不保存密码，不设置跨库外键';
