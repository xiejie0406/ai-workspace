create table if not exists erp_fin_import_batch (
    id bigint primary key auto_increment,
    batch_no varchar(80) not null,
    source_type varchar(40) not null comment 'bank_statement/customer_statement/invoice/receipt/other',
    source_file_id bigint null,
    source_file_name varchar(255) null,
    status varchar(40) not null default 'uploaded',
    total_rows int not null default 0,
    success_rows int not null default 0,
    failed_rows int not null default 0,
    duplicate_rows int not null default 0,
    error_summary varchar(1000) null,
    created_by_user_id bigint null,
    created_by_name varchar(80) null,
    reviewed_by_user_id bigint null,
    reviewed_by_name varchar(80) null,
    request_id varchar(120) null,
    created_at datetime not null default current_timestamp,
    reviewed_at datetime null,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_fin_import_batch_no (batch_no),
    index idx_erp_fin_import_batch_status (source_type, status, created_at),
    index idx_erp_fin_import_batch_file (source_file_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务导入批次';

create table if not exists erp_fin_parse_result (
    id bigint primary key auto_increment,
    batch_id bigint not null,
    source_file_id bigint null,
    row_no int not null default 0,
    document_type varchar(40) not null comment 'bank_flow/customer_statement/invoice/statement',
    raw_text text null,
    parsed_json json null,
    normalized_json json null,
    confidence int not null default 0,
    status varchar(40) not null default 'parsed',
    review_note varchar(1000) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    index idx_erp_fin_parse_batch (batch_id, status, row_no),
    index idx_erp_fin_parse_file (source_file_id, document_type),
    constraint fk_erp_fin_parse_batch foreign key (batch_id) references erp_fin_import_batch(id) on delete cascade
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务文件解析结果';

create table if not exists erp_fin_rule_config (
    id bigint primary key auto_increment,
    rule_key varchar(80) not null,
    rule_name varchar(120) not null,
    rule_type varchar(40) not null comment 'matching/approval/risk/export',
    rule_json json not null,
    enabled tinyint(1) not null default 1,
    version int not null default 1,
    updated_by_user_id bigint null,
    updated_by_name varchar(80) null,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_fin_rule_key (rule_key),
    index idx_erp_fin_rule_type (rule_type, enabled)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务规则配置';

create table if not exists erp_fin_risk_action (
    id bigint primary key auto_increment,
    risk_id bigint not null,
    action varchar(40) not null,
    before_status varchar(40) null,
    after_status varchar(40) null,
    operator_user_id bigint null,
    operator_name varchar(80) null,
    note varchar(1000) null,
    attachment_file_id bigint null,
    request_id varchar(120) null,
    created_at datetime not null default current_timestamp,
    index idx_erp_fin_risk_action_risk (risk_id, created_at),
    index idx_erp_fin_risk_action_operator (operator_user_id, created_at),
    constraint fk_erp_fin_risk_action_risk foreign key (risk_id) references erp_fin_risk(id) on delete cascade
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务风险处理记录';

alter table erp_fin_risk add column assigned_to_user_id bigint null;
alter table erp_fin_risk add column assigned_to_name varchar(80) null;
alter table erp_fin_risk add column resolved_at datetime null;
alter table erp_fin_risk add column closed_at datetime null;
create index idx_erp_fin_risk_assignee on erp_fin_risk(assigned_to_user_id, status);

alter table erp_fin_export_task add column file_content mediumtext null;
alter table erp_fin_export_task add column content_type varchar(120) null default 'text/csv;charset=utf-8';

insert ignore into erp_fin_rule_config
(rule_key, rule_name, rule_type, rule_json, enabled, version, updated_by_name)
values
('matching.default', '默认收付款匹配规则', 'matching',
 '{"amountWeight":40,"counterpartyWeight":25,"dateWeight":15,"summaryWeight":15,"riskPenalty":10,"amountTolerance":100,"dateWindowDays":7,"autoDraftMinScore":85,"manualReviewMinScore":60}',
 1, 1, 'system'),
('approval.default', '默认财务审批规则', 'approval',
 '{"largePaymentAmount":90000,"differenceApprovalAmount":1000,"lowConfidenceNeedsApproval":true}',
 1, 1, 'system'),
('risk.default', '默认风险运营规则', 'risk',
 '{"duplicatePaymentWindowDays":30,"overdueReceivableDays":7,"missingInvoiceNeedsRisk":true}',
 1, 1, 'system'),
('export.default', '默认财务导出规则', 'export',
 '{"encoding":"UTF-8","includeAuditFields":true,"watermark":"KnowFlow Finance Trial"}',
 1, 1, 'system');
