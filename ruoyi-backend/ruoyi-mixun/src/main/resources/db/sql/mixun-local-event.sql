-- 离线DDL；须确认现有业务数据库与备份后人工执行，不自动初始化。
CREATE TABLE IF NOT EXISTS mixun_local_event (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 topic VARCHAR(160) NOT NULL,
 payload LONGTEXT NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
 created_at DATETIME NOT NULL,
 INDEX idx_mixun_event_status(status,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
