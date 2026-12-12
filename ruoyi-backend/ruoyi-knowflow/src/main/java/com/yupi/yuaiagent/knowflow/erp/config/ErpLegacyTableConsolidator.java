package com.yupi.yuaiagent.knowflow.erp.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

@Slf4j
@Component
public class ErpLegacyTableConsolidator {

    private final JdbcTemplate jdbcTemplate;
    private final ErpSchemaInitializationSupport schemaInitializationSupport;

    @Value("${erp.core.legacy-backfill:false}")
    private boolean legacyBackfillEnabled;

    public ErpLegacyTableConsolidator(@Qualifier("erpDataSource") DataSource erpDataSource,
                                      ErpSchemaInitializationSupport schemaInitializationSupport) {
        this.jdbcTemplate = new JdbcTemplate(erpDataSource);
        this.schemaInitializationSupport = schemaInitializationSupport;
    }

    public void backfillLegacyTables() {
        if (!legacyBackfillEnabled) {
            return;
        }
        if (!schemaInitializationSupport.isDatabaseAvailable("ERP legacy table consolidation", false)) {
            return;
        }
        int totalRows = 0;
        totalRows += consolidateAiActions();
        totalRows += consolidateAuditLogs();
        totalRows += consolidateFiles();
        totalRows += consolidateParseJobs();
        totalRows += consolidateWorkflowTasks();
        totalRows += consolidateApprovals();
        totalRows += consolidateFeedback();
        totalRows += consolidateRiskIssues();
        totalRows += consolidateRules();
        totalRows += consolidateMasterData();
        totalRows += consolidateProductAttributes();
        log.info("ERP legacy table consolidation finished, backfilled {} rows", totalRows);
    }

    private int consolidateAiActions() {
        int rows = 0;
        rows += executeIfTablesExist("product_ai_action -> erp_ai_action", """
                insert ignore into erp_ai_action
                (module, biz_type, biz_id, action_no, action_type, title, payload_json, status, needs_confirm,
                 confidence, ai_reason, before_json, after_json, operator_id, created_at, executed_at,
                 cancelled_at, reverted_at, reverted_by, reverted_snapshot_json, legacy_table, legacy_id)
                select 'product', 'product_import_task', cast(task_id as char), action_id, intent, intent,
                       payload_json, status, 1, confidence, ai_reason, before_json, after_json, executed_by,
                       created_at, executed_at, cancelled_at, reverted_at, reverted_by, reverted_snapshot_json,
                       'product_ai_action', id
                from product_ai_action
                """, "product_ai_action");
        rows += executeIfTablesExist("erp_quote_ai_action -> erp_ai_action", """
                insert ignore into erp_ai_action
                (module, biz_type, biz_id, action_type, title, payload_json, status, needs_confirm,
                 operator_name, created_at, executed_at, legacy_table, legacy_id)
                select 'quote', 'quote', cast(quote_id as char), action_type, action_title, action_payload,
                       action_status, needs_confirm, operator_name, created_at, executed_at,
                       'erp_quote_ai_action', id
                from erp_quote_ai_action
                """, "erp_quote_ai_action");
        rows += executeIfTablesExist("erp_warehouse_ai_action_log -> erp_ai_action", """
                insert ignore into erp_ai_action
                (module, biz_type, biz_id, action_no, action_type, title, payload_json, status, needs_confirm,
                 ai_reason, risk_level, source_refs_json, operator_id, operator_name, created_at,
                 legacy_table, legacy_id)
                select 'warehouse', 'warehouse_ai_action', action_no, action_no, action_type, response_summary,
                       cast(request_json as char), 'logged', 0, response_summary, risk_level,
                       cast(source_refs_json as char), operator_id, operator_name, created_at,
                       'erp_warehouse_ai_action_log', id
                from erp_warehouse_ai_action_log
                """, "erp_warehouse_ai_action_log");
        return rows;
    }

