create table if not exists erp_planning_bom (
    id bigint primary key auto_increment,
    bom_code varchar(80) not null,
    product_code varchar(80) not null,
    product_name varchar(200) not null,
    version varchar(80) not null,
    material_count int not null default 0,
    key_materials varchar(500) null,
    loss_rate varchar(40) null,
    status varchar(40) not null default '有效',
    risk varchar(500) null,
    items_json json null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_planning_bom_code (bom_code),
    index idx_erp_planning_bom_product (product_code, version)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '排产 BOM 主数据';

create table if not exists erp_planning_routing (
    id bigint primary key auto_increment,
    routing_code varchar(80) not null,
    product_code varchar(80) not null,
    product_name varchar(200) not null,
    version varchar(80) not null,
    status varchar(40) not null default '有效',
    total_hours varchar(80) null,
    operations_json json null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_planning_routing_code (routing_code),
    index idx_erp_planning_routing_product (product_code, version)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '排产工艺路线';

create table if not exists erp_planning_resource (
    id bigint primary key auto_increment,
    resource_code varchar(80) not null,
    workshop varchar(120) not null,
    resource_name varchar(160) not null,
    status varchar(40) not null default '可用',
    equipment_count int not null default 0,
    load_text varchar(40) null,
    shift_text varchar(120) null,
    note varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_planning_resource_code (resource_code),
    index idx_erp_planning_resource_workshop (workshop)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '排产车间产线设备资源';

create table if not exists erp_planning_calendar (
    id bigint primary key auto_increment,
    line_code varchar(80) not null,
    line_name varchar(160) not null,
    status varchar(40) not null default '可用',
    load_text varchar(40) null,
    impact varchar(500) null,
    slots_json json null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_planning_calendar_line (line_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '排产设备日历';

create table if not exists erp_planning_order (
    id bigint primary key auto_increment,
    order_no varchar(80) not null,
    customer varchar(200) null,
    product_code varchar(80) not null,
    product_name varchar(200) not null,
    qty varchar(80) not null,
    due_date varchar(40) null,
    priority varchar(40) not null default '普通',
    workshop varchar(120) null,
    readiness varchar(40) not null default '可排产',
    risk varchar(500) null,
    risks_json json null,
    status varchar(40) not null default 'pending',
    source_type varchar(40) null,
    source_id bigint null,
    source_line_id bigint null,
    source_no varchar(80) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_planning_order_no (order_no),
    index idx_erp_planning_order_source (source_type, source_id, source_line_id),
    index idx_erp_planning_order_filter (workshop, priority, readiness)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '排产订单池';

create table if not exists erp_schedule_plan (
    id bigint primary key auto_increment,
    plan_id varchar(120) not null,
    plan_no varchar(120) not null,
    plan_status varchar(40) not null default 'draft',
    selected_order_ids_json json null,
    readiness_json json null,
    gantt_days_json json null,
    gantt_rows_json json null,
    schedule_metrics_json json null,
    adjusted_metrics_json json null,
    impact_rows_json json null,
    publish_impacts_json json null,
    publish_rows_json json null,
    publish_checks_json json null,
    explanation_json json null,
    adjustments_json json null,
    published_at datetime null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_schedule_plan_id (plan_id),
    index idx_erp_schedule_plan_status (plan_status, updated_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '排产方案';

alter table erp_planning_order add column source_type varchar(40) null;
alter table erp_planning_order add column source_id bigint null;
alter table erp_planning_order add column source_line_id bigint null;
alter table erp_planning_order add column source_no varchar(80) null;
alter table erp_planning_order add index idx_erp_planning_order_source (source_type, source_id, source_line_id);

insert ignore into erp_planning_bom
(bom_code, product_code, product_name, version, material_count, key_materials, loss_rate, status, risk, items_json)
values
('BOM-FG-HSG-2401-V3', 'FG-HSG-2401', '智能控制器外壳套件', 'BOM-V3', 8, 'ABS 原料、黑色色粉、M3 铜螺母、包装彩盒', '2.5%', '有效', '可进入排产，包装彩盒需关注库存',
'[{"materialCode":"RM-ABS-001","materialName":"ABS 原料","unit":"KG","qtyPer":1.2,"lossRate":0.025,"availableQty":4200,"requiredQty":3840,"status":"齐套"},{"materialCode":"PK-BOX-008","materialName":"包装彩盒","unit":"PCS","qtyPer":1,"lossRate":0.012,"availableQty":4100,"requiredQty":5000,"status":"缺料"}]'),
('BOM-FG-PNL-1188-V2', 'FG-PNL-1188', '控制面板组件', 'BOM-V2', 6, 'PC 面板、喷涂底漆、丝印油墨、保护膜', '3.0%', '有效', '喷涂物料齐套，丝印油墨低库存',
'[{"materialCode":"RM-PC-022","materialName":"PC 面板","unit":"PCS","qtyPer":1,"lossRate":0.02,"availableQty":2400,"requiredQty":1800,"status":"齐套"},{"materialCode":"RM-INK-011","materialName":"丝印油墨","unit":"KG","qtyPer":0.03,"lossRate":0.03,"availableQty":62,"requiredQty":54,"status":"低库存"}]'),
('BOM-FG-KIT-0906-D1', 'FG-KIT-0906', '出口包装套件', 'BOM-D1', 5, '彩盒、说明书、泡棉、外箱、标签', '1.2%', '需补齐', '缺少标签用量，不能发布正式排产',
'[{"materialCode":"PK-LABEL-002","materialName":"标签","unit":"PCS","qtyPer":0,"lossRate":0,"availableQty":0,"requiredQty":0,"status":"用量缺失"}]'),
('BOM-SF-CASE-3340-V1', 'SF-CASE-3340', '半成品壳体', 'BOM-V1', 4, 'ABS 原料、母粒、铜螺母、脱模剂', '2.0%', '草稿', '可做模拟排产，需工艺主管确认',
'[{"materialCode":"RM-ABS-001","materialName":"ABS 原料","unit":"KG","qtyPer":0.9,"lossRate":0.02,"availableQty":4200,"requiredQty":2340,"status":"齐套"}]');

insert ignore into erp_planning_routing
(routing_code, product_code, product_name, version, status, total_hours, operations_json)
values
('ROUTE-FG-HSG-2401-V4', 'FG-HSG-2401', '智能控制器外壳套件', '工艺 V4', '有效', '28.5h / 批',
'[{"no":"010","name":"注塑成型","workCenter":"注塑车间 / 注塑 A 线","equipment":"注塑机 01-03","hours":"14h","changeover":"45min","quality":"首件检验"},{"no":"020","name":"喷涂","workCenter":"喷涂车间 / 喷涂 B 线","equipment":"喷涂线 02","hours":"8h","changeover":"90min","quality":"颜色巡检"},{"no":"030","name":"组装","workCenter":"总装车间 / 组装 2 线","equipment":"电批工位","hours":"5h","changeover":"20min","quality":"功能抽检"},{"no":"040","name":"包装入库","workCenter":"包装区","equipment":"封箱机 01","hours":"1.5h","changeover":"10min","quality":"外观终检"}]'),
('ROUTE-FG-PNL-1188-V2', 'FG-PNL-1188', '控制面板组件', '工艺 V2', '有效', '19h / 批',
'[{"no":"010","name":"裁切","workCenter":"加工车间 / 裁切区","equipment":"裁切机 02","hours":"4h","changeover":"30min","quality":"尺寸检验"},{"no":"020","name":"喷涂","workCenter":"喷涂车间 / 喷涂 B 线","equipment":"喷涂线 02","hours":"7h","changeover":"80min","quality":"颜色巡检"},{"no":"030","name":"丝印","workCenter":"丝印区","equipment":"丝印机 01","hours":"5h","changeover":"60min","quality":"图案检验"},{"no":"040","name":"覆膜包装","workCenter":"包装区","equipment":"覆膜机 01","hours":"3h","changeover":"15min","quality":"外观终检"}]'),
('ROUTE-FG-KIT-0906-D1', 'FG-KIT-0906', '出口包装套件', '工艺 D1', '需补齐', '待确认',
'[{"no":"010","name":"彩盒折叠","workCenter":"包装区","equipment":"折盒机 01","hours":"待补","changeover":"15min","quality":"外观抽检"},{"no":"020","name":"装箱","workCenter":"包装区","equipment":"人工工位","hours":"3h","changeover":"10min","quality":"数量复核"}]');

insert ignore into erp_planning_resource
(resource_code, workshop, resource_name, status, equipment_count, load_text, shift_text, note)
values
('RES-INJ-A', '注塑车间', '注塑 A 线', '可用', 6, '91%', '白班 + 晚班', '可执行外壳、半成品壳体等注塑工序，支持换模时间配置。'),
('RES-PAINT-B', '喷涂车间', '喷涂 B 线', '高负荷', 2, '94%', '白班', '当前为主要瓶颈资源，同色合批可减少换色损耗。'),
('RES-ASM-2', '总装车间', '组装 2 线', '可用', 12, '82%', '白班 + 周六', '承接外壳套件和控制面板组件，人员班组可临时扩容。'),
('RES-PACK-P1', '包装区', '包装线 P1', '可用', 4, '68%', '白班', '包装资源宽松，可作为排产缓冲区。');

insert ignore into erp_planning_calendar
(line_code, line_name, status, load_text, impact, slots_json)
values
('LINE-INJ-A', '注塑 A 线', '可用', '91%', '05-02 已安排急单注塑，05-05 还有 6 小时缓冲，可承接小批量插单。',
'[{"day":"05-02","text":"急单生产","time":"08:00-22:00","type":"busy"},{"day":"05-03","text":"正常生产","time":"08:00-18:00","type":"normal"},{"day":"05-04","text":"换模维护","time":"14:00-16:00","type":"maintain"},{"day":"05-05","text":"可用缓冲","time":"6h","type":"free"},{"day":"05-06","text":"正常生产","time":"08:00-18:00","type":"normal"},{"day":"05-07","text":"周末停机","time":"停机","type":"off"}]'),
('LINE-PAINT-B', '喷涂 B 线', '高负荷', '94%', '05-03 是瓶颈窗口，如插入急单需要加班 6 小时或转外协。',
'[{"day":"05-02","text":"同色合批","time":"08:00-18:00","type":"busy"},{"day":"05-03","text":"瓶颈满载","time":"08:00-22:00","type":"danger"},{"day":"05-04","text":"颜色切换","time":"2 次","type":"maintain"},{"day":"05-05","text":"正常生产","time":"08:00-18:00","type":"normal"},{"day":"05-06","text":"可外协","time":"待确认","type":"free"},{"day":"05-07","text":"周末停机","time":"停机","type":"off"}]');

insert ignore into erp_planning_order
(order_no, customer, product_code, product_name, qty, due_date, priority, workshop, readiness, risk, risks_json)
values
('SO-24018', '华南客户 A', 'FG-HSG-2401', '智能控制器外壳套件', '3200 PCS', '2026-05-06', '急单', '注塑车间', '可排产', '喷涂 B 线负荷偏高', '["capacity"]'),
('SO-24019', '华东客户 B', 'FG-PNL-1188', '控制面板组件', '1800 PCS', '2026-05-08', '高', '喷涂车间', '可排产', '丝印油墨低库存', '["stock"]'),
('SO-24022', '出口客户 C', 'FG-KIT-0906', '出口包装套件', '5000 PCS', '2026-05-07', '高', '总装车间', '阻塞', 'BOM 标签用量缺失，包装彩盒缺 900 PCS', '["bom","material"]'),
('MO-10082', '内部备货', 'SF-CASE-3340', '半成品壳体', '2600 PCS', '2026-05-09', '普通', '注塑车间', '有风险', '工艺路线为草稿，需工艺主管确认', '["routing"]'),
('SO-24026', '华北客户 D', 'FG-HSG-2401', '智能控制器外壳套件', '1200 PCS', '2026-05-10', '普通', '喷涂车间', '有风险', '喷涂 B 线 05-03 瓶颈，可考虑外协', '["capacity"]');

create table if not exists erp_schedule_plan_task (
    id bigint primary key auto_increment,
    plan_id varchar(120) not null,
    task_id varchar(120) not null,
    order_no varchar(80) null,
    product_code varchar(80) null,
    product_name varchar(200) null,
    operation_no varchar(40) null,
    operation_name varchar(120) null,
    resource_code varchar(80) null,
    resource_name varchar(160) null,
    start_time datetime null,
    end_time datetime null,
    duration_hours decimal(10,2) not null default 0,
    left_percent int not null default 0,
    width_percent int not null default 10,
    task_level varchar(40) not null default 'normal',
    lock_flag tinyint not null default 0,
    source_type varchar(40) not null default 'algorithm',
    risk_text varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_schedule_plan_task (plan_id, task_id),
    index idx_erp_schedule_task_plan_resource (plan_id, resource_code, start_time),
    index idx_erp_schedule_task_order (order_no)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '排产任务明细';

create table if not exists erp_schedule_plan_adjustment (
    id bigint primary key auto_increment,
    plan_id varchar(120) not null,
    task_id varchar(120) null,
    adjustment_type varchar(60) not null,
    before_json json null,
    after_json json null,
    impact_text varchar(800) null,
    operator_name varchar(80) not null default '计划员',
    created_at datetime not null default current_timestamp,
    index idx_erp_schedule_adjustment_plan (plan_id, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '排产人工调整记录';

create table if not exists erp_schedule_plan_version (
    id bigint primary key auto_increment,
    plan_id varchar(120) not null,
    version_no int not null,
    version_type varchar(60) not null,
    snapshot_json json not null,
    operator_name varchar(80) not null default '计划员',
    remark varchar(500) null,
    created_at datetime not null default current_timestamp,
    unique key uk_erp_schedule_plan_version (plan_id, version_no),
    index idx_erp_schedule_plan_version_plan (plan_id, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '排产方案版本快照';

create table if not exists erp_readiness_check_batch (
    id bigint primary key auto_increment,
    batch_no varchar(120) not null,
    plan_id varchar(120) null,
    selected_order_ids_json json null,
    status varchar(40) not null,
    summary_text varchar(800) null,
    operator_name varchar(80) not null default '计划员',
    created_at datetime not null default current_timestamp,
    unique key uk_erp_readiness_check_batch_no (batch_no)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '齐套检查批次';

create table if not exists erp_readiness_check_item (
    id bigint primary key auto_increment,
    batch_no varchar(120) not null,
    order_no varchar(80) null,
    product_code varchar(80) null,
    material_code varchar(80) null,
    material_name varchar(160) null,
    required_qty decimal(18,4) not null default 0,
    available_qty decimal(18,4) not null default 0,
    locked_qty decimal(18,4) not null default 0,
    on_order_qty decimal(18,4) not null default 0,
    shortage_qty decimal(18,4) not null default 0,
    status varchar(40) not null,
    suggestion varchar(500) null,
    created_at datetime not null default current_timestamp,
    index idx_erp_readiness_check_item_batch (batch_no),
    index idx_erp_readiness_check_item_material (material_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '齐套检查物料明细';

create table if not exists erp_schedule_plan_risk (
    id bigint primary key auto_increment,
    plan_id varchar(120) not null,
    order_no varchar(80) null,
    risk_key varchar(80) not null,
    risk_level varchar(40) not null,
    risk_title varchar(160) not null,
    risk_text varchar(800) null,
    suggestion varchar(300) null,
    resolved tinyint not null default 0,
    created_at datetime not null default current_timestamp,
    index idx_erp_schedule_risk_plan (plan_id, risk_level)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '排产风险明细';

create table if not exists erp_schedule_plan_explain_log (
    id bigint primary key auto_increment,
    plan_id varchar(120) not null,
    model_name varchar(120) null,
    prompt_text text null,
    explanation_text text null,
    fallback_flag tinyint not null default 0,
    created_at datetime not null default current_timestamp,
    index idx_erp_schedule_explain_plan (plan_id, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '排产 AI 解释日志';

create table if not exists erp_schedule_ai_suggestion (
    id bigint primary key auto_increment,
    plan_id varchar(120) not null,
    suggestion_type varchar(60) not null,
    title varchar(160) not null,
    detail varchar(800) null,
    impact_text varchar(800) null,
    status varchar(40) not null default 'pending',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    index idx_erp_schedule_ai_suggestion_plan (plan_id, status)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '排产 AI 建议';

create table if not exists erp_schedule_publish_log (
    id bigint primary key auto_increment,
    plan_id varchar(120) not null,
    publish_status varchar(40) not null default 'published',
    impact_json json null,
    operator_name varchar(80) not null default '计划员',
    created_at datetime not null default current_timestamp,
    index idx_erp_schedule_publish_plan (plan_id, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '排产发布日志';

create table if not exists erp_production_task_draft (
    id bigint primary key auto_increment,
    draft_no varchar(120) not null,
    plan_id varchar(120) not null,
    order_no varchar(80) null,
    operation_name varchar(120) null,
    resource_name varchar(160) null,
    start_time datetime null,
    end_time datetime null,
    owner varchar(80) null,
    status varchar(40) not null default '待确认',
    audit_note varchar(800) null,
    created_at datetime not null default current_timestamp,
    unique key uk_erp_production_task_draft_no (draft_no),
    index idx_erp_production_task_plan (plan_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '生产任务草稿';

create table if not exists erp_purchase_request_draft (
    id bigint primary key auto_increment,
    draft_no varchar(120) not null,
    plan_id varchar(120) not null,
    order_no varchar(80) null,
    material_code varchar(80) null,
    material_name varchar(160) null,
    required_qty varchar(80) null,
    due_date varchar(40) null,
    supplier_name varchar(160) null,
    status varchar(40) not null default '待确认',
    audit_note varchar(800) null,
    created_at datetime not null default current_timestamp,
    unique key uk_erp_purchase_request_draft_no (draft_no),
    index idx_erp_purchase_request_plan (plan_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '采购需求草稿';

create table if not exists erp_warehouse_prepare_draft (
    id bigint primary key auto_increment,
    draft_no varchar(120) not null,
    plan_id varchar(120) not null,
    order_no varchar(80) null,
    material_name varchar(160) null,
    warehouse_name varchar(160) null,
    prepare_qty varchar(80) null,
    prepare_time varchar(80) null,
    status varchar(40) not null default '待确认',
    audit_note varchar(800) null,
    created_at datetime not null default current_timestamp,
    unique key uk_erp_warehouse_prepare_draft_no (draft_no),
    index idx_erp_warehouse_prepare_plan (plan_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '仓储备料草稿';

create table if not exists erp_sales_delivery_notice (
    id bigint primary key auto_increment,
    notice_no varchar(120) not null,
    plan_id varchar(120) not null,
    order_no varchar(80) null,
    customer varchar(200) null,
    due_date varchar(40) null,
    risk_text varchar(800) null,
    suggestion varchar(500) null,
    status varchar(40) not null default '待确认',
    created_at datetime not null default current_timestamp,
    unique key uk_erp_sales_delivery_notice_no (notice_no),
    index idx_erp_sales_notice_plan (plan_id)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '销售交期提醒';

create table if not exists erp_md_supplier (
    id bigint primary key auto_increment,
    supplier_code varchar(80) not null,
    supplier_name varchar(160) not null,
    category varchar(80) null,
    lead_time_days int not null default 7,
    contact_name varchar(80) null,
    phone varchar(80) null,
    status varchar(40) not null default '启用',
    remark varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_md_supplier_code (supplier_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '采购供应商基础资料';

create table if not exists erp_md_purchase_material (
    id bigint primary key auto_increment,
    material_code varchar(80) not null,
    material_name varchar(160) not null,
    unit varchar(40) not null default 'PCS',
    supplier_code varchar(80) null,
    min_purchase_qty decimal(18,4) not null default 0,
    lead_time_days int not null default 7,
    safety_stock decimal(18,4) not null default 0,
    status varchar(40) not null default '启用',
    remark varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_md_purchase_material_code (material_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '采购物料基础资料';

create table if not exists erp_md_warehouse (
    id bigint primary key auto_increment,
    warehouse_code varchar(80) not null,
    warehouse_name varchar(160) not null,
    location varchar(160) null,
    manager varchar(80) null,
    status varchar(40) not null default '启用',
    remark varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_md_warehouse_code (warehouse_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '仓库基础资料';

create table if not exists erp_md_inventory_balance (
    id bigint primary key auto_increment,
    material_code varchar(80) not null,
    material_name varchar(160) not null,
    warehouse_code varchar(80) null,
    available_qty decimal(18,4) not null default 0,
    locked_qty decimal(18,4) not null default 0,
    safety_stock decimal(18,4) not null default 0,
    status varchar(40) not null default '正常',
    remark varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_md_inventory_material_wh (material_code, warehouse_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '库存余额基础资料';

create table if not exists erp_md_customer (
    id bigint primary key auto_increment,
    customer_code varchar(80) not null,
    customer_name varchar(160) not null,
    customer_level varchar(40) null,
    region varchar(80) null,
    owner_name varchar(80) null,
    priority_weight int not null default 1,
    status varchar(40) not null default '启用',
    remark varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_md_customer_code (customer_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '销售客户基础资料';

create table if not exists erp_md_sales_order (
    id bigint primary key auto_increment,
    order_no varchar(80) not null,
    customer_code varchar(80) null,
    customer_name varchar(160) null,
    product_code varchar(80) null,
    product_name varchar(200) null,
    qty varchar(80) null,
    promise_date varchar(40) null,
    priority varchar(40) not null default '普通',
    status varchar(40) not null default '待排产',
    remark varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_md_sales_order_no (order_no)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '销售订单基础资料';

create table if not exists erp_schedule_resource_rule (
    id bigint primary key auto_increment,
    operation_keyword varchar(120) not null default '',
    work_center_keyword varchar(120) not null default '',
    equipment_keyword varchar(120) not null default '',
    resource_code varchar(80) not null,
    priority int not null default 100,
    status varchar(40) not null default 'active',
    remark varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_schedule_resource_rule (operation_keyword, work_center_keyword, equipment_keyword, resource_code),
    index idx_erp_schedule_resource_rule_status (status, priority),
    index idx_erp_schedule_resource_rule_resource (resource_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '排程工序资源匹配规则';

create table if not exists erp_purchase_order_inbound (
    id bigint primary key auto_increment,
    inbound_no varchar(120) not null,
    material_code varchar(80) not null,
    material_name varchar(160) not null,
    inbound_qty decimal(18,4) not null default 0,
    expected_date varchar(40) null,
    supplier_code varchar(80) null,
    status varchar(40) not null default 'open',
    remark varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_purchase_order_inbound_no (inbound_no),
    index idx_erp_purchase_order_inbound_material (material_code, status, expected_date)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '采购在途预计到货';

create table if not exists erp_material_substitute (
    id bigint primary key auto_increment,
    material_code varchar(80) not null,
    material_name varchar(160) null,
    substitute_material_code varchar(80) not null,
    substitute_material_name varchar(160) null,
    conversion_rate decimal(18,6) not null default 1,
    priority int not null default 100,
    status varchar(40) not null default 'active',
    remark varchar(500) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    unique key uk_erp_material_substitute_pair (material_code, substitute_material_code),
    index idx_erp_material_substitute_material (material_code, status, priority)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = '物料替代策略';

insert ignore into erp_md_supplier
(supplier_code, supplier_name, category, lead_time_days, contact_name, phone, status, remark)
values
('SUP-PK-001', '华南包装材料厂', '包装材料', 5, '陈经理', '13800000001', '启用', '彩盒、标签、外箱主供应商'),
('SUP-RM-002', '东莞工程塑料有限公司', '原材料', 3, '李工', '13800000002', '启用', 'ABS、PC 原料');

insert ignore into erp_md_purchase_material
(material_code, material_name, unit, supplier_code, min_purchase_qty, lead_time_days, safety_stock, status, remark)
values
('PK-BOX-008', '包装彩盒', 'PCS', 'SUP-PK-001', 1000, 5, 2000, '启用', '排产缺料时自动生成催料草稿'),
('PK-LABEL-002', '标签', 'PCS', 'SUP-PK-001', 5000, 4, 3000, '启用', '出口包装套件关键物料'),
('RM-ABS-001', 'ABS 原料', 'KG', 'SUP-RM-002', 500, 3, 1200, '启用', '注塑主要原料');

insert ignore into erp_md_warehouse
(warehouse_code, warehouse_name, location, manager, status, remark)
values
('WH-RM', '原料仓', '一号厂房东侧', '王仓管', '启用', 'ABS、PC、油墨等原材料'),
('WH-PK', '包装仓', '二号厂房一层', '赵仓管', '启用', '彩盒、标签、外箱');

insert ignore into erp_md_inventory_balance
(material_code, material_name, warehouse_code, available_qty, locked_qty, safety_stock, status, remark)
values
('PK-BOX-008', '包装彩盒', 'WH-PK', 4100, 0, 2000, '偏低', 'SO-24022 预计缺 900 PCS'),
('PK-LABEL-002', '标签', 'WH-PK', 0, 0, 3000, '缺货', 'BOM 用量也待补齐'),
('RM-ABS-001', 'ABS 原料', 'WH-RM', 4200, 800, 1200, '正常', '可覆盖当前注塑排产');

insert ignore into erp_md_customer
(customer_code, customer_name, customer_level, region, owner_name, priority_weight, status, remark)
values
('CUST-SOUTH-A', '华南客户 A', 'A', '华南', '销售一组', 10, '启用', '急单优先保障客户'),
('CUST-EAST-B', '华东客户 B', 'B', '华东', '销售二组', 6, '启用', '常规重点客户'),
('CUST-EXPORT-C', '出口客户 C', 'A', '海外', '外贸组', 9, '启用', '交期风险需提前同步');

insert ignore into erp_md_sales_order
(order_no, customer_code, customer_name, product_code, product_name, qty, promise_date, priority, status, remark)
values
('SO-24018', 'CUST-SOUTH-A', '华南客户 A', 'FG-HSG-2401', '智能控制器外壳套件', '3200 PCS', '2026-05-06', '急单', '待排产', '喷涂瓶颈需优先保障'),
('SO-24019', 'CUST-EAST-B', '华东客户 B', 'FG-PNL-1188', '控制面板组件', '1800 PCS', '2026-05-08', '高', '待排产', '丝印油墨低库存'),
('SO-24022', 'CUST-EXPORT-C', '出口客户 C', 'FG-KIT-0906', '出口包装套件', '5000 PCS', '2026-05-07', '高', '待排产', 'BOM 与包装物料阻塞');

insert ignore into erp_schedule_resource_rule
(operation_keyword, work_center_keyword, equipment_keyword, resource_code, priority, status, remark)
values
('注塑', '', '', 'RES-INJ-A', 10, 'active', '注塑类工序默认匹配注塑 A 线'),
('喷涂', '', '', 'RES-PAINT-B', 20, 'active', '喷涂类工序默认匹配喷涂 B 线'),
('组装', '', '', 'RES-ASM-2', 30, 'active', '组装类工序默认匹配组装 2 线'),
('包装', '', '', 'RES-PACK-P1', 40, 'active', '包装类工序默认匹配包装线 P1');

insert ignore into erp_purchase_order_inbound
(inbound_no, material_code, material_name, inbound_qty, expected_date, supplier_code, status, remark)
values
('PO-IN-240501', 'PK-BOX-008', '包装彩盒', 0, '2026-05-05', 'SUP-PK-001', 'open', '当前样例缺口无法完全覆盖，用于触发采购催料'),
('PO-IN-240502', 'RM-INK-011', '丝印油墨', 30, '2026-05-04', null, 'open', '用于低库存补充'),
('PO-IN-240503', 'RM-ABS-001', 'ABS 原料', 300, '2026-05-04', 'SUP-RM-002', 'confirmed', '常规原材料在途');

insert ignore into erp_material_substitute
(material_code, material_name, substitute_material_code, substitute_material_name, conversion_rate, priority, status, remark)
values
('PK-BOX-008', '包装彩盒', 'PK-BOX-ALT-008', '通用彩盒替代版', 1, 10, 'active', '需销售确认外观差异'),
('RM-INK-011', '丝印油墨', 'RM-INK-ALT-011', '兼容丝印油墨', 1, 10, 'active', '需质检确认颜色偏差');
