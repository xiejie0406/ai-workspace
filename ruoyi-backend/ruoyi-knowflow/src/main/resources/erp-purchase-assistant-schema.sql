create table if not exists erp_purchase_inquiry (
    id bigint primary key auto_increment,
    task_id varchar(80) not null,
    inquiry_no varchar(80) not null,
    source_type varchar(40) not null default 'ai_chat',
    request_text text null,
    status varchar(40) not null default 'draft',
    buyer varchar(80) null,
    draft_saved tinyint(1) not null default 0,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_purchase_inquiry_task (task_id),
    unique key uk_erp_purchase_inquiry_no (inquiry_no),
    index idx_erp_purchase_inquiry_status (status, updated_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_purchase_inquiry_line (
    id bigint primary key auto_increment,
    task_id varchar(80) not null,
    line_id bigint not null,
    requested_name varchar(200) not null,
    quantity decimal(18,4) not null default 0,
    unit varchar(40) null,
    spec_text varchar(1000) null,
    product_code varchar(80) null,
    matched_product varchar(200) null,
    confidence int not null default 0,
    match_status varchar(40) not null default 'pending_confirm',
    selected_offer_id varchar(80) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_purchase_line_task_line (task_id, line_id),
    index idx_erp_purchase_line_product (product_code),
    constraint fk_erp_purchase_line_task foreign key (task_id) references erp_purchase_inquiry (task_id) on delete cascade
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_supplier_contact (
    id bigint primary key auto_increment,
    task_id varchar(80) not null,
    contact_id bigint not null,
    line_id bigint not null,
    supplier_name varchar(200) not null,
    contact_name varchar(80) null,
    channel varchar(80) null,
    qq varchar(80) null,
    wechat varchar(120) null,
    email varchar(160) null,
    status varchar(40) not null default '待发送',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_supplier_contact_task_contact (task_id, contact_id),
    index idx_erp_supplier_contact_task_line (task_id, line_id),
    constraint fk_erp_supplier_contact_task foreign key (task_id) references erp_purchase_inquiry (task_id) on delete cascade
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_purchase_offer (
    id bigint primary key auto_increment,
    task_id varchar(80) not null,
    offer_id varchar(80) not null,
    line_id bigint not null,
    source_type varchar(40) not null default 'supplier',
    source_name varchar(200) null,
    supplier_name varchar(200) null,
    platform varchar(40) null,
    title varchar(500) null,
    shop varchar(200) null,
    unit_price decimal(18,4) not null default 0,
    lead_time_days int null,
    confidence int null,
    similarity int null,
    source_url varchar(1000) null,
    reply_snapshot text null,
    selected tinyint(1) not null default 0,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_purchase_offer_task_offer (task_id, offer_id),
    index idx_erp_purchase_offer_task_line (task_id, line_id),
    index idx_erp_purchase_offer_source (source_type, platform),
    constraint fk_erp_purchase_offer_task foreign key (task_id) references erp_purchase_inquiry (task_id) on delete cascade
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_purchase_contact_log (
    id bigint primary key auto_increment,
    task_id varchar(80) not null,
    line_id bigint null,
    supplier_name varchar(200) null,
    channel varchar(40) null,
    rpa_mode varchar(40) null,
    request_text text null,
    response_text text null,
    status varchar(40) not null default 'draft',
    external_message_id varchar(160) null,
    created_at datetime not null default current_timestamp,
    index idx_erp_purchase_contact_log_task (task_id, created_at),
    constraint fk_erp_purchase_contact_log_task foreign key (task_id) references erp_purchase_inquiry (task_id) on delete cascade
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_purchase_order_draft (
    id bigint primary key auto_increment,
    task_id varchar(80) not null,
    draft_no varchar(80) not null,
    status varchar(40) not null default 'draft',
    supplier_count int not null default 0,
    total_amount decimal(18,4) not null default 0,
    created_by varchar(80) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_purchase_draft_task (task_id),
    unique key uk_erp_purchase_draft_no (draft_no),
    constraint fk_erp_purchase_draft_task foreign key (task_id) references erp_purchase_inquiry (task_id) on delete cascade
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_purchase_order_draft_line (
    id bigint primary key auto_increment,
    task_id varchar(80) not null,
    line_id bigint not null,
    supplier_name varchar(200) not null,
    item_name varchar(200) not null,
    quantity decimal(18,4) not null default 0,
    unit varchar(40) null,
    unit_price decimal(18,4) not null default 0,
    amount decimal(18,4) not null default 0,
    source_snapshot varchar(1000) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_purchase_draft_line_task_line (task_id, line_id),
    constraint fk_erp_purchase_draft_line_task foreign key (task_id) references erp_purchase_inquiry (task_id) on delete cascade
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;

create table if not exists erp_purchase_ai_audit_log (
    id bigint primary key auto_increment,
    task_id varchar(80) not null,
    action varchar(80) not null,
    detail varchar(1000) null,
    operator_name varchar(80) null,
    created_at datetime not null default current_timestamp,
    index idx_erp_purchase_ai_audit_task (task_id, created_at),
    constraint fk_erp_purchase_ai_audit_task foreign key (task_id) references erp_purchase_inquiry (task_id) on delete cascade
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci;