    private int consolidateAuditLogs() {
        int rows = 0;
        rows += executeIfTablesExist("erp_quote_audit_log -> erp_audit_log", """
                insert ignore into erp_audit_log
                (module, biz_type, biz_id, line_id, action, before_text, after_text, operator_id, operator_name,
                 created_at, legacy_table, legacy_id)
                select 'quote', 'quote', cast(quote_id as char), line_id, action, before_text, after_text,
                       operator_id, operator_name, created_at, 'erp_quote_audit_log', id
                from erp_quote_audit_log
                """, "erp_quote_audit_log");
        rows += executeIfTablesExist("erp_warehouse_audit_log -> erp_audit_log", """
                insert ignore into erp_audit_log
                (module, biz_type, biz_no, action, before_text, after_text, detail_json, operator_id, operator_name,
                 created_at, legacy_table, legacy_id)
                select 'warehouse', biz_type, biz_no, action, before_status, after_status, cast(payload_json as char),
                       operator_id, operator_name, created_at, 'erp_warehouse_audit_log', id
                from erp_warehouse_audit_log
                """, "erp_warehouse_audit_log");
        rows += executeIfTablesExist("erp_fin_audit_log -> erp_audit_log", """
                insert ignore into erp_audit_log
                (module, biz_type, biz_id, biz_no, action, before_text, after_text, operator_name, operator_id,
                 operator_roles, request_id, client_ip, user_agent, created_at, legacy_table, legacy_id)
                select 'finance', source_type, cast(source_id as char), source_no, action, before_text, after_text,
                       operator_name, operator_user_id, operator_roles, request_id, client_ip, user_agent,
                       created_at, 'erp_fin_audit_log', id
                from erp_fin_audit_log
                """, "erp_fin_audit_log");
        rows += executeIfTablesExist("product_import_audit_log -> erp_audit_log", """
                insert ignore into erp_audit_log
                (module, biz_type, biz_id, line_id, action, before_text, after_text, operator_id, operator_name,
                 created_at, legacy_table, legacy_id)
                select 'product', 'product_import_task', cast(task_id as char), row_id, action, before_json, after_json,
                       operator_id, operator_name, created_at, 'product_import_audit_log', id
                from product_import_audit_log
                """, "product_import_audit_log");
        rows += executeIfTablesExist("erp_schedule_audit_event -> erp_audit_log", """
                insert ignore into erp_audit_log
                (module, biz_type, biz_id, action, after_text, detail_json, operator_name, created_at, legacy_table, legacy_id)
                select 'planning', 'schedule_plan', cast(plan_id as char), event_type, event_title, cast(detail_json as char),
                       operator_name, created_at, 'erp_schedule_audit_event', id
                from erp_schedule_audit_event
                """, "erp_schedule_audit_event");
        return rows;
    }

    private int consolidateFiles() {
        int rows = 0;
        rows += executeIfTablesExist("erp_quote_file -> erp_file", """
                insert ignore into erp_file
                (module, biz_type, biz_id, source_table, source_id, original_name, storage_path, file_type,
                 file_size, file_purpose, parse_status, created_at)
                select 'quote', 'quote', cast(quote_id as char), 'erp_quote_file', id, original_name, storage_path,
                       file_type, file_size, file_purpose, parse_status, created_at
                from erp_quote_file
                """, "erp_quote_file");
        rows += executeIfTablesExist("erp_quote_source_document -> erp_file", """
                insert ignore into erp_file
                (module, biz_type, biz_id, source_table, source_id, original_name, storage_path, file_type,
                 file_purpose, parse_status, parse_summary, created_at, updated_at)
                select 'quote', 'quote_source_document', cast(quote_id as char), 'erp_quote_source_document', id,
                       original_name, storage_path, source_type, 'quote_source_document', parse_status, parse_error,
                       created_at, updated_at
                from erp_quote_source_document
                """, "erp_quote_source_document");
        rows += executeIfTablesExist("erp_fin_file -> erp_file", """
                insert ignore into erp_file
                (module, biz_type, biz_id, source_table, source_id, original_name, storage_path, file_hash, file_type,
                 file_size, file_purpose, parse_status, parse_summary, created_by, created_by_name, created_at)
                select 'finance', 'finance_file', import_batch_no, 'erp_fin_file', id, original_name, storage_path,
                       file_hash, file_type, file_size, file_purpose, parse_status, parse_summary,
                       created_by_user_id, created_by_name, created_at
                from erp_fin_file
                """, "erp_fin_file");
        rows += executeIfTablesExist("erp_ai_file -> erp_file", """
                insert ignore into erp_file
                (module, biz_type, biz_id, source_table, source_id, original_name, storage_path, file_type, mime_type,
                 file_size, upload_status, parse_status, created_by, created_at)
                select 'product', 'product_import_task', cast(task_id as char), 'erp_ai_file', id, original_name,
                       storage_path, file_type, mime_type, file_size, upload_status, parse_status, created_by, created_at
                from erp_ai_file
                """, "erp_ai_file");
        rows += executeIfTablesExist("product_attachment -> erp_file", """
                insert ignore into erp_file
                (module, biz_type, biz_id, source_table, source_id, original_name, storage_path, file_type, mime_type,
                 file_size, file_purpose, created_at, deleted)
                select 'product', 'product', cast(product_id as char), 'product_attachment', id, original_name,
                       storage_path, attachment_type, mime_type, file_size, source, created_at, deleted
                from product_attachment
                """, "product_attachment");
        return rows;
    }

