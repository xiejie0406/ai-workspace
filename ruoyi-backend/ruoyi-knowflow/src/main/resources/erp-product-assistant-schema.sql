-- ERP AI 商品助手 MySQL schema（含 AI 嵌入与对话联动扩展）
-- 与 docs/01-商品助手/ERP 商品助手数据库.sql 互补，用于自动补齐 Phase 1 新增表和字段
-- ALTER 语句在列已存在时会报错，被 SchemaInitializer 捕获并跳过，不影响启动

use yu_ai_agent;

alter table product_import_mapping
    add column ai_confidence decimal(5,2) null comment 'AI 映射置信度 (0-100)',
    add column ai_reason varchar(500) null comment 'AI 判定原因说明',
    add column ai_alternatives_json text null comment 'AI 候选映射 JSON',
    add column ai_generated_at datetime null comment 'AI 建议生成时间';

alter table product_import_row
    add column ai_normalized_json text null comment 'AI 标准化后的完整 JSON',
    add column ai_dedup_status varchar(32) null comment '判重状态 none/suspect/confirmed_duplicate/merged/kept_new',
    add column ai_dedup_target_id bigint null comment '判重命中已有商品主表 ID',
    add column ai_dedup_score decimal(5,2) null comment '判重相似度得分 (0-100)',
    add column ai_dedup_reason varchar(500) null comment '判重判定说明';

alter table product_dedup_candidate
    add column row_snapshot_json text null comment '草稿行判重快照 JSON',
    add column candidate_snapshot_json text null comment '候选对象判重快照 JSON',
    add column decided_by_name varchar(80) null comment '决策人姓名',
    add column decision_reason varchar(800) null comment '人工决策原因';

alter table product_dedup_decision
    add column supervisor_approved tinyint(1) not null default 0 comment '高风险放行是否已获主管确认',
    add column supervisor_id bigint null comment '主管 ID',
    add column supervisor_name varchar(80) null comment '主管姓名',
    add column supervisor_reason varchar(800) null comment '主管放行原因';

alter table product_import_error
    add column fix_action_type varchar(50) null comment 'AI 建议修复动作类型',
    add column fix_action_payload_json text null comment 'AI 修复动作参数 JSON',
    add column fix_explanation varchar(500) null comment 'AI 修复原因说明',
    add column auto_fixable tinyint(1) not null default 0 comment '是否可被自动一键修复（置信度>=85）';

