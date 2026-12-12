alter table erp_fin_receivable add column tenant_id bigint null;
alter table erp_fin_receivable add column created_by_user_id bigint null;
alter table erp_fin_receivable add column created_by_name varchar(80) null;
alter table erp_fin_receivable add column updated_by_user_id bigint null;
alter table erp_fin_receivable add column updated_by_name varchar(80) null;
alter table erp_fin_receivable add column version int not null default 0;

alter table erp_fin_payable add column tenant_id bigint null;
alter table erp_fin_payable add column created_by_user_id bigint null;
alter table erp_fin_payable add column created_by_name varchar(80) null;
alter table erp_fin_payable add column updated_by_user_id bigint null;
alter table erp_fin_payable add column updated_by_name varchar(80) null;
alter table erp_fin_payable add column version int not null default 0;

alter table erp_fin_cashflow add column active_reconciliation_id bigint null;
alter table erp_fin_cashflow add column source_file_id bigint null;
alter table erp_fin_cashflow add column import_batch_no varchar(80) null;
alter table erp_fin_cashflow add column idempotency_key varchar(120) null;
alter table erp_fin_cashflow add column tenant_id bigint null;
alter table erp_fin_cashflow add column created_by_user_id bigint null;
alter table erp_fin_cashflow add column created_by_name varchar(80) null;
alter table erp_fin_cashflow add column version int not null default 0;
create index idx_erp_fin_cashflow_active_rec on erp_fin_cashflow(active_reconciliation_id);
create index idx_erp_fin_cashflow_import_batch on erp_fin_cashflow(import_batch_no);

alter table erp_fin_invoice add column tenant_id bigint null;
alter table erp_fin_invoice add column created_by_user_id bigint null;
alter table erp_fin_invoice add column created_by_name varchar(80) null;
alter table erp_fin_invoice add column version int not null default 0;

alter table erp_fin_reconciliation add column active_flag tinyint(1) not null default 1;
alter table erp_fin_reconciliation add column operator_user_id bigint null;
alter table erp_fin_reconciliation add column confirmed_by_user_id bigint null;
alter table erp_fin_reconciliation add column rejected_by_user_id bigint null;
alter table erp_fin_reconciliation add column rejected_reason varchar(500) null;
alter table erp_fin_reconciliation add column cancelled_by_user_id bigint null;
alter table erp_fin_reconciliation add column cancelled_reason varchar(500) null;
alter table erp_fin_reconciliation add column idempotency_key varchar(120) null;
alter table erp_fin_reconciliation add column request_id varchar(120) null;
alter table erp_fin_reconciliation add column tenant_id bigint null;
alter table erp_fin_reconciliation add column version int not null default 0;
create unique index uk_erp_fin_reconciliation_idem on erp_fin_reconciliation(idempotency_key);
create index idx_erp_fin_reconciliation_active on erp_fin_reconciliation(active_flag, status);

create index idx_erp_fin_reconciliation_line_source on erp_fin_reconciliation_line(line_type, source_no);
create unique index uk_erp_fin_reconciliation_line_source on erp_fin_reconciliation_line(reconciliation_id, line_type, source_no);

alter table erp_fin_match_suggestion add column request_id varchar(120) null;
alter table erp_fin_match_suggestion add column created_by_user_id bigint null;
alter table erp_fin_match_suggestion add column created_by_name varchar(80) null;

alter table erp_fin_file add column file_hash varchar(64) null;
alter table erp_fin_file add column import_batch_no varchar(80) null;
alter table erp_fin_file add column created_by_user_id bigint null;
alter table erp_fin_file add column created_by_name varchar(80) null;
create unique index uk_erp_fin_file_hash_purpose on erp_fin_file(file_hash, file_purpose);
create index idx_erp_fin_file_batch on erp_fin_file(import_batch_no);

alter table erp_fin_approval add column applicant_user_id bigint null;
alter table erp_fin_approval add column approver_user_id bigint null;
alter table erp_fin_approval add column request_id varchar(120) null;
create index idx_erp_fin_approval_source on erp_fin_approval(source_no, status);

alter table erp_fin_export_task add column created_by_user_id bigint null;
alter table erp_fin_export_task add column idempotency_key varchar(120) null;
alter table erp_fin_export_task add column request_id varchar(120) null;
create unique index uk_erp_fin_export_idem on erp_fin_export_task(idempotency_key);

alter table erp_fin_audit_log add column operator_user_id bigint null;
alter table erp_fin_audit_log add column operator_roles varchar(500) null;
alter table erp_fin_audit_log add column request_id varchar(120) null;
alter table erp_fin_audit_log add column client_ip varchar(80) null;
alter table erp_fin_audit_log add column user_agent varchar(500) null;
create index idx_erp_fin_audit_request on erp_fin_audit_log(request_id, created_at);
create index idx_erp_fin_audit_operator on erp_fin_audit_log(operator_user_id, created_at);