    private int consolidateParseJobs() {
        int rows = 0;
        rows += executeIfTablesExist("erp_quote_parse_job -> erp_parse_job", """
                insert ignore into erp_parse_job
                (module, biz_type, biz_id, file_id, source_table, source_id, job_type, engine_type, engine_name,
                 status, confidence_avg, error_message, created_by, started_at, finished_at, created_at, updated_at)
                select 'quote', 'quote', cast(quote_id as char), file_id, 'erp_quote_parse_job', id, job_type,
                       engine_type, engine_name, job_status, confidence_summary, error_message, created_by,
                       started_at, finished_at, created_at, updated_at
                from erp_quote_parse_job
                """, "erp_quote_parse_job");
        rows += executeIfTablesExist("product_parser_job -> erp_parse_job", """
                insert ignore into erp_parse_job
                (module, biz_type, biz_id, file_id, source_table, source_id, parser_type, parser_version, status,
                 confidence_avg, extracted_count, warning_count, error_count, error_code, error_message,
                 started_at, finished_at, created_at)
                select 'product', 'product_import_task', cast(task_id as char), file_id, 'product_parser_job', id,
                       parser_type, parser_version, job_status, confidence_avg, extracted_count, warning_count,
                       error_count, failure_code, failure_message, started_at, finished_at, created_at
                from product_parser_job
                """, "product_parser_job");
        rows += executeIfTablesExist("product_parse_log -> erp_parse_job", """
                insert ignore into erp_parse_job
                (module, biz_type, biz_id, file_id, source_table, source_id, parser_type, parser_version, model_name,
                 prompt_version, status, extracted_count, error_code, error_message, created_at)
                select 'product', 'product_import_task', cast(task_id as char), file_id, 'product_parse_log', id,
                       parser_type, parser_version, model_name, prompt_version, status, extracted_rows,
                       error_code, error_message, created_at
                from product_parse_log
                """, "product_parse_log");
        rows += executeIfTablesExist("erp_fin_parse_result -> erp_parse_result", """
                insert ignore into erp_parse_result
                (module, biz_type, biz_id, file_id, source_table, source_id, row_no, raw_text, parsed_json,
                 normalized_json, confidence, status, review_note, created_at, updated_at)
                select 'finance', document_type, cast(batch_id as char), source_file_id, 'erp_fin_parse_result', id,
                       row_no, raw_text, parsed_json, normalized_json, confidence, status, review_note,
                       created_at, updated_at
                from erp_fin_parse_result
                """, "erp_fin_parse_result");
        rows += executeIfTablesExist("erp_quote_extracted_field -> erp_parse_result", """
                insert ignore into erp_parse_result
                (module, biz_type, biz_id, parse_job_id, source_table, source_id, field_name, field_label,
                 field_value, original_value, source_page, source_snippet, confidence, status, reviewed_by,
                 reviewed_at, created_at, updated_at)
                select 'quote', 'quote', cast(quote_id as char), parse_job_id, 'erp_quote_extracted_field', id,
                       field_name, field_label, field_value, original_value, source_page, source_snippet,
                       confidence, review_status, reviewed_by, reviewed_at, created_at, updated_at
                from erp_quote_extracted_field
                """, "erp_quote_extracted_field");
        return rows;
    }

