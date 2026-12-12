-- KnowFlow PostgreSQL schema for local development.
-- This script is idempotent and is executed by KnowFlowSchemaInitializer.

create table if not exists kf_user (
  id bigserial primary key,
  username varchar(64) not null unique,
  display_name varchar(64) not null,
  email varchar(128),
  department varchar(64),
  role_code varchar(32) not null default 'staff',
  status varchar(16) not null default 'normal',
  last_active_time timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted boolean not null default false,
  constraint ck_kf_user_role check (role_code in ('super_admin', 'kb_admin', 'manager', 'staff')),
  constraint ck_kf_user_status check (status in ('normal', 'warning', 'disabled'))
);

create table if not exists kf_knowledge_base (
  id varchar(64) primary key,
  name varchar(100) not null,
  icon varchar(16),
  category varchar(64),
  description text,
  owner_user_id bigint references kf_user(id),
  status varchar(16) not null default 'new',
  document_count integer not null default 0,
  chunk_count integer not null default 0,
  hit_rate numeric(5, 2),
  sort_order integer not null default 0,
  created_by bigint references kf_user(id),
  updated_by bigint references kf_user(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted boolean not null default false,
  constraint ck_kf_kb_status check (status in ('new', 'normal', 'warning', 'danger', 'disabled')),
  constraint ck_kf_kb_hit_rate check (hit_rate is null or (hit_rate >= 0 and hit_rate <= 100))
);

create table if not exists kf_document (
  id bigserial primary key,
  kb_id varchar(64) not null references kf_knowledge_base(id),
  name varchar(200) not null,
  original_filename varchar(255),
  file_ext varchar(16),
  file_size bigint,
  source_type varchar(16) not null default 'file',
  source_url text,
  storage_path text,
  content_sha256 char(64),
  status varchar(16) not null default 'queued',
  progress integer not null default 0,
  chunk_count integer not null default 0,
  error_message text,
  uploader_user_id bigint references kf_user(id),
  uploaded_at timestamptz not null default now(),
  parsed_at timestamptz,
  updated_at timestamptz not null default now(),
  deleted boolean not null default false,
  constraint ck_kf_doc_source_type check (source_type in ('file', 'url', 'manual')),
  constraint ck_kf_doc_status check (status in ('queued', 'parsing', 'indexing', 'ready', 'failed', 'disabled')),
  constraint ck_kf_doc_progress check (progress >= 0 and progress <= 100)
);

create table if not exists kf_document_chunk (
  id bigserial primary key,
  kb_id varchar(64) not null references kf_knowledge_base(id),
  document_id bigint not null references kf_document(id),
  vector_doc_id varchar(128),
  chunk_index integer not null,
  page_no integer,
  title varchar(200),
  content text not null,
  token_count integer,
  enabled boolean not null default true,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint uq_kf_chunk_doc_index unique (document_id, chunk_index)
);

create table if not exists kf_chat_session (
  id bigserial primary key,
  kb_id varchar(64) references kf_knowledge_base(id),
  title varchar(120) not null,
  user_id bigint references kf_user(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted boolean not null default false
);

create table if not exists kf_chat_message (
  id bigserial primary key,
  session_id bigint not null references kf_chat_session(id),
  role varchar(16) not null,
  content text not null,
  created_at timestamptz not null default now(),
  constraint ck_kf_msg_role check (role in ('user', 'assistant', 'system'))
);

create table if not exists kf_qa_log (
  id bigserial primary key,
  session_id bigint references kf_chat_session(id),
  kb_id varchar(64) references kf_knowledge_base(id),
  question text not null,
  answer text,
  answer_quality varchar(16) not null default 'unknown',
  risk_level varchar(16) not null default 'low',
  citation_count integer not null default 0,
  latency_ms integer,
  user_id bigint references kf_user(id),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint ck_kf_qa_quality check (answer_quality in ('unknown', 'useful', 'useless', 'missed')),
  constraint ck_kf_qa_risk check (risk_level in ('low', 'medium', 'high'))
);

create table if not exists kf_qa_citation (
  id bigserial primary key,
  qa_log_id bigint not null references kf_qa_log(id) on delete cascade,
  document_id bigint references kf_document(id),
  chunk_id bigint references kf_document_chunk(id),
  vector_doc_id varchar(128),
  document_name varchar(200) not null,
  location varchar(120),
  snippet text not null,
  score numeric(8, 6),
  confidence varchar(16) not null default 'medium',
  sort_order integer not null default 0,
  constraint ck_kf_citation_confidence check (confidence in ('high', 'medium', 'low'))
);

create table if not exists kf_sop_template (
  id varchar(64) primary key,
  name varchar(120) not null,
  scene varchar(64),
  owner_user_id bigint references kf_user(id),
  trigger_text text,
  status varchar(16) not null default 'normal',
  usage_count integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  deleted boolean not null default false,
  constraint ck_kf_sop_status check (status in ('normal', 'warning', 'disabled'))
);

create table if not exists kf_sop_step (
  id bigserial primary key,
  sop_id varchar(64) not null references kf_sop_template(id) on delete cascade,
  step_index integer not null,
  content text not null,
  need_approval boolean not null default false,
  created_at timestamptz not null default now(),
  constraint uq_kf_sop_step unique (sop_id, step_index)
);

create table if not exists kf_report_task (
  id bigserial primary key,
  name varchar(160) not null,
  report_type varchar(32) not null,
  status varchar(16) not null default 'queued',
  date_range varchar(120),
  summary text,
  storage_path text,
  owner_user_id bigint references kf_user(id),
  generated_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint ck_kf_report_type check (report_type in ('quality', 'service_review', 'sop_execution')),
  constraint ck_kf_report_status check (status in ('queued', 'generating', 'ready', 'failed'))
);

create index if not exists idx_kf_kb_status on kf_knowledge_base(status) where deleted = false;
create index if not exists idx_kf_document_kb_status on kf_document(kb_id, status) where deleted = false;
create index if not exists idx_kf_document_sha256 on kf_document(content_sha256);
create index if not exists idx_kf_chunk_kb_doc on kf_document_chunk(kb_id, document_id);
create index if not exists idx_kf_chunk_metadata_gin on kf_document_chunk using gin(metadata);
create index if not exists idx_kf_session_user on kf_chat_session(user_id, updated_at desc) where deleted = false;
create index if not exists idx_kf_qa_kb_created on kf_qa_log(kb_id, created_at desc);
create index if not exists idx_kf_qa_quality on kf_qa_log(answer_quality, risk_level);
create index if not exists idx_kf_citation_log on kf_qa_citation(qa_log_id, sort_order);

insert into kf_user (username, display_name, email, department, role_code, status)
values
  ('xiejie', '谢捷', 'xiejie@example.com', '数字化部', 'super_admin', 'normal'),
  ('zhangsan', '张三', 'zhangsan@example.com', '产品部', 'kb_admin', 'normal'),
  ('lisi', '李四', 'lisi@example.com', '客服部', 'manager', 'normal'),
  ('wangwu', '王五', 'wangwu@example.com', '人事部', 'staff', 'warning')
on conflict (username) do update set
  display_name = excluded.display_name,
  email = excluded.email,
  department = excluded.department,
  role_code = excluded.role_code,
  status = excluded.status,
  updated_at = now();

insert into kf_knowledge_base (id, name, icon, category, description, status, document_count, chunk_count, hit_rate, sort_order)
values
  ('product', '产品手册库', '📌', '售前支持', '产品功能、操作说明、版本变更和常见配置问题。', 'normal', 0, 0, 91.00, 10),
  ('service-sop', '售后 SOP 库', '📋', '售后服务', '退货、维修、客户投诉、异常升级等标准流程。', 'warning', 0, 0, 84.00, 20),
  ('hr', 'HR 制度库', '📃', '人事制度', '入离职、请假、报销、绩效和员工手册。', 'danger', 0, 0, 76.00, 30),
  ('maintenance', '设备维修库', '📍', '制造运维', '设备手册、报警码、巡检记录和维修流程。', 'normal', 0, 0, 93.00, 40),
  ('finance', '财务制度库', '🧾', '财务', '费用报销、付款审批、发票和预算制度。', 'new', 0, 0, null, 50)
on conflict (id) do update set
  name = excluded.name,
  icon = excluded.icon,
  category = excluded.category,
  description = excluded.description,
  status = excluded.status,
  sort_order = excluded.sort_order,
  updated_at = now();
