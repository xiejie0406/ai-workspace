-- 未执行的MySQL增量：V4最多8层真实迭代路径；旧NULL/单层值保持，不重置运行或许可。
-- 模型实例已由iteration_id独立绑定；其他副作用复用原node_id中的有界SHA256地址。
ALTER TABLE paiflow_model_operation MODIFY COLUMN iteration_id VARCHAR(2048) NULL;
-- 原检查点iteration_key唯一索引保持255；新增非空深层实例使用SHA256定位，完整原路径另存此列。
ALTER TABLE paiflow_checkpoint MODIFY COLUMN iteration_id VARCHAR(2048) NULL;