    private int consolidateWorkflowTasks() {
        int rows = 0;
        rows += executeIfTablesExist("erp_quote_review_task -> erp_workflow_task", """
                insert ignore into erp_workflow_task
                (module, biz_type, biz_id, task_type, title, status, priority, reason, assigned_role, resolved_by,
                 resolution_note, resolved_at, created_at, updated_at, legacy_table, legacy_id)
                select 'quote', 'quote', cast(quote_id as char), task_type, title, task_status, priority, reason,
                       assigned_role, resolved_by, resolution_note, resolved_at, created_at, updated_at,
                       'erp_quote_review_task', id
                from erp_quote_review_task
                """, "erp_quote_review_task");
        rows += executeIfTablesExist("product_change_request -> erp_workflow_task", """
                insert ignore into erp_workflow_task
                (module, biz_type, biz_id, task_type, title, status, risk_level, payload_json, before_json, after_json,
                 submitter_id, submitter_name, approver_id, approver_name, resolved_at, created_at, updated_at,
                 legacy_table, legacy_id)
                select 'product', 'product', cast(product_id as char), request_type,
                       concat('Product change ', request_type), request_status, risk_level, changed_fields_json,
                       before_json, after_json, submitter_id, submitter_name, approver_id, approver_name,
                       approved_at, created_at, updated_at, 'product_change_request', id
                from product_change_request
                """, "product_change_request");
        rows += executeIfTablesExist("product_merge_task -> erp_workflow_task", """
                insert ignore into erp_workflow_task
                (module, biz_type, biz_id, task_type, title, status, risk_level, payload_json, reason, assignee_id,
                 assignee_name, approver_id, approver_name, resolved_at, created_at, legacy_table, legacy_id)
                select 'product', 'product_merge', cast(master_product_id as char), 'merge', task_name,
                       merge_status, risk_level, duplicate_product_ids_json, ai_reason, operator_id, operator_name,
                       approver_id, approver_name, merged_at, created_at, 'product_merge_task', id
                from product_merge_task
                """, "product_merge_task");
        rows += executeIfTablesExist("erp_schedule_collaboration_task -> erp_workflow_task", """
                insert ignore into erp_workflow_task
                (module, biz_type, biz_id, task_type, task_no, title, status, assignee_name, due_date,
                 reason, created_at, updated_at, legacy_table, legacy_id)
                select 'planning', module, cast(plan_id as char), source_type, object_no, title, status, owner,
                       due_date, audit_note, created_at, updated_at, 'erp_schedule_collaboration_task', id
                from erp_schedule_collaboration_task
                """, "erp_schedule_collaboration_task");
        rows += executeIfTablesExist("erp_warehouse_task_draft -> erp_workflow_task", """
                insert ignore into erp_workflow_task
                (module, biz_type, biz_id, task_no, task_type, title, status, priority, reason, payload_json,
                 created_at, updated_at, legacy_table, legacy_id)
                select 'warehouse', 'warehouse_task_draft', draft_no, draft_no, task_type, title, status, priority,
                       suggestion, cast(payload_json as char), created_at, updated_at, 'erp_warehouse_task_draft', id
                from erp_warehouse_task_draft
                """, "erp_warehouse_task_draft");
        rows += executeIfTablesExist("erp_fin_risk_action -> erp_workflow_task", """
                insert ignore into erp_workflow_task
                (module, biz_type, biz_id, task_type, title, status, reason, assignee_id, assignee_name,
                 created_at, legacy_table, legacy_id)
                select 'finance', 'finance_risk', cast(risk_id as char), action, action, after_status,
                       note, operator_user_id, operator_name, created_at, 'erp_fin_risk_action', id
                from erp_fin_risk_action
                """, "erp_fin_risk_action");
        return rows;
    }

