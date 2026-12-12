-- 草稿修改只使当前用户既有准备失去再次发布资格；不撤销正式渠道或抹去发布历史。
-- 仅提供源码，不自动执行。回退须先停用读取本表的发布入口，保留记录供人工核对。
CREATE TABLE paiflow_publication_invalidation (
 owner_user_id BIGINT NOT NULL,workflow_id BIGINT NOT NULL,space_id BIGINT NOT NULL,
 preparation_id VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,workflow_revision BIGINT NOT NULL,create_time DATETIME NOT NULL,
 PRIMARY KEY(owner_user_id,preparation_id),KEY idx_paiflow_publication_invalidation_workflow(workflow_id,owner_user_id),
 CONSTRAINT fk_paiflow_publication_invalidation_preparation FOREIGN KEY(preparation_id) REFERENCES paiflow_publication_preparation(id),
 CONSTRAINT fk_paiflow_publication_invalidation_workflow FOREIGN KEY(workflow_id) REFERENCES paiflow_workflow(id),
 CONSTRAINT fk_paiflow_publication_invalidation_space FOREIGN KEY(space_id) REFERENCES paiflow_space(id),
 CONSTRAINT ck_paiflow_publication_invalidation_revision CHECK(workflow_revision>=0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