create table if not exists product_ai_action (
    id bigint primary key auto_increment,
    task_id bigint null comment '所属导入任务；商品资料页 Action 可为空',
    action_id varchar(64) not null comment 'Action 唯一标识',
    intent varchar(50) not null comment 'AI 意图',
    payload_json text null comment 'Action 参数 JSON',
    status varchar(32) not null default 'pending_confirm' comment 'pending_confirm/executing/succeeded/failed/cancelled/reverted',
    confidence decimal(5,2) null comment 'AI 判定置信度 (0-100)',
    ai_reason varchar(500) null comment 'AI 判定原因',
    before_json text null comment '执行前快照 JSON',
    after_json text null comment '执行后快照 JSON',
    created_at datetime not null default current_timestamp,
    executed_at datetime null comment '执行完成时间',
    executed_by bigint null comment '执行人（0 表示系统 AI）',
    cancelled_at datetime null comment '取消时间',
    reverted_at datetime null comment '撤销时间',
    reverted_by bigint null comment '撤销人',
    reverted_snapshot_json text null comment '撤销时恢复的快照 JSON',
    index idx_product_ai_action_task (task_id, status),
    index idx_product_ai_action_action_id (action_id),
    index idx_product_ai_action_created (created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '商品导入 AI Action 记录';

alter table product_ai_action
    modify column task_id bigint null comment '所属导入任务；商品资料页 Action 可为空';

create table if not exists product_vector (
    product_id bigint primary key comment '商品 ID',
    product_code varchar(80) null,
    combined_text text null comment '用于向量化的商品语义文本',
    combined_vector_json text null comment '本地兜底语义 token 向量 JSON；PgVector 可用时同步写入 PostgreSQL 同名表',
    embedding_model varchar(80) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    index idx_product_vector_code (product_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '商品语义向量索引兜底表';

create table if not exists product_dedup_candidate (
    id bigint primary key auto_increment,
    task_id bigint not null comment '导入任务 ID',
    row_id bigint not null comment '草稿行 ID',
    candidate_type varchar(32) not null comment 'existing_product/same_batch',
    candidate_product_id bigint null comment '命中已有商品 ID',
    candidate_row_id bigint null comment '命中同批草稿行 ID',
    candidate_product_code varchar(80) null comment '候选商品编码',
    candidate_product_name varchar(200) null comment '候选商品名称',
    total_score decimal(5,2) not null default 0 comment '综合得分',
    rule_score decimal(5,2) not null default 0 comment '规则得分',
    vector_score decimal(5,2) not null default 0 comment '语义召回得分',
    rerank_score decimal(5,2) not null default 0 comment '重排得分',
    matched_fields_json text null comment '命中字段 JSON',
    ai_reason varchar(800) null comment 'AI/规则解释',
    recommendation varchar(60) null comment '推荐处理动作',
    risk_level varchar(32) not null default 'low' comment 'low/medium/high/blocker',
    decision_status varchar(32) not null default 'pending' comment 'pending/accepted_duplicate/rejected_duplicate/ignored',
    decided_by bigint null,
    decided_at datetime null,
    created_at datetime not null default current_timestamp,
    index idx_product_dedup_task (task_id, row_id, total_score),
    index idx_product_dedup_candidate_product (candidate_product_id),
    index idx_product_dedup_candidate_row (candidate_row_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '商品导入判重候选';

create table if not exists product_dedup_decision (
    id bigint primary key auto_increment,
    task_id bigint not null,
    row_id bigint not null,
    candidate_id bigint null,
    decision_type varchar(50) not null comment 'create_new/update_existing/merge_batch/skip/not_duplicate',
    target_product_id bigint null,
    target_row_id bigint null,
    reason varchar(800) null,
    operator_id bigint null,
    operator_name varchar(80) null,
    created_at datetime not null default current_timestamp,
    index idx_product_dedup_decision_task (task_id, row_id, created_at),
    index idx_product_dedup_decision_candidate (candidate_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '商品导入判重人工决策';

create table if not exists product_parse_log (
    id bigint primary key auto_increment,
    file_id bigint not null,
    task_id bigint not null,
    parser_type varchar(40) not null,
    parser_version varchar(40) null,
    model_name varchar(80) null,
    prompt_version varchar(80) null,
    status varchar(32) not null comment 'parsed/parse_failed/needs_manual_review',
    error_code varchar(80) null,
    error_message varchar(1000) null,
    raw_excerpt text null,
    extracted_rows int not null default 0,
    duration_ms bigint not null default 0,
    operator_id bigint null,
    operator_name varchar(80) null,
    created_at datetime not null default current_timestamp,
    index idx_product_parse_log_file (file_id, created_at),
    index idx_product_parse_log_task (task_id, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '商品资料文件解析日志';

create table if not exists product_ai_eval_case (
    id bigint primary key auto_increment,
    case_type varchar(40) not null comment 'mapping/fix/dedup/parse',
    case_name varchar(160) not null,
    input_json text null,
    expected_json text null,
    difficulty varchar(32) not null default 'normal',
    enabled tinyint(1) not null default 1,
    created_at datetime not null default current_timestamp,
    index idx_product_ai_eval_case_type (case_type, enabled)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '商品助手 AI 评估用例';

create table if not exists product_ai_eval_run (
    id bigint primary key auto_increment,
    run_no varchar(80) not null,
    model_name varchar(80) null,
    prompt_version varchar(80) null,
    case_type varchar(40) not null,
    total_count int not null default 0,
    passed_count int not null default 0,
    failed_count int not null default 0,
    score decimal(8,4) not null default 0,
    status varchar(32) not null default 'completed',
    started_at datetime not null default current_timestamp,
    finished_at datetime null,
    unique key uk_product_ai_eval_run_no (run_no),
    index idx_product_ai_eval_run_type (case_type, started_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '商品助手 AI 评估运行';

create table if not exists product_ai_eval_result (
    id bigint primary key auto_increment,
    run_id bigint not null,
    case_id bigint not null,
    actual_json text null,
    passed tinyint(1) not null default 0,
    error_message varchar(1000) null,
    metrics_json text null,
    created_at datetime not null default current_timestamp,
    index idx_product_ai_eval_result_run (run_id, passed),
    index idx_product_ai_eval_result_case (case_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '商品助手 AI 评估结果';

create table if not exists product_change_request (
    id bigint primary key auto_increment,
    product_id bigint not null,
    request_type varchar(40) not null comment 'create/update/disable/enable/restore',
    request_status varchar(40) not null default 'draft' comment 'draft/pending_approval/approved/rejected/published/cancelled',
    risk_level varchar(32) not null default 'medium' comment 'low/medium/high/blocker',
    before_json text null,
    after_json text null,
    changed_fields_json text null,
    ai_impact_summary varchar(1000) null,
    submitter_id bigint null,
    submitter_name varchar(80) null,
    approver_id bigint null,
    approver_name varchar(80) null,
    approved_at datetime null,
    published_at datetime null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    index idx_product_change_product (product_id, request_status),
    index idx_product_change_status (request_status, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '商品主数据变更单';

create table if not exists product_version (
    id bigint primary key auto_increment,
    product_id bigint not null,
    version_no int not null,
    change_request_id bigint null,
    snapshot_json text not null,
    changed_fields_json text null,
    published_by bigint null,
    published_by_name varchar(80) null,
    published_at datetime not null default current_timestamp,
    unique key uk_product_version_no (product_id, version_no),
    index idx_product_version_product (product_id, published_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '商品主数据版本快照';

create table if not exists product_merge_task (
    id bigint primary key auto_increment,
    task_name varchar(160) not null,
    master_product_id bigint not null,
    duplicate_product_ids_json text not null,
    merge_status varchar(40) not null default 'pending' comment 'pending/approved/merged/rejected/cancelled/ignored',
    risk_level varchar(32) not null default 'high',
    impact_summary_json text null,
    ai_reason varchar(1000) null,
    operator_id bigint null,
    operator_name varchar(80) null,
    approver_id bigint null,
    approver_name varchar(80) null,
    merged_at datetime null,
    created_at datetime not null default current_timestamp,
    index idx_product_merge_status (merge_status, created_at),
    index idx_product_merge_master (master_product_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '商品重复合并治理任务';

create table if not exists product_quality_rule (
    id bigint primary key auto_increment,
    rule_code varchar(80) not null,
    rule_name varchar(160) not null,
    rule_type varchar(40) not null comment 'required/format/duplicate/reference/ai',
    severity varchar(32) not null default 'warning',
    rule_config_json text null,
    enabled tinyint(1) not null default 1,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_product_quality_rule_code (rule_code),
    index idx_product_quality_rule_enabled (enabled, rule_type)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '商品质量治理规则';

create table if not exists product_ai_feedback_sample (
    id bigint primary key auto_increment,
    sample_type varchar(40) not null comment 'mapping/fix/dedup/parse/change/merge',
    source_type varchar(40) null,
    source_id bigint null,
    input_json text null,
    ai_output_json text null,
    human_decision_json text null,
    expected_output_json text null,
    is_golden tinyint(1) not null default 0,
    model_version varchar(80) null,
    prompt_version varchar(80) null,
    created_at datetime not null default current_timestamp,
    index idx_product_ai_feedback_type (sample_type, is_golden),
    index idx_product_ai_feedback_source (source_type, source_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '商品助手 AI 反馈样本';

create table if not exists product_parser_job (
    id bigint primary key auto_increment,
    file_id bigint not null,
    task_id bigint null,
    parser_type varchar(40) not null,
    parser_version varchar(40) null,
    job_status varchar(40) not null default 'queued' comment 'queued/running/succeeded/warning/failed/manual_review',
    source_hash varchar(128) null,
    extracted_count int not null default 0,
    warning_count int not null default 0,
    error_count int not null default 0,
    confidence_avg decimal(6,2) null,
    failure_code varchar(80) null,
    failure_message varchar(1000) null,
    started_at datetime null,
    finished_at datetime null,
    created_at datetime not null default current_timestamp,
    unique key uk_product_parser_job_file (file_id),
    index idx_product_parser_job_status (job_status, created_at),
    index idx_product_parser_job_task (task_id, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '商品资料解析异步任务';