    private int consolidateApprovals() {
        int rows = 0;
        rows += executeIfTablesExist("erp_quote_approval -> erp_approval", """
                insert ignore into erp_approval
                (module, biz_type, biz_id, approval_type, status, reason, approver_id, approver_name,
                 approved_at, created_at, updated_at, legacy_table, legacy_id)
                select 'quote', 'quote', cast(quote_id as char), approval_type, approval_status, reason,
                       approver_id, approver_name, approved_at, created_at, updated_at, 'erp_quote_approval', id
                from erp_quote_approval
                """, "erp_quote_approval");
        rows += executeIfTablesExist("erp_quote_approval_policy -> erp_approval_policy", """
                insert ignore into erp_approval_policy
                (module, policy_code, policy_name, trigger_type, threshold_value, required_role, blocking,
                 enabled, priority, description, created_at, updated_at, legacy_table, legacy_id)
                select 'quote', policy_code, policy_name, trigger_type, threshold_value, required_role, blocking,
                       enabled, priority, description, created_at, updated_at, 'erp_quote_approval_policy', id
                from erp_quote_approval_policy
                """, "erp_quote_approval_policy");
        rows += executeIfTablesExist("erp_warehouse_approval -> erp_approval", """
                insert ignore into erp_approval
                (module, biz_type, biz_no, approval_no, approval_type, title, status, risk_level, reason,
                 decision, comment, applicant_name, approver_name, approved_at, created_at, updated_at,
                 legacy_table, legacy_id)
                select 'warehouse', biz_type, biz_no, approval_no, biz_type, title, status, risk_level, null,
                       decision, comment, applicant_name, approver_name, approved_at, created_at, updated_at,
                       'erp_warehouse_approval', id
                from erp_warehouse_approval
                """, "erp_warehouse_approval");
        rows += executeIfTablesExist("erp_fin_approval -> erp_approval", """
                insert ignore into erp_approval
                (module, biz_type, biz_no, approval_no, approval_type, status, amount, reason, applicant_id,
                 applicant_name, approver_id, approver_name, request_id, approved_at, created_at, updated_at,
                 legacy_table, legacy_id)
                select 'finance', approval_type, source_no, approval_no, approval_type, status, amount, reason,
                       applicant_user_id, applicant_name, approver_user_id, approver_name, request_id,
                       approved_at, created_at, updated_at, 'erp_fin_approval', id
                from erp_fin_approval
                """, "erp_fin_approval");
        rows += executeIfTablesExist("erp_schedule_approval -> erp_approval", """
                insert ignore into erp_approval
                (module, biz_type, biz_id, approval_no, approval_type, status, reason, decision,
                 applicant_name, approver_name, created_at, updated_at, legacy_table, legacy_id)
                select 'planning', 'schedule_plan', cast(plan_id as char), approval_no, approval_type, status,
                       reason, decision_note, applicant_name, approver_name, created_at, updated_at,
                       'erp_schedule_approval', id
                from erp_schedule_approval
                """, "erp_schedule_approval");
        return rows;
    }

    private int consolidateFeedback() {
        int rows = 0;
        rows += executeIfTablesExist("erp_quote_customer_action -> erp_feedback", """
                insert ignore into erp_feedback
                (module, source_type, source_id, feedback_type, payload_json, operator_name, comment, created_at,
                 legacy_table, legacy_id)
                select 'quote', 'quote', cast(quote_id as char), action_type,
                       json_object('shareLinkId', share_link_id, 'customerEmail', customer_email, 'clientIp', client_ip),
                       customer_name, customer_note, created_at, 'erp_quote_customer_action', id
                from erp_quote_customer_action
                """, "erp_quote_customer_action");
        rows += executeIfTablesExist("erp_warehouse_ai_feedback -> erp_feedback", """
                insert ignore into erp_feedback
                (module, source_type, source_id, feedback_no, feedback_type, execution_status, operator_name,
                 comment, created_at, updated_at, legacy_table, legacy_id)
                select 'warehouse', 'warehouse_ai_action', action_no, feedback_no, feedback_type, execution_status,
                       operator_name, comment, created_at, updated_at, 'erp_warehouse_ai_feedback', id
                from erp_warehouse_ai_feedback
                """, "erp_warehouse_ai_feedback");
        rows += executeIfTablesExist("product_ai_feedback_sample -> erp_feedback", """
                insert ignore into erp_feedback
                (module, source_type, source_id, feedback_type, payload_json, ai_output_json, human_decision_json,
                 expected_output_json, is_golden, model_version, prompt_version, created_at, legacy_table, legacy_id)
                select 'product', source_type, cast(source_id as char), sample_type, input_json, ai_output_json,
                       human_decision_json, expected_output_json, is_golden, model_version, prompt_version,
                       created_at, 'product_ai_feedback_sample', id
                from product_ai_feedback_sample
                """, "product_ai_feedback_sample");
        return rows;
    }

