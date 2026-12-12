-- ERP AI 财务助手 MySQL schema

use yu_ai_agent;

create table if not exists erp_fin_receivable (
    id bigint primary key auto_increment,
    receivable_no varchar(80) not null,
    customer_name varchar(200) not null,
    source_no varchar(120) not null,
    invoice_no varchar(120) null,
    currency varchar(20) not null default 'CNY',
    amount decimal(18,4) not null default 0,
    received_amount decimal(18,4) not null default 0,
    unpaid_amount decimal(18,4) not null default 0,
    due_date date null,
    age_days int not null default 0,
    status varchar(40) not null default 'open',
    risk_note varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_fin_receivable_no (receivable_no),
    index idx_erp_fin_receivable_customer (customer_name, due_date),
    index idx_erp_fin_receivable_status (status, due_date)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务应收单';

create table if not exists erp_fin_payable (
    id bigint primary key auto_increment,
    payable_no varchar(80) not null,
    supplier_name varchar(200) not null,
    source_no varchar(120) not null,
    invoice_no varchar(120) null,
    currency varchar(20) not null default 'CNY',
    amount decimal(18,4) not null default 0,
    paid_amount decimal(18,4) not null default 0,
    unpaid_amount decimal(18,4) not null default 0,
    due_date date null,
    payment_term varchar(120) null,
    status varchar(40) not null default 'open',
    risk_note varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_fin_payable_no (payable_no),
    index idx_erp_fin_payable_supplier (supplier_name, due_date),
    index idx_erp_fin_payable_status (status, due_date)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务应付单';

create table if not exists erp_fin_cashflow (
    id bigint primary key auto_increment,
    cashflow_no varchar(80) not null,
    counterparty varchar(200) not null,
    direction varchar(20) not null comment 'receipt/payment',
    currency varchar(20) not null default 'CNY',
    amount decimal(18,4) not null default 0,
    occurred_date date null,
    summary varchar(500) null,
    matched_document_no varchar(200) null,
    match_confidence decimal(8,4) null,
    difference_amount decimal(18,4) not null default 0,
    status varchar(40) not null default 'unmatched',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_fin_cashflow_no (cashflow_no),
    index idx_erp_fin_cashflow_counterparty (counterparty, occurred_date),
    index idx_erp_fin_cashflow_status (status, occurred_date)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务收付款流水';

create table if not exists erp_fin_invoice (
    id bigint primary key auto_increment,
    invoice_no varchar(120) not null,
    counterparty varchar(200) not null,
    invoice_type varchar(40) not null comment 'output/input/red/void',
    currency varchar(20) not null default 'CNY',
    amount decimal(18,4) not null default 0,
    issue_date date null,
    status varchar(40) not null default 'normal',
    linked_document_no varchar(120) null,
    risk_note varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    index idx_erp_fin_invoice_no (invoice_no),
    index idx_erp_fin_invoice_counterparty (counterparty, issue_date),
    index idx_erp_fin_invoice_status (status, issue_date)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务发票';

create table if not exists erp_fin_reconciliation (
    id bigint primary key auto_increment,
    reconciliation_no varchar(80) not null,
    reconciliation_type varchar(40) not null comment 'receipt/payment/mixed',
    status varchar(40) not null default 'draft',
    total_amount decimal(18,4) not null default 0,
    difference_amount decimal(18,4) not null default 0,
    difference_reason varchar(500) null,
    operator_name varchar(80) null,
    confirmed_by varchar(80) null,
    confirmed_at datetime null,
    audit_note varchar(1000) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_fin_reconciliation_no (reconciliation_no),
    index idx_erp_fin_reconciliation_status (status, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务核销单';

create table if not exists erp_fin_reconciliation_line (
    id bigint primary key auto_increment,
    reconciliation_id bigint not null,
    line_type varchar(40) not null comment 'cashflow/receivable/payable/invoice',
    source_id bigint null,
    source_no varchar(120) null,
    amount decimal(18,4) not null default 0,
    match_confidence decimal(8,4) null,
    difference_amount decimal(18,4) not null default 0,
    note varchar(500) null,
    created_at datetime not null default current_timestamp,
    index idx_erp_fin_reconciliation_line_rec (reconciliation_id),
    constraint fk_erp_fin_reconciliation_line_rec foreign key (reconciliation_id) references erp_fin_reconciliation(id) on delete cascade
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务核销明细';

create table if not exists erp_fin_match_suggestion (
    id bigint primary key auto_increment,
    suggestion_no varchar(80) not null,
    cashflow_id bigint null,
    cashflow_no varchar(80) not null,
    counterparty varchar(200) not null,
    direction varchar(20) not null,
    cashflow_amount decimal(18,4) not null default 0,
    target_type varchar(40) not null comment 'receivable/payable/invoice',
    target_id bigint null,
    target_no varchar(120) not null,
    target_amount decimal(18,4) not null default 0,
    score int not null default 0,
    confidence_level varchar(20) not null,
    difference_amount decimal(18,4) not null default 0,
    match_reasons varchar(1000) null,
    risk_flags varchar(1000) null,
    status varchar(40) not null default 'suggested',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_fin_match_suggestion_no (suggestion_no),
    index idx_erp_fin_match_cashflow (cashflow_no, status),
    index idx_erp_fin_match_target (target_type, target_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务 AI 匹配建议';

create table if not exists erp_fin_risk (
    id bigint primary key auto_increment,
    risk_type varchar(80) not null,
    counterparty varchar(200) null,
    source_no varchar(120) null,
    currency varchar(20) not null default 'CNY',
    amount decimal(18,4) not null default 0,
    level varchar(20) not null default '中',
    status varchar(40) not null default 'open',
    suggestion varchar(1000) null,
    owner varchar(80) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    index idx_erp_fin_risk_status (status, level, created_at),
    index idx_erp_fin_risk_counterparty (counterparty, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务风险队列';

create table if not exists erp_fin_file (
    id bigint primary key auto_increment,
    original_name varchar(255) not null,
    storage_path varchar(500) null,
    file_type varchar(40) not null,
    file_size bigint not null default 0,
    file_purpose varchar(40) not null default 'finance',
    parse_status varchar(40) not null default 'parsed',
    parse_summary varchar(1000) null,
    created_at datetime not null default current_timestamp,
    index idx_erp_fin_file_purpose (file_purpose, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务文件';

create table if not exists erp_fin_approval (
    id bigint primary key auto_increment,
    approval_no varchar(80) not null,
    approval_type varchar(40) not null,
    source_no varchar(120) null,
    amount decimal(18,4) not null default 0,
    status varchar(40) not null default 'pending',
    reason varchar(500) null,
    applicant_name varchar(80) null,
    approver_name varchar(80) null,
    approved_at datetime null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_fin_approval_no (approval_no),
    index idx_erp_fin_approval_status (status, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务审批';

create table if not exists erp_fin_export_task (
    id bigint primary key auto_increment,
    export_no varchar(80) not null,
    export_type varchar(40) not null,
    export_status varchar(40) not null default 'generated',
    file_name varchar(255) null,
    summary varchar(1000) null,
    created_by varchar(80) null,
    created_at datetime not null default current_timestamp,
    unique key uk_erp_fin_export_no (export_no),
    index idx_erp_fin_export_type (export_type, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务导出任务';

create table if not exists erp_fin_audit_log (
    id bigint primary key auto_increment,
    source_type varchar(80) not null,
    source_id bigint null,
    source_no varchar(120) null,
    action varchar(80) not null,
    before_text text null,
    after_text text null,
    operator_name varchar(80) null,
    created_at datetime not null default current_timestamp,
    index idx_erp_fin_audit_source (source_type, source_id, created_at),
    index idx_erp_fin_audit_action (action, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 财务审计日志';
