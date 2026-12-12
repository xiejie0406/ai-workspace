-- 原sparkbot私有智能体收藏接入若依空间/用户；不同于公开Catalog条目的收藏。
-- 仅迁移草案，本轮未执行；AgentService列表/详情读取同一张表，不使用配置JSON伪造收藏状态。
CREATE TABLE paiflow_agent_favorite (
 space_id BIGINT NOT NULL,user_id BIGINT NOT NULL,agent_id BIGINT NOT NULL,create_time DATETIME NOT NULL,
 PRIMARY KEY(space_id,user_id,agent_id),KEY idx_agent_favorite_count(space_id,agent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