    private int consolidateRiskIssues() {
        int rows = 0;
        rows += executeIfTablesExist("erp_schedule_plan_risk -> erp_risk_issue", """
                insert ignore into erp_risk_issue
                (module, biz_type, biz_id, issue_type, issue_level, title, description, suggestion, status,
                 resolved, created_at, legacy_table, legacy_id)
                select 'planning', 'schedule_plan', cast(plan_id as char), risk_key, risk_level, risk_title,
                       risk_text, suggestion, if(resolved = 1, 'resolved', 'open'), resolved, created_at,
                       'erp_schedule_plan_risk', id
                from erp_schedule_plan_risk
                """, "erp_schedule_plan_risk");
        rows += executeIfTablesExist("erp_schedule_conflict -> erp_risk_issue", """
                insert ignore into erp_risk_issue
                (module, biz_type, biz_id, issue_type, issue_level, title, description, suggestion, status,
                 resolved, created_at, legacy_table, legacy_id)
                select 'planning', 'schedule_plan', cast(plan_id as char), conflict_type, conflict_level,
                       conflict_type, description, suggestion, if(resolved = 1, 'resolved', 'open'), resolved,
                       created_at, 'erp_schedule_conflict', id
                from erp_schedule_conflict
                """, "erp_schedule_conflict");
        rows += executeIfTablesExist("erp_inventory_anomaly -> erp_risk_issue", """
                insert ignore into erp_risk_issue
                (module, biz_type, biz_id, issue_no, issue_type, issue_level, title, description, impact,
                 suggestion, status, source_json, created_at, updated_at, legacy_table, legacy_id)
                select 'warehouse', 'inventory', item_code, anomaly_no, anomaly_type, severity, title,
                       explanation, impact, suggested_action, status, cast(source_json as char), created_at,
                       updated_at, 'erp_inventory_anomaly', id
                from erp_inventory_anomaly
                """, "erp_inventory_anomaly");
        rows += executeIfTablesExist("erp_fin_risk -> erp_risk_issue", """
                insert ignore into erp_risk_issue
                (module, biz_type, biz_id, issue_type, issue_level, title, description, suggestion, status,
                 owner, created_at, updated_at, legacy_table, legacy_id)
                select 'finance', 'finance_risk', source_no, risk_type, level, risk_type,
                       concat(counterparty, ' ', source_no, ' ', amount), suggestion, status, owner,
                       created_at, updated_at, 'erp_fin_risk', id
                from erp_fin_risk
                """, "erp_fin_risk");
        rows += executeIfTablesExist("product_quality_issue -> erp_risk_issue", """
                insert ignore into erp_risk_issue
                (module, biz_type, biz_id, issue_type, issue_level, title, description, suggestion, status,
                 created_at, updated_at, legacy_table, legacy_id)
                select 'product', if(product_id is null, 'product_import_task', 'product'), cast(coalesce(product_id, task_id) as char),
                       issue_type, issue_level, field_name, issue_message, suggestion, status, created_at,
                       updated_at, 'product_quality_issue', id
                from product_quality_issue
                """, "product_quality_issue");
        return rows;
    }

