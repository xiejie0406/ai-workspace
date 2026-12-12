-- 原Java每次实际节点重试都先建立SYSTEM/USER半轮，失败半轮仍参加原十轮窗口。
-- 只扩展033同一中心历史账本的唯一键；原记录默认尝试0，未执行真实业务数据库。
ALTER TABLE paiflow_java_node_history ADD COLUMN node_attempt INT NOT NULL DEFAULT 0;
DROP INDEX uk_paiflow_java_history_node ON paiflow_java_node_history;
CREATE UNIQUE INDEX uk_paiflow_java_history_node ON paiflow_java_node_history(run_id,attempt,node_id,node_attempt);
