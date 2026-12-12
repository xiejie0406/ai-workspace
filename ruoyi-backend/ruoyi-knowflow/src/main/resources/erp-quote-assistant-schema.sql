use yu_ai_agent;

create table if not exists erp_customer (
    id bigint primary key auto_increment,
    customer_code varchar(80) not null,
    customer_name varchar(200) not null,
    customer_level varchar(40) not null default 'B',
    region varchar(120) null,
    industry varchar(120) null,
    owner_name varchar(80) null,
    credit_limit decimal(18,4) null,
    overdue_amount decimal(18,4) null,
    status varchar(32) not null default 'active',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_customer_code (customer_code),
    index idx_erp_customer_name (customer_name)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_customer_contact (
    id bigint primary key auto_increment,
    customer_id bigint not null,
    contact_name varchar(80) not null,
    phone varchar(80) null,
    email varchar(160) null,
    position_name varchar(120) null,
    primary_contact tinyint(1) not null default 0,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    index idx_erp_customer_contact_customer (customer_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_customer_quote_profile (
    id bigint primary key auto_increment,
    customer_id bigint not null,
    default_currency varchar(20) not null default 'CNY',
    default_tax_rate decimal(8,4) not null default 13.0000,
    default_payment_terms varchar(120) null,
    default_delivery_terms varchar(120) null,
    default_valid_days int not null default 14,
    default_target_margin decimal(8,4) not null default 18.0000,
    price_level varchar(40) null,
    risk_note varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_customer_quote_profile_customer (customer_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote (
    id bigint primary key auto_increment,
    quote_no varchar(80) not null,
    quote_title varchar(200) not null,
    customer_id bigint null,
    customer_name varchar(200) null,
    contact_id bigint null,
    currency varchar(20) not null default 'CNY',
    tax_rate decimal(8,4) not null default 13.0000,
    tax_included tinyint(1) not null default 1,
    payment_terms varchar(120) null,
    delivery_terms varchar(120) null,
    valid_until date null,
    quote_status varchar(40) not null default 'draft',
    current_step varchar(40) not null default 'upload',
    pricing_strategy varchar(40) null,
    target_margin decimal(8,4) null,
    total_amount decimal(18,4) not null default 0,
    total_cost decimal(18,4) not null default 0,
    avg_margin_rate decimal(8,4) not null default 0,
    risk_level varchar(40) not null default 'normal',
    risk_summary varchar(1000) null,
    source_type varchar(40) null,
    source_ref varchar(200) null,
    quote_version int not null default 1,
    parent_quote_id bigint null,
    version_locked tinyint(1) not null default 0,
    accepted_by varchar(80) null,
    created_by bigint null,
    approved_by bigint null,
    approved_at datetime null,
    sent_at datetime null,
    accepted_at datetime null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_quote_no (quote_no),
    index idx_erp_quote_customer (customer_id, updated_at),
    index idx_erp_quote_status (quote_status, updated_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

alter table erp_quote add column quote_version int not null default 1;
alter table erp_quote add column parent_quote_id bigint null;
alter table erp_quote add column version_locked tinyint(1) not null default 0;
alter table erp_quote add column accepted_by varchar(80) null;

create table if not exists erp_quote_line (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    line_no int not null,
    customer_item_desc varchar(500) not null,
    customer_part_no varchar(120) null,
    product_id bigint null,
    product_code varchar(80) null,
    product_name varchar(200) null,
    spec_model varchar(300) null,
    quantity decimal(18,4) not null default 0,
    unit varchar(40) null,
    required_delivery_date date null,
    cost_price decimal(18,4) null,
    unit_price decimal(18,4) null,
    discount_rate decimal(8,4) not null default 0,
    margin_rate decimal(8,4) null,
    line_amount decimal(18,4) not null default 0,
    match_status varchar(40) not null default 'unmatched',
    match_confidence decimal(8,4) null,
    pricing_strategy varchar(40) null,
    pricing_explanation varchar(1000) null,
    line_status varchar(40) not null default 'draft',
    risk_flags varchar(500) null,
    remark varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    index idx_erp_quote_line_quote (quote_id, line_no),
    index idx_erp_quote_line_product (product_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

alter table erp_quote_line add column cost_source varchar(80) null;
alter table erp_quote_line add column strategy_version_id bigint null;
alter table erp_quote_line add column strategy_rule_id bigint null;
alter table erp_quote_line add column price_snapshot_id bigint null;

create table if not exists erp_quote_file (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    original_name varchar(255) not null,
    storage_path varchar(500) null,
    file_type varchar(40) not null,
    file_size bigint not null default 0,
    file_purpose varchar(40) not null default 'rfq',
    parse_status varchar(40) not null default 'pending',
    created_at datetime not null default current_timestamp,
    index idx_erp_quote_file_quote (quote_id, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_strategy (
    id bigint primary key auto_increment,
    strategy_code varchar(40) not null,
    strategy_name varchar(120) not null,
    strategy_type varchar(40) not null,
    enabled tinyint(1) not null default 1,
    priority int not null default 100,
    description varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_quote_strategy_code (strategy_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_price_calc_log (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    line_id bigint null,
    strategy_code varchar(40) not null,
    input_summary varchar(1000) null,
    output_summary varchar(1000) null,
    risk_level varchar(40) not null default 'normal',
    created_at datetime not null default current_timestamp,
    index idx_erp_quote_price_calc_quote (quote_id, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_approval (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    approval_type varchar(40) not null,
    approval_status varchar(40) not null default 'pending',
    reason varchar(500) null,
    approver_id bigint null,
    approver_name varchar(80) null,
    approved_at datetime null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    index idx_erp_quote_approval_quote (quote_id, approval_status)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_audit_log (
    id bigint primary key auto_increment,
    quote_id bigint null,
    line_id bigint null,
    action varchar(80) not null,
    before_text text null,
    after_text text null,
    operator_id bigint null,
    operator_name varchar(80) null,
    created_at datetime not null default current_timestamp,
    index idx_erp_quote_audit_quote (quote_id, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_proforma_invoice (
    id bigint primary key auto_increment,
    pi_no varchar(80) not null,
    quote_id bigint not null,
    customer_id bigint null,
    customer_name varchar(200) null,
    currency varchar(20) not null default 'CNY',
    total_amount decimal(18,4) not null default 0,
    pi_status varchar(40) not null default 'draft',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_pi_no (pi_no),
    index idx_erp_pi_quote (quote_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_proforma_invoice_line (
    id bigint primary key auto_increment,
    pi_id bigint not null,
    quote_line_id bigint null,
    line_no int not null,
    product_code varchar(80) null,
    product_name varchar(200) not null,
    quantity decimal(18,4) not null default 0,
    unit varchar(40) null,
    unit_price decimal(18,4) not null default 0,
    line_amount decimal(18,4) not null default 0,
    created_at datetime not null default current_timestamp,
    index idx_erp_pi_line_pi (pi_id, line_no)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_acceptance (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    quote_version int not null default 1,
    accepted_by varchar(80) not null,
    acceptance_channel varchar(40) not null default 'manual',
    attachment_path varchar(500) null,
    customer_note varchar(1000) null,
    audit_snapshot text null,
    accepted_at datetime not null default current_timestamp,
    created_at datetime not null default current_timestamp,
    index idx_erp_quote_acceptance_quote (quote_id, accepted_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_sales_order (
    id bigint primary key auto_increment,
    sales_order_no varchar(80) not null,
    quote_id bigint not null,
    quote_version int not null default 1,
    customer_id bigint null,
    customer_name varchar(200) null,
    currency varchar(20) not null default 'CNY',
    tax_rate decimal(8,4) not null default 13.0000,
    total_amount decimal(18,4) not null default 0,
    payment_terms varchar(120) null,
    delivery_terms varchar(120) null,
    order_status varchar(40) not null default 'draft',
    source_file_ids varchar(500) null,
    remark varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_sales_order_no (sales_order_no),
    index idx_erp_sales_order_quote (quote_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_sales_order_line (
    id bigint primary key auto_increment,
    sales_order_id bigint not null,
    quote_line_id bigint null,
    line_no int not null,
    product_id bigint null,
    product_code varchar(80) null,
    product_name varchar(200) not null,
    customer_part_no varchar(120) null,
    spec_model varchar(200) null,
    quantity decimal(18,4) not null default 0,
    unit varchar(40) null,
    required_delivery_date date null,
    unit_price decimal(18,4) not null default 0,
    tax_rate decimal(8,4) not null default 13.0000,
    line_amount decimal(18,4) not null default 0,
    remark varchar(500) null,
    created_at datetime not null default current_timestamp,
    index idx_erp_so_line_order (sales_order_id, line_no)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

alter table erp_sales_order_line add column customer_part_no varchar(120) null;
alter table erp_sales_order_line add column spec_model varchar(200) null;
alter table erp_sales_order_line add column required_delivery_date date null;

create table if not exists erp_quote_template (
    id bigint primary key auto_increment,
    template_code varchar(60) not null,
    template_name varchar(120) not null,
    template_type varchar(20) not null,
    customer_level varchar(40) null,
    language varchar(20) not null default 'zh-CN',
    template_version int not null default 1,
    publish_status varchar(40) not null default 'published',
    variable_schema text null,
    enabled tinyint(1) not null default 1,
    priority int not null default 100,
    description varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_quote_template_code (template_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

alter table erp_quote_template add column template_version int not null default 1;
alter table erp_quote_template add column publish_status varchar(40) not null default 'published';
alter table erp_quote_template add column variable_schema text null;

create table if not exists erp_quote_ai_action (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    action_type varchar(60) not null,
    action_title varchar(160) not null,
    action_payload text null,
    action_status varchar(40) not null default 'pending_confirm',
    needs_confirm tinyint(1) not null default 1,
    operator_name varchar(80) null,
    created_at datetime not null default current_timestamp,
    executed_at datetime null,
    index idx_erp_quote_ai_action_quote (quote_id, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_source_document (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    file_id bigint null,
    source_type varchar(40) not null,
    original_name varchar(255) null,
    storage_path varchar(500) null,
    parse_status varchar(40) not null default 'pending',
    parser_name varchar(80) null,
    extracted_text mediumtext null,
    parse_error varchar(1000) null,
    ocr_required tinyint(1) not null default 0,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    index idx_erp_quote_source_quote (quote_id, created_at),
    index idx_erp_quote_source_file (file_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_match_candidate (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    line_id bigint not null,
    product_id bigint not null,
    product_code varchar(80) null,
    product_name varchar(200) null,
    spec_model varchar(300) null,
    score decimal(8,4) not null default 0,
    match_source varchar(60) null,
    match_reason varchar(500) null,
    selected tinyint(1) not null default 0,
    created_at datetime not null default current_timestamp,
    index idx_erp_quote_candidate_line (line_id, score),
    index idx_erp_quote_candidate_quote (quote_id, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_strategy_rule (
    id bigint primary key auto_increment,
    rule_code varchar(80) not null,
    strategy_code varchar(40) not null,
    version_id bigint null,
    rule_status varchar(40) not null default 'published',
    rule_name varchar(120) not null,
    customer_level varchar(40) null,
    product_type varchar(80) null,
    min_quantity decimal(18,4) null,
    max_quantity decimal(18,4) null,
    margin_adjustment decimal(8,4) null,
    fixed_margin decimal(8,4) null,
    enabled tinyint(1) not null default 1,
    priority int not null default 100,
    description varchar(500) null,
    published_at datetime null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_quote_strategy_rule_code (rule_code),
    index idx_erp_quote_strategy_rule_strategy (strategy_code, enabled, priority)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

alter table erp_quote_strategy_rule add column version_id bigint null;
alter table erp_quote_strategy_rule add column rule_status varchar(40) not null default 'published';
alter table erp_quote_strategy_rule add column published_at datetime null;

create table if not exists erp_quote_template_block (
    id bigint primary key auto_increment,
    template_id bigint not null,
    block_code varchar(80) not null,
    block_title varchar(120) not null,
    block_type varchar(40) not null default 'text',
    content text null,
    sort_order int not null default 100,
    enabled tinyint(1) not null default 1,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    index idx_erp_quote_template_block_template (template_id, sort_order)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_acceptance_attachment (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    acceptance_id bigint null,
    original_name varchar(255) not null,
    storage_path varchar(500) not null,
    file_size bigint not null default 0,
    file_type varchar(40) null,
    uploaded_by varchar(80) null,
    created_at datetime not null default current_timestamp,
    index idx_erp_quote_acceptance_attachment_quote (quote_id, created_at),
    index idx_erp_quote_acceptance_attachment_acceptance (acceptance_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_parse_job (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    source_document_id bigint null,
    file_id bigint null,
    job_type varchar(40) not null,
    job_status varchar(40) not null default 'pending',
    engine_type varchar(40) null,
    engine_name varchar(120) null,
    confidence_summary varchar(500) null,
    error_message varchar(1000) null,
    created_by varchar(80) null,
    started_at datetime null,
    finished_at datetime null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    index idx_erp_quote_parse_job_quote (quote_id, created_at),
    index idx_erp_quote_parse_job_source (source_document_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_extracted_field (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    line_id bigint null,
    source_document_id bigint null,
    parse_job_id bigint null,
    field_name varchar(80) not null,
    field_label varchar(120) null,
    field_value varchar(1000) null,
    original_value varchar(1000) null,
    source_page varchar(40) null,
    source_snippet varchar(1000) null,
    confidence decimal(8,4) not null default 0,
    review_status varchar(40) not null default 'pending',
    reviewed_by varchar(80) null,
    reviewed_at datetime null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    index idx_erp_quote_extracted_field_quote (quote_id, review_status),
    index idx_erp_quote_extracted_field_line (line_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_review_task (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    source_document_id bigint null,
    field_id bigint null,
    task_type varchar(60) not null,
    task_status varchar(40) not null default 'pending',
    priority varchar(40) not null default 'normal',
    title varchar(200) not null,
    reason varchar(1000) null,
    assigned_role varchar(80) null,
    resolved_by varchar(80) null,
    resolution_note varchar(1000) null,
    resolved_at datetime null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    index idx_erp_quote_review_task_quote (quote_id, task_status, priority),
    index idx_erp_quote_review_task_field (field_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_field_correction (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    line_id bigint null,
    field_id bigint null,
    field_name varchar(80) not null,
    before_value varchar(1000) null,
    after_value varchar(1000) null,
    correction_reason varchar(500) null,
    corrected_by varchar(80) null,
    created_at datetime not null default current_timestamp,
    index idx_erp_quote_field_correction_quote (quote_id, created_at),
    index idx_erp_quote_field_correction_field (field_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_strategy_version (
    id bigint primary key auto_increment,
    strategy_code varchar(40) not null,
    version_no int not null default 1,
    version_name varchar(120) not null,
    version_status varchar(40) not null default 'draft',
    change_note varchar(500) null,
    created_by varchar(80) null,
    published_by varchar(80) null,
    published_at datetime null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_quote_strategy_version (strategy_code, version_no),
    index idx_erp_quote_strategy_version_status (strategy_code, version_status)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_price_snapshot (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    line_id bigint not null,
    strategy_version_id bigint null,
    strategy_rule_id bigint null,
    strategy_code varchar(40) not null,
    cost_source varchar(80) null,
    cost_price decimal(18,4) null,
    unit_price decimal(18,4) null,
    margin_rate decimal(8,4) null,
    line_amount decimal(18,4) null,
    price_explanation varchar(1000) null,
    risk_level varchar(40) not null default 'normal',
    snapshot_type varchar(40) not null default 'formal',
    created_at datetime not null default current_timestamp,
    index idx_erp_quote_price_snapshot_quote (quote_id, created_at),
    index idx_erp_quote_price_snapshot_line (line_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_approval_policy (
    id bigint primary key auto_increment,
    policy_code varchar(80) not null,
    policy_name varchar(120) not null,
    trigger_type varchar(60) not null,
    threshold_value decimal(18,4) null,
    required_role varchar(80) not null default 'sales_manager',
    blocking tinyint(1) not null default 0,
    enabled tinyint(1) not null default 1,
    priority int not null default 100,
    description varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_quote_approval_policy_code (policy_code),
    index idx_erp_quote_approval_policy_enabled (enabled, priority)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_share_link (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    quote_version int not null default 1,
    access_token varchar(120) not null,
    link_status varchar(40) not null default 'active',
    customer_email varchar(160) null,
    created_by varchar(80) null,
    expires_at datetime null,
    revoked_at datetime null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_quote_share_link_token (access_token),
    index idx_erp_quote_share_link_quote (quote_id, link_status)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_customer_action (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    share_link_id bigint null,
    action_type varchar(40) not null,
    customer_name varchar(120) null,
    customer_email varchar(160) null,
    customer_note varchar(1000) null,
    client_ip varchar(80) null,
    created_at datetime not null default current_timestamp,
    index idx_erp_quote_customer_action_quote (quote_id, created_at),
    index idx_erp_quote_customer_action_link (share_link_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_esign_request (
    id bigint primary key auto_increment,
    quote_id bigint not null,
    provider varchar(80) not null,
    external_request_no varchar(120) null,
    sign_status varchar(40) not null default 'created',
    sign_url varchar(500) null,
    request_payload text null,
    created_by varchar(80) null,
    completed_at datetime null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    index idx_erp_quote_esign_request_quote (quote_id, sign_status),
    index idx_erp_quote_esign_request_external (external_request_no)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_quote_esign_callback (
    id bigint primary key auto_increment,
    esign_request_id bigint null,
    quote_id bigint null,
    provider varchar(80) not null,
    callback_status varchar(40) not null,
    callback_payload text null,
    created_at datetime not null default current_timestamp,
    index idx_erp_quote_esign_callback_request (esign_request_id, created_at),
    index idx_erp_quote_esign_callback_quote (quote_id, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;