    private int consolidateRules() {
        int rows = 0;
        rows += executeIfTablesExist("erp_quote_strategy -> erp_rule_config", """
                insert ignore into erp_rule_config
                (module, rule_key, rule_name, rule_type, enabled, priority, description, created_at, updated_at,
                 legacy_table, legacy_id)
                select 'quote', concat('strategy.', strategy_code), strategy_name, strategy_type, enabled,
                       priority, description, created_at, updated_at, 'erp_quote_strategy', id
                from erp_quote_strategy
                """, "erp_quote_strategy");
        rows += executeIfTablesExist("erp_quote_strategy_rule -> erp_rule_config", """
                insert ignore into erp_rule_config
                (module, rule_key, rule_name, rule_type, rule_status, enabled, priority, rule_json, description,
                 published_at, created_at, updated_at, legacy_table, legacy_id)
                select 'quote', concat('strategy_rule.', rule_code), rule_name, strategy_code, rule_status,
                       enabled, priority,
                       json_object('customerLevel', customer_level, 'productType', product_type, 'minQuantity', min_quantity,
                                   'maxQuantity', max_quantity, 'marginAdjustment', margin_adjustment, 'fixedMargin', fixed_margin),
                       description, published_at, created_at, updated_at, 'erp_quote_strategy_rule', id
                from erp_quote_strategy_rule
                """, "erp_quote_strategy_rule");
        rows += executeIfTablesExist("erp_quote_strategy_version -> erp_rule_config", """
                insert ignore into erp_rule_config
                (module, rule_key, rule_name, rule_type, rule_status, version_no, description, published_at,
                 created_at, updated_at, legacy_table, legacy_id)
                select 'quote', concat('strategy_version.', strategy_code, '.', version_no), version_name,
                       strategy_code, version_status, version_no, change_note, published_at, created_at, updated_at,
                       'erp_quote_strategy_version', id
                from erp_quote_strategy_version
                """, "erp_quote_strategy_version");
        rows += executeIfTablesExist("product_quality_rule -> erp_rule_config", """
                insert ignore into erp_rule_config
                (module, rule_key, rule_name, rule_type, severity, enabled, rule_json, created_at, updated_at,
                 legacy_table, legacy_id)
                select 'product', concat('quality.', rule_code), rule_name, rule_type, severity, enabled,
                       rule_config_json, created_at, updated_at, 'product_quality_rule', id
                from product_quality_rule
                """, "product_quality_rule");
        rows += executeIfTablesExist("erp_fin_rule_config -> erp_rule_config", """
                insert ignore into erp_rule_config
                (module, rule_key, rule_name, rule_type, enabled, version_no, rule_json, updated_by_user_id,
                 updated_by_name, updated_at, legacy_table, legacy_id)
                select 'finance', rule_key, rule_name, rule_type, enabled, version, rule_json, updated_by_user_id,
                       updated_by_name, updated_at, 'erp_fin_rule_config', id
                from erp_fin_rule_config
                """, "erp_fin_rule_config");
        rows += executeIfTablesExist("erp_warehouse_anomaly_rule -> erp_rule_config", """
                insert ignore into erp_rule_config
                (module, rule_key, rule_name, rule_type, severity, enabled, rule_json, created_at, updated_at,
                 legacy_table, legacy_id)
                select 'warehouse', concat('anomaly.', rule_code), rule_name, anomaly_type, severity, enabled,
                       json_object('thresholdValue', threshold_value), created_at, updated_at,
                       'erp_warehouse_anomaly_rule', id
                from erp_warehouse_anomaly_rule
                """, "erp_warehouse_anomaly_rule");
        rows += executeIfTablesExist("erp_schedule_resource_rule -> erp_rule_config", """
                insert ignore into erp_rule_config
                (module, rule_key, rule_name, rule_type, enabled, priority, rule_json, description, created_at,
                 updated_at, legacy_table, legacy_id)
                select 'planning',
                       concat('resource.', operation_keyword, '.', work_center_keyword, '.', equipment_keyword, '.', resource_code),
                       resource_code, 'resource_match', if(status = 'active', 1, 0), priority,
                       json_object('operationKeyword', operation_keyword, 'workCenterKeyword', work_center_keyword,
                                   'equipmentKeyword', equipment_keyword, 'resourceCode', resource_code),
                       remark, created_at, updated_at, 'erp_schedule_resource_rule', id
                from erp_schedule_resource_rule
                """, "erp_schedule_resource_rule");
        return rows;
    }

