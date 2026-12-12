package com.yupi.yuaiagent.knowflow.erp.masterdata.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MasterDataService {

    private final JdbcTemplate jdbcTemplate;
    private final Map<String, ResourceDef> resources;

    public MasterDataService(@Qualifier("erpDataSource") DataSource erpDataSource) {
        this.jdbcTemplate = new JdbcTemplate(erpDataSource);
        this.resources = buildResources();
    }

    public List<Map<String, Object>> list(String domain, String resource, String keyword) {
        ResourceDef def = def(domain, resource);
        StringBuilder sql = new StringBuilder("select * from ").append(def.table()).append(" where 1=1");
        List<Object> args = new ArrayList<>();
        if (StringUtils.hasText(keyword) && !def.searchFields().isEmpty()) {
            sql.append(" and (");
            for (int i = 0; i < def.searchFields().size(); i++) {
                if (i > 0) {
                    sql.append(" or ");
                }
                sql.append(def.searchFields().get(i)).append(" like ?");
                args.add("%" + keyword.trim() + "%");
            }
            sql.append(")");
        }
        sql.append(" order by id desc limit 200");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray()).stream()
                .map(this::camelize)
                .toList();
    }

    public Map<String, Object> create(String domain, String resource, Map<String, Object> body) {
        ResourceDef def = def(domain, resource);
        Map<String, Object> normalized = normalize(def, body);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("没有可保存的字段");
        }
        String columns = String.join(", ", normalized.keySet());
        String placeholders = normalized.keySet().stream().map(item -> "?").collect(Collectors.joining(", "));
        jdbcTemplate.update("insert into " + def.table() + " (" + columns + ") values (" + placeholders + ")",
                normalized.values().toArray());
        return latest(def);
    }

    public Map<String, Object> update(String domain, String resource, Long id, Map<String, Object> body) {
        ResourceDef def = def(domain, resource);
        Map<String, Object> normalized = normalize(def, body);
        if (normalized.isEmpty()) {
            return get(def, id);
        }
        String setClause = normalized.keySet().stream().map(field -> field + " = ?").collect(Collectors.joining(", "));
        List<Object> args = new ArrayList<>(normalized.values());
        args.add(id);
        jdbcTemplate.update("update " + def.table() + " set " + setClause + " where id = ?", args.toArray());
        return get(def, id);
    }

    public void delete(String domain, String resource, Long id) {
        ResourceDef def = def(domain, resource);
        jdbcTemplate.update("delete from " + def.table() + " where id = ?", id);
    }

    public Map<String, List<Map<String, Object>>> overview() {
        Map<String, List<Map<String, Object>>> result = new LinkedHashMap<>();
        result.put("production", list("production", "resources", null));
        result.put("purchase", list("purchase", "materials", null));
        result.put("warehouse", list("warehouse", "inventory", null));
        result.put("sales", list("sales", "orders", null));
        return result;
    }

    private Map<String, Object> latest(ResourceDef def) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select * from " + def.table() + " order by id desc limit 1");
        return rows.isEmpty() ? Map.of() : camelize(rows.get(0));
    }

    private Map<String, Object> get(ResourceDef def, Long id) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select * from " + def.table() + " where id = ?", id);
        return rows.isEmpty() ? Map.of() : camelize(rows.get(0));
    }

    private Map<String, Object> normalize(ResourceDef def, Map<String, Object> body) {
        Map<String, Object> normalized = new LinkedHashMap<>();
        if (body == null) {
            return normalized;
        }
        for (Map.Entry<String, Object> entry : body.entrySet()) {
            String field = toSnake(entry.getKey());
            if (def.writableFields().contains(field)) {
                normalized.put(field, entry.getValue());
            }
        }
        return normalized;
    }

    private ResourceDef def(String domain, String resource) {
        ResourceDef def = resources.get(key(domain, resource));
        if (def == null) {
            throw new IllegalArgumentException("不支持的基础资料：" + domain + "/" + resource);
        }
        return def;
    }

    private Map<String, ResourceDef> buildResources() {
        Map<String, ResourceDef> map = new LinkedHashMap<>();
        map.put(key("production", "resources"), new ResourceDef(
                "erp_planning_resource",
                Set.of("resource_code", "workshop", "resource_name", "status", "equipment_count", "load_text", "shift_text", "note"),
                List.of("resource_code", "workshop", "resource_name", "note")
        ));
        map.put(key("production", "boms"), new ResourceDef(
                "erp_planning_bom",
                Set.of("bom_code", "product_code", "product_name", "version", "material_count", "key_materials", "loss_rate", "status", "risk", "items_json"),
                List.of("bom_code", "product_code", "product_name", "key_materials")
        ));
        map.put(key("production", "routings"), new ResourceDef(
                "erp_planning_routing",
                Set.of("routing_code", "product_code", "product_name", "version", "status", "total_hours", "operations_json"),
                List.of("routing_code", "product_code", "product_name")
        ));
        map.put(key("production", "calendars"), new ResourceDef(
                "erp_planning_calendar",
                Set.of("line_code", "line_name", "status", "load_text", "impact", "slots_json"),
                List.of("line_code", "line_name", "impact")
        ));
        map.put(key("production", "resource-rules"), new ResourceDef(
                "erp_schedule_resource_rule",
                Set.of("operation_keyword", "work_center_keyword", "equipment_keyword", "resource_code", "priority", "status", "remark"),
                List.of("operation_keyword", "work_center_keyword", "equipment_keyword", "resource_code", "remark")
        ));
        map.put(key("purchase", "suppliers"), new ResourceDef(
                "erp_md_supplier",
                Set.of("supplier_code", "supplier_name", "category", "lead_time_days", "contact_name", "phone", "status", "remark"),
                List.of("supplier_code", "supplier_name", "category")
        ));
        map.put(key("purchase", "materials"), new ResourceDef(
                "erp_md_purchase_material",
                Set.of("material_code", "material_name", "unit", "supplier_code", "min_purchase_qty", "lead_time_days", "safety_stock", "status", "remark"),
                List.of("material_code", "material_name", "supplier_code")
        ));
        map.put(key("purchase", "inbounds"), new ResourceDef(
                "erp_purchase_order_inbound",
                Set.of("inbound_no", "material_code", "material_name", "inbound_qty", "expected_date", "supplier_code", "status", "remark"),
                List.of("inbound_no", "material_code", "material_name", "supplier_code")
        ));
        map.put(key("purchase", "substitutes"), new ResourceDef(
                "erp_material_substitute",
                Set.of("material_code", "material_name", "substitute_material_code", "substitute_material_name", "conversion_rate", "priority", "status", "remark"),
                List.of("material_code", "material_name", "substitute_material_code", "substitute_material_name")
        ));
        map.put(key("warehouse", "warehouses"), new ResourceDef(
                "erp_md_warehouse",
                Set.of("warehouse_code", "warehouse_name", "location", "manager", "status", "remark"),
                List.of("warehouse_code", "warehouse_name", "location")
        ));
        map.put(key("warehouse", "inventory"), new ResourceDef(
                "erp_md_inventory_balance",
                Set.of("material_code", "material_name", "warehouse_code", "available_qty", "locked_qty", "safety_stock", "status", "remark"),
                List.of("material_code", "material_name", "warehouse_code")
        ));
        map.put(key("sales", "customers"), new ResourceDef(
                "erp_md_customer",
                Set.of("customer_code", "customer_name", "customer_level", "region", "owner_name", "priority_weight", "status", "remark"),
                List.of("customer_code", "customer_name", "region", "owner_name")
        ));
        map.put(key("sales", "orders"), new ResourceDef(
                "erp_md_sales_order",
                Set.of("order_no", "customer_code", "customer_name", "product_code", "product_name", "qty", "promise_date", "priority", "status", "remark"),
                List.of("order_no", "customer_name", "product_code", "product_name")
        ));
        return map;
    }

    private String key(String domain, String resource) {
        return domain.toLowerCase(Locale.ROOT) + "/" + resource.toLowerCase(Locale.ROOT);
    }

    private String toSnake(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (char ch : value.toCharArray()) {
            if (Character.isUpperCase(ch)) {
                builder.append('_').append(Character.toLowerCase(ch));
            } else {
                builder.append(ch);
            }
        }
        return builder.toString();
    }

    private Map<String, Object> camelize(Map<String, Object> row) {
        Map<String, Object> result = new LinkedHashMap<>();
        row.forEach((key, value) -> result.put(toCamel(key), value));
        return result;
    }

    private String toCamel(String value) {
        StringBuilder builder = new StringBuilder();
        boolean upperNext = false;
        for (char ch : value.toCharArray()) {
            if (ch == '_') {
                upperNext = true;
            } else if (upperNext) {
                builder.append(Character.toUpperCase(ch));
                upperNext = false;
            } else {
                builder.append(Character.toLowerCase(ch));
            }
        }
        return builder.toString();
    }

    private record ResourceDef(String table, Set<String> writableFields, List<String> searchFields) {
    }
}
