create table if not exists erp_warehouse (
    id bigint primary key auto_increment,
    warehouse_code varchar(80) not null,
    warehouse_name varchar(160) not null,
    region varchar(80) null,
    status varchar(32) not null default 'active',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_code (warehouse_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 仓库';

create table if not exists erp_inventory_balance (
    id bigint primary key auto_increment,
    item_code varchar(80) not null,
    item_name varchar(200) not null,
    spec varchar(300) null,
    category varchar(80) null,
    warehouse_code varchar(80) not null,
    warehouse_name varchar(160) not null,
    location_code varchar(80) not null,
    lot_no varchar(120) null,
    inventory_status varchar(32) not null default 'available',
    on_hand_qty decimal(18,4) not null default 0,
    available_qty decimal(18,4) not null default 0,
    reserved_qty decimal(18,4) not null default 0,
    frozen_qty decimal(18,4) not null default 0,
    shelf_life_days int not null default 0,
    stock_age_days int not null default 0,
    last_transaction_at datetime null,
    unit_cost decimal(18,4) not null default 0,
    source_document varchar(120) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inventory_balance_lot (item_code, warehouse_code, location_code, lot_no),
    index idx_erp_inventory_item (item_code, item_name),
    index idx_erp_inventory_warehouse (warehouse_code, location_code),
    index idx_erp_inventory_status (inventory_status)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 库存余额';

create table if not exists erp_inventory_anomaly (
    id bigint primary key auto_increment,
    anomaly_no varchar(80) not null,
    anomaly_type varchar(40) not null,
    title varchar(200) not null,
    severity varchar(32) not null default 'warning',
    item_code varchar(80) null,
    item_name varchar(200) null,
    warehouse_name varchar(160) null,
    location_code varchar(80) null,
    impact varchar(500) null,
    explanation varchar(1000) null,
    suggested_action varchar(1000) null,
    status varchar(32) not null default 'open',
    source_json json null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inventory_anomaly_no (anomaly_no),
    index idx_erp_inventory_anomaly_type (anomaly_type, severity, status),
    index idx_erp_inventory_anomaly_item (item_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 库存异常';

create table if not exists erp_replenishment_suggestion (
    id bigint primary key auto_increment,
    suggestion_no varchar(80) not null,
    item_code varchar(80) not null,
    item_name varchar(200) not null,
    warehouse_name varchar(160) not null,
    available_qty decimal(18,4) not null default 0,
    safety_stock decimal(18,4) not null default 0,
    suggested_qty decimal(18,4) not null default 0,
    reason varchar(1000) null,
    priority varchar(32) not null default 'medium',
    action varchar(200) null,
    status varchar(32) not null default 'open',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_replenishment_suggestion_no (suggestion_no),
    index idx_erp_replenishment_item (item_code),
    index idx_erp_replenishment_priority (priority, status)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 补货建议';

create table if not exists erp_warehouse_task_draft (
    id bigint primary key auto_increment,
    draft_no varchar(80) not null,
    task_type varchar(40) not null,
    title varchar(200) not null,
    priority varchar(32) not null default 'medium',
    status varchar(32) not null default 'draft',
    target varchar(300) null,
    suggestion varchar(1000) null,
    payload_json json null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_task_draft_no (draft_no),
    index idx_erp_warehouse_task_type (task_type, status, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP 仓库任务草稿';

insert into erp_warehouse (warehouse_code, warehouse_name, region)
select 'WH-EAST-FG', '华东成品仓', '华东'
where not exists (select 1 from erp_warehouse where warehouse_code = 'WH-EAST-FG');

insert into erp_warehouse (warehouse_code, warehouse_name, region)
select 'WH-EAST-RM', '华东原料仓', '华东'
where not exists (select 1 from erp_warehouse where warehouse_code = 'WH-EAST-RM');

insert into erp_warehouse (warehouse_code, warehouse_name, region)
select 'WH-SOUTH-FG', '华南成品仓', '华南'
where not exists (select 1 from erp_warehouse where warehouse_code = 'WH-SOUTH-FG');

insert into erp_inventory_balance (item_code, item_name, spec, category, warehouse_code, warehouse_name, location_code, lot_no, inventory_status, on_hand_qty, available_qty, reserved_qty, frozen_qty, shelf_life_days, stock_age_days, last_transaction_at, unit_cost, source_document)
select 'P1001', 'M8 不锈钢螺丝', 'M8*30 / 304', '标准件', 'WH-EAST-FG', '华东成品仓', 'A-01-03', 'LOT20260401', 'available', 420, 280, 120, 20, 160, 18, '2026-05-01 09:12:00', 0.18, 'IN20260401008'
where not exists (select 1 from erp_inventory_balance where item_code = 'P1001' and warehouse_code = 'WH-EAST-FG' and location_code = 'A-01-03' and lot_no = 'LOT20260401');

insert into erp_inventory_balance (item_code, item_name, spec, category, warehouse_code, warehouse_name, location_code, lot_no, inventory_status, on_hand_qty, available_qty, reserved_qty, frozen_qty, shelf_life_days, stock_age_days, last_transaction_at, unit_cost, source_document)
select 'P1001', 'M8 不锈钢螺丝', 'M8*30 / 304', '标准件', 'WH-EAST-FG', '华东成品仓', 'A-01-04', 'LOT20260418', 'available', 360, 360, 0, 0, 177, 12, '2026-04-30 16:45:00', 0.18, 'IN20260418012'
where not exists (select 1 from erp_inventory_balance where item_code = 'P1001' and warehouse_code = 'WH-EAST-FG' and location_code = 'A-01-04' and lot_no = 'LOT20260418');

insert into erp_inventory_balance (item_code, item_name, spec, category, warehouse_code, warehouse_name, location_code, lot_no, inventory_status, on_hand_qty, available_qty, reserved_qty, frozen_qty, shelf_life_days, stock_age_days, last_transaction_at, unit_cost, source_document)
select 'P1002', '注塑外壳 A 款', '黑色 / ABS', '成品', 'WH-EAST-FG', '华东成品仓', 'B-03-02', 'LOT20260210', 'reserved', 180, 24, 156, 0, 95, 81, '2026-04-29 11:20:00', 8.60, 'MO20260210016'
where not exists (select 1 from erp_inventory_balance where item_code = 'P1002' and warehouse_code = 'WH-EAST-FG' and location_code = 'B-03-02' and lot_no = 'LOT20260210');

insert into erp_inventory_balance (item_code, item_name, spec, category, warehouse_code, warehouse_name, location_code, lot_no, inventory_status, on_hand_qty, available_qty, reserved_qty, frozen_qty, shelf_life_days, stock_age_days, last_transaction_at, unit_cost, source_document)
select 'P1003', '包装彩盒', '220*160*80', '包材', 'WH-EAST-RM', '华东原料仓', 'C-02-08', 'LOT20260120', 'available', 900, 140, 720, 40, 25, 102, '2026-04-27 15:08:00', 1.25, 'PO20260120022'
where not exists (select 1 from erp_inventory_balance where item_code = 'P1003' and warehouse_code = 'WH-EAST-RM' and location_code = 'C-02-08' and lot_no = 'LOT20260120');

insert into erp_inventory_balance (item_code, item_name, spec, category, warehouse_code, warehouse_name, location_code, lot_no, inventory_status, on_hand_qty, available_qty, reserved_qty, frozen_qty, shelf_life_days, stock_age_days, last_transaction_at, unit_cost, source_document)
select 'P1004', 'PBT 阻燃原料', 'FR-G30', '原材料', 'WH-EAST-RM', '华东原料仓', 'D-01-01', 'LOT20251218', 'inspection', 600, 0, 0, 600, 240, 134, '2026-04-25 10:05:00', 18.40, 'QC20260425003'
where not exists (select 1 from erp_inventory_balance where item_code = 'P1004' and warehouse_code = 'WH-EAST-RM' and location_code = 'D-01-01' and lot_no = 'LOT20251218');

insert into erp_inventory_balance (item_code, item_name, spec, category, warehouse_code, warehouse_name, location_code, lot_no, inventory_status, on_hand_qty, available_qty, reserved_qty, frozen_qty, shelf_life_days, stock_age_days, last_transaction_at, unit_cost, source_document)
select 'P1005', '客户定制铭牌', '银色拉丝', '辅料', 'WH-SOUTH-FG', '华南成品仓', 'E-04-06', 'LOT20260105', 'available', 1200, 1200, 0, 0, 400, 116, '2026-04-18 14:30:00', 0.72, 'IN20260105009'
where not exists (select 1 from erp_inventory_balance where item_code = 'P1005' and warehouse_code = 'WH-SOUTH-FG' and location_code = 'E-04-06' and lot_no = 'LOT20260105');

insert into erp_inventory_balance (item_code, item_name, spec, category, warehouse_code, warehouse_name, location_code, lot_no, inventory_status, on_hand_qty, available_qty, reserved_qty, frozen_qty, shelf_life_days, stock_age_days, last_transaction_at, unit_cost, source_document)
select 'P1006', '锂电池模组', '12V / 10Ah', '成品', 'WH-EAST-FG', '华东成品仓', 'F-01-02', 'LOT20260412', 'frozen', 48, 0, 0, 48, 16, 19, '2026-04-28 17:40:00', 132.00, 'FRZ20260428001'
where not exists (select 1 from erp_inventory_balance where item_code = 'P1006' and warehouse_code = 'WH-EAST-FG' and location_code = 'F-01-02' and lot_no = 'LOT20260412');

insert into erp_inventory_anomaly (anomaly_no, anomaly_type, title, severity, item_code, item_name, warehouse_name, location_code, impact, explanation, suggested_action, status, source_json)
select 'WA20260501001', 'shortage', '包装彩盒低于安全库存', 'danger', 'P1003', '包装彩盒', '华东原料仓', 'C-02-08', '影响 3 张生产单，预计缺口 760 PCS', '可用量 140，低于安全库存 800；当前 720 PCS 已被生产单占用。', '生成补货任务，并催办采购单 PO20260430018。', 'open', json_array(json_object('type','inventory_balance','title','包装彩盒','refNo','P1003','detail','C-02-08 可用 140'), json_object('type','production_order','title','生产单占用','refNo','MO20260501003','detail','占用 720'))
where not exists (select 1 from erp_inventory_anomaly where anomaly_no = 'WA20260501001');

insert into erp_inventory_anomaly (anomaly_no, anomaly_type, title, severity, item_code, item_name, warehouse_name, location_code, impact, explanation, suggested_action, status, source_json)
select 'WA20260501002', 'expiring', '锂电池模组临期且冻结', 'danger', 'P1006', '锂电池模组', '华东成品仓', 'F-01-02', '影响 48 PCS 成品发货', '批次 LOT20260412 剩余效期 16 天，同时处于冻结状态。', '先发起质量复核；若解冻，建议优先分配给最近订单。', 'open', json_array(json_object('type','lot_inventory','title','锂电池模组','refNo','LOT20260412','detail','剩余效期 16 天'), json_object('type','freeze_order','title','冻结单','refNo','FRZ20260428001','detail','待质检复核'))
where not exists (select 1 from erp_inventory_anomaly where anomaly_no = 'WA20260501002');

insert into erp_inventory_anomaly (anomaly_no, anomaly_type, title, severity, item_code, item_name, warehouse_name, location_code, impact, explanation, suggested_action, status, source_json)
select 'WA20260501003', 'slow_moving', '客户定制铭牌库龄过长', 'warning', 'P1005', '客户定制铭牌', '华南成品仓', 'E-04-06', '库存金额 864 元，116 天未动', '该定制件最近 90 天无出库记录，存在呆滞风险。', '联系销售确认客户需求，必要时转呆滞处理。', 'assigned', json_array(json_object('type','inventory_balance','title','客户定制铭牌','refNo','P1005','detail','库龄 116 天'))
where not exists (select 1 from erp_inventory_anomaly where anomaly_no = 'WA20260501003');

insert into erp_inventory_anomaly (anomaly_no, anomaly_type, title, severity, item_code, item_name, warehouse_name, location_code, impact, explanation, suggested_action, status, source_json)
select 'WA20260501004', 'frozen', 'PBT 阻燃原料质检冻结', 'warning', 'P1004', 'PBT 阻燃原料', '华东原料仓', 'D-01-01', '影响本周 2 张生产单齐套', '库存 600 KG 仍在质检中，不可用于领料。', '催办质检单 QC20260425003，或评估替代料。', 'processing', json_array(json_object('type','inspection_order','title','质检单','refNo','QC20260425003','detail','待检验结论'))
where not exists (select 1 from erp_inventory_anomaly where anomaly_no = 'WA20260501004');

insert into erp_replenishment_suggestion (suggestion_no, item_code, item_name, warehouse_name, available_qty, safety_stock, suggested_qty, reason, priority, action)
select 'RS20260501001', 'P1003', '包装彩盒', '华东原料仓', 140, 800, 1200, '安全库存不足且 3 张生产单已占用 720 PCS。', 'high', '创建采购补货任务'
where not exists (select 1 from erp_replenishment_suggestion where suggestion_no = 'RS20260501001');

insert into erp_replenishment_suggestion (suggestion_no, item_code, item_name, warehouse_name, available_qty, safety_stock, suggested_qty, reason, priority, action)
select 'RS20260501002', 'P1004', 'PBT 阻燃原料', '华东原料仓', 0, 500, 800, '库存处于质检冻结，若 24 小时内未放行会影响生产齐套。', 'high', '催办质检或采购替代料'
where not exists (select 1 from erp_replenishment_suggestion where suggestion_no = 'RS20260501002');

insert into erp_replenishment_suggestion (suggestion_no, item_code, item_name, warehouse_name, available_qty, safety_stock, suggested_qty, reason, priority, action)
select 'RS20260501003', 'P1002', '注塑外壳 A 款', '华东成品仓', 24, 120, 300, '可用量低，销售订单 SO20260501005 计划本周发货。', 'medium', '生成生产补货建议'
where not exists (select 1 from erp_replenishment_suggestion where suggestion_no = 'RS20260501003');

insert into erp_warehouse_task_draft (draft_no, task_type, title, priority, status, target, suggestion, payload_json, created_at)
select 'WT20260501991', 'replenishment', '包装彩盒补货任务草稿', 'high', 'draft', '华东原料仓', '建议补货 1200 PCS，并关联生产单占用。', json_object('itemCode','P1003'), '2026-05-01 09:30:00'
where not exists (select 1 from erp_warehouse_task_draft where draft_no = 'WT20260501991');

insert into erp_warehouse_task_draft (draft_no, task_type, title, priority, status, target, suggestion, payload_json, created_at)
select 'WT20260501992', 'cycle_count', '客户定制铭牌盘点任务草稿', 'medium', 'draft', '华南成品仓 E-04-06', '库龄超过 90 天，建议盘点确认账实。', json_object('itemCode','P1005'), '2026-05-01 09:42:00'
where not exists (select 1 from erp_warehouse_task_draft where draft_no = 'WT20260501992');

create table if not exists erp_warehouse_area (
    id bigint primary key auto_increment,
    area_code varchar(80) not null,
    area_name varchar(160) not null,
    warehouse_code varchar(80) not null,
    warehouse_name varchar(160) not null,
    area_type varchar(40) not null default 'storage',
    status varchar(32) not null default 'active',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_area_code (area_code),
    index idx_erp_warehouse_area_warehouse (warehouse_code, status)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse area';

create table if not exists erp_warehouse_location (
    id bigint primary key auto_increment,
    location_code varchar(80) not null,
    location_name varchar(160) not null,
    warehouse_code varchar(80) not null,
    warehouse_name varchar(160) not null,
    area_code varchar(80) not null,
    location_type varchar(40) not null default 'normal',
    capacity_qty decimal(18,4) not null default 0,
    used_qty decimal(18,4) not null default 0,
    status varchar(32) not null default 'active',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_location_code (location_code),
    index idx_erp_warehouse_location_area (warehouse_code, area_code, status)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse location';

create table if not exists erp_inventory_transaction (
    id bigint primary key auto_increment,
    transaction_no varchar(80) not null,
    transaction_type varchar(40) not null,
    item_code varchar(80) not null,
    item_name varchar(200) not null,
    warehouse_code varchar(80) not null,
    warehouse_name varchar(160) not null,
    location_code varchar(80) not null,
    lot_no varchar(120) null,
    change_qty decimal(18,4) not null default 0,
    before_qty decimal(18,4) not null default 0,
    after_qty decimal(18,4) not null default 0,
    source_biz_type varchar(40) null,
    source_biz_no varchar(80) null,
    remark varchar(1000) null,
    transaction_at datetime not null default current_timestamp,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inventory_transaction_no (transaction_no),
    index idx_erp_inventory_transaction_item (item_code, lot_no),
    index idx_erp_inventory_transaction_location (warehouse_code, location_code),
    index idx_erp_inventory_transaction_source (source_biz_type, source_biz_no)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP inventory transaction';

create table if not exists erp_inventory_reservation (
    id bigint primary key auto_increment,
    reservation_no varchar(80) not null,
    item_code varchar(80) not null,
    item_name varchar(200) not null,
    warehouse_code varchar(80) not null,
    location_code varchar(80) null,
    lot_no varchar(120) null,
    reserved_qty decimal(18,4) not null default 0,
    source_biz_type varchar(40) not null,
    source_biz_no varchar(80) not null,
    status varchar(32) not null default 'active',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inventory_reservation_no (reservation_no),
    index idx_erp_inventory_reservation_item (item_code, status),
    index idx_erp_inventory_reservation_source (source_biz_type, source_biz_no)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP inventory reservation';

create table if not exists erp_inventory_freeze (
    id bigint primary key auto_increment,
    freeze_no varchar(80) not null,
    item_code varchar(80) not null,
    item_name varchar(200) not null,
    warehouse_code varchar(80) not null,
    location_code varchar(80) null,
    lot_no varchar(120) null,
    frozen_qty decimal(18,4) not null default 0,
    reason varchar(1000) null,
    status varchar(32) not null default 'active',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inventory_freeze_no (freeze_no),
    index idx_erp_inventory_freeze_item (item_code, status)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP inventory freeze';

create table if not exists erp_inventory_adjustment (
    id bigint primary key auto_increment,
    adjustment_no varchar(80) not null,
    adjustment_type varchar(40) not null,
    item_code varchar(80) not null,
    item_name varchar(200) not null,
    warehouse_code varchar(80) not null,
    location_code varchar(80) null,
    lot_no varchar(120) null,
    before_qty decimal(18,4) not null default 0,
    after_qty decimal(18,4) not null default 0,
    reason varchar(1000) null,
    status varchar(32) not null default 'draft',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inventory_adjustment_no (adjustment_no),
    index idx_erp_inventory_adjustment_item (item_code, status)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP inventory adjustment';

create table if not exists erp_warehouse_task (
    id bigint primary key auto_increment,
    task_no varchar(80) not null,
    source_draft_no varchar(80) null,
    task_type varchar(40) not null,
    title varchar(200) not null,
    priority varchar(32) not null default 'medium',
    status varchar(32) not null default 'confirmed',
    target varchar(300) null,
    suggestion varchar(1000) null,
    assignee_name varchar(80) null,
    confirmed_by varchar(80) null,
    confirmed_at datetime null,
    started_at datetime null,
    completed_at datetime null,
    cancelled_reason varchar(500) null,
    payload_json json null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_task_no (task_no),
    index idx_erp_warehouse_task_draft (source_draft_no),
    index idx_erp_warehouse_task_status (task_type, status, priority)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse task';

create table if not exists erp_warehouse_task_line (
    id bigint primary key auto_increment,
    task_no varchar(80) not null,
    line_no varchar(80) not null,
    item_code varchar(80) null,
    item_name varchar(200) null,
    warehouse_code varchar(80) null,
    warehouse_name varchar(160) null,
    location_code varchar(80) null,
    lot_no varchar(120) null,
    plan_qty decimal(18,4) not null default 0,
    actual_qty decimal(18,4) not null default 0,
    line_status varchar(32) not null default 'pending',
    remark varchar(1000) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_task_line_no (task_no, line_no),
    index idx_erp_warehouse_task_line_item (item_code, lot_no)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse task line';

create table if not exists erp_warehouse_ai_action_log (
    id bigint primary key auto_increment,
    action_no varchar(80) not null,
    action_type varchar(60) not null,
    request_text varchar(1000) null,
    request_json json null,
    response_summary varchar(1000) null,
    response_json json null,
    risk_level varchar(32) not null default 'low',
    source_refs_json json null,
    operator_id varchar(80) null,
    operator_name varchar(80) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_ai_action_no (action_no),
    index idx_erp_warehouse_ai_action_type (action_type, risk_level, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse AI action log';

create table if not exists erp_warehouse_audit_log (
    id bigint primary key auto_increment,
    audit_no varchar(80) not null,
    biz_type varchar(60) not null,
    biz_no varchar(80) not null,
    action varchar(60) not null,
    before_status varchar(32) null,
    after_status varchar(32) null,
    operator_id varchar(80) null,
    operator_name varchar(80) null,
    remark varchar(1000) null,
    payload_json json null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_audit_no (audit_no),
    index idx_erp_warehouse_audit_biz (biz_type, biz_no, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse audit log';

insert into erp_warehouse_area (area_code, area_name, warehouse_code, warehouse_name, area_type)
select 'AREA-EAST-FG-A', 'East finished goods A area', 'WH-EAST-FG', 'East finished goods warehouse', 'picking'
where not exists (select 1 from erp_warehouse_area where area_code = 'AREA-EAST-FG-A');

insert into erp_warehouse_location (location_code, location_name, warehouse_code, warehouse_name, area_code, location_type, capacity_qty, used_qty)
select 'A-01-03', 'A-01-03', 'WH-EAST-FG', 'East finished goods warehouse', 'AREA-EAST-FG-A', 'pick', 1000, 420
where not exists (select 1 from erp_warehouse_location where location_code = 'A-01-03');

insert into erp_inventory_transaction (transaction_no, transaction_type, item_code, item_name, warehouse_code, warehouse_name, location_code, lot_no, change_qty, before_qty, after_qty, source_biz_type, source_biz_no, remark, transaction_at)
select 'TX20260501001', 'inbound', 'P1001', 'M8 stainless screw', 'WH-EAST-FG', 'East finished goods warehouse', 'A-01-03', 'LOT20260401', 420, 0, 420, 'inbound_order', 'IN20260401008', 'Initial inbound transaction for phase 2 demo', '2026-05-01 09:12:00'
where not exists (select 1 from erp_inventory_transaction where transaction_no = 'TX20260501001');

create table if not exists erp_inbound_order (
    id bigint primary key auto_increment,
    inbound_no varchar(80) not null,
    source_order_no varchar(80) null,
    supplier_name varchar(160) null,
    warehouse_code varchar(80) not null,
    warehouse_name varchar(160) not null,
    status varchar(40) not null default 'created',
    quality_required tinyint(1) not null default 0,
    total_qty decimal(18,4) not null default 0,
    received_qty decimal(18,4) not null default 0,
    accepted_qty decimal(18,4) not null default 0,
    rejected_qty decimal(18,4) not null default 0,
    created_by varchar(80) null,
    remark varchar(1000) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inbound_order_no (inbound_no),
    index idx_erp_inbound_order_status (warehouse_code, status, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP inbound order';

create table if not exists erp_inbound_order_line (
    id bigint primary key auto_increment,
    inbound_no varchar(80) not null,
    line_no varchar(80) not null,
    item_code varchar(80) not null,
    item_name varchar(200) not null,
    spec varchar(300) null,
    category varchar(80) null,
    lot_no varchar(120) null,
    plan_qty decimal(18,4) not null default 0,
    received_qty decimal(18,4) not null default 0,
    accepted_qty decimal(18,4) not null default 0,
    rejected_qty decimal(18,4) not null default 0,
    target_location_code varchar(80) null,
    line_status varchar(40) not null default 'created',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inbound_order_line_no (inbound_no, line_no),
    index idx_erp_inbound_line_item (item_code, lot_no)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP inbound order line';

create table if not exists erp_inbound_receipt (
    id bigint primary key auto_increment,
    receipt_no varchar(80) not null,
    inbound_no varchar(80) not null,
    item_code varchar(80) not null,
    item_name varchar(200) not null,
    lot_no varchar(120) null,
    received_qty decimal(18,4) not null default 0,
    operator_name varchar(80) null,
    receipt_at datetime not null default current_timestamp,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inbound_receipt_no (receipt_no),
    index idx_erp_inbound_receipt_order (inbound_no, item_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP inbound receipt';

create table if not exists erp_inbound_quality_check (
    id bigint primary key auto_increment,
    qc_no varchar(80) not null,
    inbound_no varchar(80) not null,
    item_code varchar(80) not null,
    item_name varchar(200) not null,
    lot_no varchar(120) null,
    checked_qty decimal(18,4) not null default 0,
    accepted_qty decimal(18,4) not null default 0,
    rejected_qty decimal(18,4) not null default 0,
    result varchar(40) not null default 'passed',
    reason varchar(1000) null,
    operator_name varchar(80) null,
    checked_at datetime not null default current_timestamp,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inbound_qc_no (qc_no),
    index idx_erp_inbound_qc_order (inbound_no, item_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP inbound quality check';

create table if not exists erp_outbound_order (
    id bigint primary key auto_increment,
    outbound_no varchar(80) not null,
    source_order_no varchar(80) null,
    customer_name varchar(160) null,
    warehouse_code varchar(80) not null,
    warehouse_name varchar(160) not null,
    status varchar(40) not null default 'created',
    total_qty decimal(18,4) not null default 0,
    allocated_qty decimal(18,4) not null default 0,
    shipped_qty decimal(18,4) not null default 0,
    created_by varchar(80) null,
    remark varchar(1000) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_outbound_order_no (outbound_no),
    index idx_erp_outbound_order_status (warehouse_code, status, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP outbound order';

create table if not exists erp_outbound_order_line (
    id bigint primary key auto_increment,
    outbound_no varchar(80) not null,
    line_no varchar(80) not null,
    item_code varchar(80) not null,
    item_name varchar(200) not null,
    spec varchar(300) null,
    category varchar(80) null,
    lot_no varchar(120) null,
    demand_qty decimal(18,4) not null default 0,
    allocated_qty decimal(18,4) not null default 0,
    shipped_qty decimal(18,4) not null default 0,
    line_status varchar(40) not null default 'created',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_outbound_order_line_no (outbound_no, line_no),
    index idx_erp_outbound_line_item (item_code, lot_no)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP outbound order line';

create table if not exists erp_outbound_allocation (
    id bigint primary key auto_increment,
    allocation_no varchar(80) not null,
    outbound_no varchar(80) not null,
    line_no varchar(80) not null,
    inventory_balance_id bigint not null,
    item_code varchar(80) not null,
    item_name varchar(200) not null,
    warehouse_code varchar(80) not null,
    warehouse_name varchar(160) not null,
    location_code varchar(80) not null,
    lot_no varchar(120) null,
    allocated_qty decimal(18,4) not null default 0,
    shipped_qty decimal(18,4) not null default 0,
    status varchar(40) not null default 'active',
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_outbound_allocation_no (allocation_no),
    index idx_erp_outbound_allocation_order (outbound_no, line_no, status),
    index idx_erp_outbound_allocation_balance (inventory_balance_id, status)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP outbound allocation';

create table if not exists erp_outbound_shipment (
    id bigint primary key auto_increment,
    shipment_no varchar(80) not null,
    outbound_no varchar(80) not null,
    item_code varchar(80) not null,
    item_name varchar(200) not null,
    lot_no varchar(120) null,
    shipped_qty decimal(18,4) not null default 0,
    operator_name varchar(80) null,
    shipped_at datetime not null default current_timestamp,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_outbound_shipment_no (shipment_no),
    index idx_erp_outbound_shipment_order (outbound_no, item_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP outbound shipment';

create table if not exists erp_warehouse_approval (
    id bigint primary key auto_increment,
    approval_no varchar(80) not null,
    biz_type varchar(60) not null,
    biz_no varchar(80) not null,
    title varchar(200) not null,
    risk_level varchar(32) not null default 'medium',
    status varchar(40) not null default 'pending',
    applicant_name varchar(80) null,
    approver_name varchar(80) null,
    approved_at datetime null,
    decision varchar(40) null,
    comment varchar(1000) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_approval_no (approval_no),
    index idx_erp_warehouse_approval_biz (biz_type, biz_no, status)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse approval';

create table if not exists erp_warehouse_approval_line (
    id bigint primary key auto_increment,
    approval_no varchar(80) not null,
    line_no varchar(80) not null,
    item_code varchar(80) null,
    item_name varchar(200) null,
    before_qty decimal(18,4) not null default 0,
    after_qty decimal(18,4) not null default 0,
    reason varchar(1000) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_approval_line (approval_no, line_no)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse approval line';

create table if not exists erp_warehouse_anomaly_rule (
    id bigint primary key auto_increment,
    rule_code varchar(80) not null,
    rule_name varchar(160) not null,
    anomaly_type varchar(40) not null,
    threshold_value decimal(18,4) not null default 0,
    severity varchar(32) not null default 'warning',
    enabled tinyint(1) not null default 1,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_anomaly_rule (rule_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse anomaly scan rule';

create table if not exists erp_warehouse_anomaly_scan_run (
    id bigint primary key auto_increment,
    run_no varchar(80) not null,
    trigger_type varchar(40) not null default 'manual',
    status varchar(40) not null default 'running',
    scanned_count int not null default 0,
    generated_count int not null default 0,
    updated_count int not null default 0,
    failed_reason varchar(1000) null,
    started_at datetime not null default current_timestamp,
    finished_at datetime null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_anomaly_scan_run (run_no),
    index idx_erp_warehouse_anomaly_scan_status (status, started_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse anomaly scan run';

create table if not exists erp_warehouse_user_permission (
    id bigint primary key auto_increment,
    user_id varchar(80) not null,
    user_name varchar(80) not null,
    warehouse_code varchar(80) not null,
    permission_scope varchar(80) not null default 'read',
    enabled tinyint(1) not null default 1,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_user_permission (user_id, warehouse_code, permission_scope),
    index idx_erp_warehouse_user_permission_enabled (user_id, enabled)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse user permission';

create table if not exists erp_warehouse_role_permission (
    id bigint primary key auto_increment,
    role_code varchar(80) not null,
    task_type varchar(80) not null,
    action_code varchar(80) not null,
    enabled tinyint(1) not null default 1,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_role_permission (role_code, task_type, action_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse role permission';

create table if not exists erp_warehouse_sensitive_field_permission (
    id bigint primary key auto_increment,
    user_id varchar(80) not null,
    field_code varchar(80) not null,
    enabled tinyint(1) not null default 1,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_sensitive_field_permission (user_id, field_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse sensitive field permission';

create table if not exists erp_warehouse_ai_source_ref (
    id bigint primary key auto_increment,
    action_no varchar(80) not null,
    source_type varchar(80) not null,
    source_title varchar(200) null,
    source_ref_no varchar(120) null,
    source_detail varchar(1000) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    index idx_erp_warehouse_ai_source_action (action_no, source_type)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse AI source reference';

create table if not exists erp_warehouse_ai_feedback (
    id bigint primary key auto_increment,
    feedback_no varchar(80) not null,
    action_no varchar(80) not null,
    feedback_type varchar(40) not null,
    execution_status varchar(40) not null default 'pending',
    operator_name varchar(80) null,
    comment varchar(1000) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_ai_feedback_no (feedback_no),
    index idx_erp_warehouse_ai_feedback_action (action_no, feedback_type)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse AI feedback';

insert into erp_warehouse_anomaly_rule (rule_code, rule_name, anomaly_type, threshold_value, severity)
select 'LOW_STOCK_DEFAULT', 'Low stock when available quantity is below 100', 'low_stock', 100, 'warning'
where not exists (select 1 from erp_warehouse_anomaly_rule where rule_code = 'LOW_STOCK_DEFAULT');

insert into erp_warehouse_anomaly_rule (rule_code, rule_name, anomaly_type, threshold_value, severity)
select 'SLOW_MOVING_90', 'Slow moving inventory over 90 days', 'slow_moving', 90, 'warning'
where not exists (select 1 from erp_warehouse_anomaly_rule where rule_code = 'SLOW_MOVING_90');

insert into erp_warehouse_anomaly_rule (rule_code, rule_name, anomaly_type, threshold_value, severity)
select 'EXPIRING_30', 'Expiring lot within 30 days', 'expiring', 30, 'danger'
where not exists (select 1 from erp_warehouse_anomaly_rule where rule_code = 'EXPIRING_30');

insert into erp_warehouse_user_permission (user_id, user_name, warehouse_code, permission_scope)
select 'warehouse-supervisor', 'warehouse supervisor', '*', 'all'
where not exists (select 1 from erp_warehouse_user_permission where user_id = 'warehouse-supervisor' and warehouse_code = '*' and permission_scope = 'all');

insert into erp_inbound_order (inbound_no, source_order_no, supplier_name, warehouse_code, warehouse_name, status, quality_required, total_qty, created_by, remark)
select 'IN20260503001', 'PO20260503001', '华东标准件供应商', 'WH-EAST-RM', '华东原料仓', 'created', 1, 100, 'warehouse supervisor', 'Phase 3 production acceptance inbound sample'
where not exists (select 1 from erp_inbound_order where inbound_no = 'IN20260503001');

insert into erp_inbound_order_line (inbound_no, line_no, item_code, item_name, spec, category, lot_no, plan_qty, line_status)
select 'IN20260503001', 'IN20260503001-L1', 'MAT-001', '生产用紧固件套包', 'M8 / 304 / 套包', '原材料', 'LOT20260503001', 100, 'created'
where not exists (select 1 from erp_inbound_order_line where inbound_no = 'IN20260503001' and line_no = 'IN20260503001-L1');

insert into erp_outbound_order (outbound_no, source_order_no, customer_name, warehouse_code, warehouse_name, status, total_qty, created_by, remark)
select 'OUT20260503001', 'SO20260503001', '上海示例客户', 'WH-EAST-FG', '华东成品仓', 'created', 60, 'warehouse supervisor', 'Phase 3 production acceptance outbound sample'
where not exists (select 1 from erp_outbound_order where outbound_no = 'OUT20260503001');

insert into erp_outbound_order_line (outbound_no, line_no, item_code, item_name, spec, category, demand_qty, line_status)
select 'OUT20260503001', 'OUT20260503001-L1', 'P1001', 'M8 不锈钢螺丝', 'M8*30 / 304', '标准件', 60, 'created'
where not exists (select 1 from erp_outbound_order_line where outbound_no = 'OUT20260503001' and line_no = 'OUT20260503001-L1');

create table if not exists erp_inventory_count_plan (
    id bigint primary key auto_increment,
    plan_no varchar(80) not null,
    plan_name varchar(200) not null,
    count_type varchar(40) not null default 'cycle_count',
    warehouse_code varchar(80) not null,
    warehouse_name varchar(160) not null,
    scope_type varchar(40) not null default 'warehouse',
    scope_value varchar(200) null,
    blind_count tinyint(1) not null default 1,
    recount_threshold_qty decimal(18,4) not null default 5,
    recount_threshold_rate decimal(10,4) not null default 5,
    status varchar(40) not null default 'draft',
    owner_name varchar(80) null,
    created_by varchar(80) null,
    released_at datetime null,
    completed_at datetime null,
    remark varchar(1000) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inventory_count_plan_no (plan_no),
    index idx_erp_inventory_count_plan_status (warehouse_code, status, created_at)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP inventory count plan';

create table if not exists erp_inventory_count_task (
    id bigint primary key auto_increment,
    task_no varchar(80) not null,
    plan_no varchar(80) not null,
    warehouse_code varchar(80) not null,
    warehouse_name varchar(160) not null,
    location_code varchar(80) null,
    item_code varchar(80) null,
    status varchar(40) not null default 'released',
    assignee_name varchar(80) null,
    started_at datetime null,
    submitted_at datetime null,
    completed_at datetime null,
    line_count int not null default 0,
    variance_count int not null default 0,
    remark varchar(1000) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inventory_count_task_no (task_no),
    index idx_erp_inventory_count_task_plan (plan_no, status),
    index idx_erp_inventory_count_task_location (warehouse_code, location_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP inventory count task';

create table if not exists erp_inventory_count_line (
    id bigint primary key auto_increment,
    line_no varchar(80) not null,
    task_no varchar(80) not null,
    plan_no varchar(80) not null,
    inventory_balance_id bigint not null,
    item_code varchar(80) not null,
    item_name varchar(200) not null,
    warehouse_code varchar(80) not null,
    warehouse_name varchar(160) not null,
    location_code varchar(80) not null,
    lot_no varchar(120) null,
    book_qty decimal(18,4) not null default 0,
    counted_qty decimal(18,4) null,
    recount_qty decimal(18,4) null,
    variance_qty decimal(18,4) not null default 0,
    variance_rate decimal(10,4) not null default 0,
    variance_amount decimal(18,4) not null default 0,
    unit_cost decimal(18,4) not null default 0,
    line_status varchar(40) not null default 'pending',
    risk_level varchar(32) not null default 'low',
    reason_code varchar(80) null,
    ai_reason varchar(1000) null,
    source_refs_json json null,
    need_recount tinyint(1) not null default 0,
    need_approval tinyint(1) not null default 0,
    source_adjustment_no varchar(80) null,
    source_approval_no varchar(80) null,
    submitted_by varchar(80) null,
    submitted_at datetime null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inventory_count_line_no (line_no),
    unique key uk_erp_inventory_count_line_balance (plan_no, inventory_balance_id),
    index idx_erp_inventory_count_line_task (task_no, line_status),
    index idx_erp_inventory_count_line_variance (plan_no, variance_qty, risk_level)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP inventory count line';

create table if not exists erp_inventory_count_result (
    id bigint primary key auto_increment,
    result_no varchar(80) not null,
    task_no varchar(80) not null,
    line_no varchar(80) not null,
    count_round int not null default 1,
    counted_qty decimal(18,4) not null default 0,
    variance_qty decimal(18,4) not null default 0,
    operator_name varchar(80) null,
    remark varchar(1000) null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inventory_count_result_no (result_no),
    index idx_erp_inventory_count_result_line (line_no, count_round)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP inventory count result';

create table if not exists erp_inventory_count_variance_reason (
    id bigint primary key auto_increment,
    reason_code varchar(80) not null,
    reason_name varchar(160) not null,
    risk_level varchar(32) not null default 'medium',
    description varchar(1000) null,
    enabled tinyint(1) not null default 1,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_inventory_count_reason_code (reason_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP inventory count variance reason';

create table if not exists erp_warehouse_operation_idempotency (
    id bigint primary key auto_increment,
    idempotency_key varchar(160) not null,
    biz_type varchar(80) not null,
    biz_no varchar(80) not null,
    action_code varchar(80) not null,
    status varchar(40) not null default 'success',
    result_json json null,
    created_at datetime not null default current_timestamp,
    updated_at datetime not null default current_timestamp on update current_timestamp,
    deleted tinyint(1) not null default 0,
    unique key uk_erp_warehouse_operation_idempotency (idempotency_key),
    index idx_erp_warehouse_operation_biz (biz_type, biz_no, action_code)
) engine = InnoDB default charset = utf8mb4 collate = utf8mb4_unicode_ci comment = 'ERP warehouse operation idempotency';

insert into erp_inventory_count_variance_reason (reason_code, reason_name, risk_level, description)
select 'MISS_SCAN', '漏扫或少扫', 'medium', '盘点数量小于账面，常见于漏扫、错库位、未完成出库确认。'
where not exists (select 1 from erp_inventory_count_variance_reason where reason_code = 'MISS_SCAN');

insert into erp_inventory_count_variance_reason (reason_code, reason_name, risk_level, description)
select 'WRONG_LOCATION', '错库位', 'medium', '实物在相邻库位或暂存区，需复盘库位和最近移库记录。'
where not exists (select 1 from erp_inventory_count_variance_reason where reason_code = 'WRONG_LOCATION');

insert into erp_inventory_count_variance_reason (reason_code, reason_name, risk_level, description)
select 'UNPOSTED_DOCUMENT', '单据未过账', 'high', '入库、出库、冻结或调整单据未及时确认，可能导致账实差异。'
where not exists (select 1 from erp_inventory_count_variance_reason where reason_code = 'UNPOSTED_DOCUMENT');

insert into erp_inventory_count_variance_reason (reason_code, reason_name, risk_level, description)
select 'QUALITY_HOLD', '质检或冻结未处理', 'high', '库存处于质检、冻结或待处理状态，需先确认冻结来源。'
where not exists (select 1 from erp_inventory_count_variance_reason where reason_code = 'QUALITY_HOLD');

insert into erp_inventory_count_plan
(plan_no, plan_name, count_type, warehouse_code, warehouse_name, scope_type, scope_value, blind_count,
 recount_threshold_qty, recount_threshold_rate, status, owner_name, created_by, remark)
select 'CNT20260503001', '华东成品仓循环盘点验收计划', 'cycle_count', 'WH-EAST-FG', '华东成品仓', 'warehouse', 'WH-EAST-FG', 1,
       5, 5, 'draft', 'warehouse supervisor', 'warehouse supervisor', 'Phase 4 inventory count acceptance sample'
where not exists (select 1 from erp_inventory_count_plan where plan_no = 'CNT20260503001');