    private int consolidateMasterData() {
        int rows = 0;
        rows += executeIfTablesExist("erp_md_customer -> erp_customer", """
                insert ignore into erp_customer
                (customer_code, customer_name, customer_level, region, owner_name, status, created_at, updated_at)
                select customer_code, customer_name, customer_level, region, owner_name, status, created_at, updated_at
                from erp_md_customer
                """, "erp_md_customer", "erp_customer");
        rows += executeIfTablesExist("erp_md_warehouse -> erp_warehouse", """
                insert ignore into erp_warehouse
                (warehouse_code, warehouse_name, region, status, created_at, updated_at)
                select warehouse_code, warehouse_name, location, status, created_at, updated_at
                from erp_md_warehouse
                """, "erp_md_warehouse", "erp_warehouse");
        rows += executeIfTablesExist("erp_md_inventory_balance -> erp_inventory_balance", """
                insert ignore into erp_inventory_balance
                (item_code, item_name, warehouse_code, warehouse_name, location_code, on_hand_qty, available_qty,
                 reserved_qty, frozen_qty, inventory_status, source_document, created_at, updated_at)
                select material_code, material_name, warehouse_code, warehouse_code, 'DEFAULT', available_qty + locked_qty,
                       available_qty, locked_qty, 0, status, concat('safety_stock=', safety_stock), created_at, updated_at
                from erp_md_inventory_balance
                """, "erp_md_inventory_balance", "erp_inventory_balance");
        rows += executeIfTablesExist("erp_md_supplier -> erp_supplier", """
                insert ignore into erp_supplier
                (supplier_code, supplier_name, category, lead_time_days, contact_name, phone, status, remark,
                 created_at, updated_at)
                select supplier_code, supplier_name, category, lead_time_days, contact_name, phone, status, remark,
                       created_at, updated_at
                from erp_md_supplier
                """, "erp_md_supplier", "erp_supplier");
        rows += executeIfTablesExist("erp_md_purchase_material -> erp_material", """
                insert ignore into erp_material
                (material_code, material_name, unit, supplier_code, min_purchase_qty, lead_time_days, safety_stock,
                 status, remark, created_at, updated_at)
                select material_code, material_name, unit, supplier_code, min_purchase_qty, lead_time_days,
                       safety_stock, status, remark, created_at, updated_at
                from erp_md_purchase_material
                """, "erp_md_purchase_material", "erp_material");
        return rows;
    }

    private int consolidateProductAttributes() {
        return executeIfTablesExist("product_attribute -> product_attribute_value", """
                insert ignore into product_attribute_value
                (product_id, template_id, attr_code, attr_name, attr_value, attr_unit, source, created_at, updated_at)
                select product_id, null,
                       lower(replace(replace(trim(attr_name), ' ', '_'), '-', '_')),
                       attr_name, attr_value, attr_unit, source, created_at, updated_at
                from product_attribute
                """, "product_attribute", "product_attribute_value");
    }

    private int executeIfTablesExist(String description, String sql, String... requiredTables) {
        for (String table : requiredTables) {
            if (!tableExists(table)) {
                log.debug("ERP legacy consolidation skipped {} because table {} is missing", description, table);
                return 0;
            }
        }
        try {
            int rows = jdbcTemplate.update(sql);
            log.debug("ERP legacy consolidation {} affected {} rows", description, rows);
            return rows;
        } catch (Exception e) {
            log.debug("ERP legacy consolidation skipped {}: {}", description, e.getMessage());
            return 0;
        }
    }

    private boolean tableExists(String tableName) {
        try {
            Integer count = jdbcTemplate.queryForObject("""
                    select count(*)
                    from information_schema.tables
                    where table_schema = database()
                      and table_name = ?
                    """, Integer.class, tableName);
            return count != null && count > 0;
        } catch (Exception e) {
            log.debug("ERP legacy consolidation could not check table {}: {}", tableName, e.getMessage());
            return false;
        }
    }
}
