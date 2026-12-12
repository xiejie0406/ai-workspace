package com.yupi.yuaiagent.knowflow.erp.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAiAction;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportError;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportMapping;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportRow;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductAiActionMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductImportErrorMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductImportMappingMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductImportRowMapper;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductImportOverview;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
public class ProductAiActionService {

    private final ProductAiActionMapper actionMapper;
    private final ProductImportMappingMapper mappingMapper;
    private final ProductImportRowMapper rowMapper;
    private final ProductImportErrorMapper errorMapper;
    private final ProductAssistantService productAssistantService;
    private final ObjectMapper objectMapper;

    public ProductAiActionService(
            ProductAiActionMapper actionMapper,
            ProductImportMappingMapper mappingMapper,
            ProductImportRowMapper rowMapper,
            ProductImportErrorMapper errorMapper,
            ProductAssistantService productAssistantService,
            ObjectMapper objectMapper) {
        this.actionMapper = actionMapper;
        this.mappingMapper = mappingMapper;
        this.rowMapper = rowMapper;
        this.errorMapper = errorMapper;
        this.productAssistantService = productAssistantService;
        this.objectMapper = objectMapper;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductAiAction createAction(Long taskId, String intent, Map<String, Object> payload,
                                        java.math.BigDecimal confidence, String aiReason) {
        ProductAiAction action = new ProductAiAction();
        action.setTaskId(taskId);
        action.setActionId(UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        action.setIntent(intent);
        try {
            action.setPayloadJson(objectMapper.writeValueAsString(payload));
        } catch (JsonProcessingException e) {
            action.setPayloadJson("{}");
        }
        action.setStatus("pending_confirm");
        action.setConfidence(confidence);
        action.setAiReason(aiReason);
        action.setCreatedAt(LocalDateTime.now());
        actionMapper.insert(action);
        return action;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview executeAction(String actionId, Long userId) {
        ProductAiAction action = requireAction(actionId);
        if (!"pending_confirm".equals(action.getStatus()) && !"executing".equals(action.getStatus())) {
            throw new IllegalStateException("Action 状态不可执行: " + action.getStatus());
        }
        action.setStatus("executing");
        action.setExecutedBy(userId == null ? 0L : userId);
        action.setExecutedAt(LocalDateTime.now());
        actionMapper.updateById(action);

        Map<String, Object> payload = parsePayload(action.getPayloadJson());
        ProductImportOverview overview;
        try {
            switch (action.getIntent()) {
                case "update_mapping" -> overview = doUpdateMapping(action, payload);
                case "batch_update_mapping" -> overview = doBatchUpdateMapping(action, payload);
                case "update_row" -> overview = doUpdateRow(action, payload);
                case "batch_update_row" -> overview = doBatchUpdateRow(action, payload);
                case "fix_error" -> overview = doFixError(action, payload);
                case "batch_fix_error" -> overview = doBatchFixError(action, payload);
                case "validate" -> overview = doValidate(action);
                case "dedup_check" -> overview = doDedupCheck(action);
                case "import" -> overview = doImport(action);
                default -> throw new UnsupportedOperationException("未支持的 Action 意图: " + action.getIntent());
            }
            action.setStatus("succeeded");
            action.setAfterJson(snapshotAfter(action));
            actionMapper.updateById(action);
            return overview;
        } catch (Exception e) {
            action.setStatus("failed");
            actionMapper.updateById(action);
            log.error("Action 执行失败, actionId={}, intent={}", actionId, action.getIntent(), e);
            throw new RuntimeException("Action 执行失败: " + e.getMessage(), e);
        }
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public void cancelAction(String actionId) {
        ProductAiAction action = requireAction(actionId);
        if (!"pending_confirm".equals(action.getStatus())) {
            throw new IllegalStateException("只能取消待确认状态的 Action");
        }
        action.setStatus("cancelled");
        action.setCancelledAt(LocalDateTime.now());
        actionMapper.updateById(action);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductImportOverview revertAction(String actionId, Long userId) {
        ProductAiAction action = requireAction(actionId);
        if (!"succeeded".equals(action.getStatus())) {
            throw new IllegalStateException("只能撤销已执行成功的 Action");
        }
        if ("validate".equals(action.getIntent()) || "import".equals(action.getIntent())) {
            throw new UnsupportedOperationException("校验和写入操作不支持撤销");
        }

        Map<String, Object> payload = parsePayload(action.getPayloadJson());
        ProductImportOverview overview;
        try {
            switch (action.getIntent()) {
                case "update_mapping" -> overview = revertUpdateMapping(action, payload);
                case "batch_update_mapping" -> overview = revertBatchUpdateMapping(action, payload);
                case "update_row" -> overview = revertUpdateRow(action, payload);
                case "batch_update_row" -> overview = revertBatchUpdateRow(action, payload);
                case "fix_error" -> overview = revertFixError(action, payload);
                case "batch_fix_error" -> overview = revertBatchFixError(action, payload);
                default -> throw new UnsupportedOperationException("未支持的撤销意图: " + action.getIntent());
            }
            action.setStatus("reverted");
            action.setRevertedBy(userId == null ? 0L : userId);
            action.setRevertedAt(LocalDateTime.now());
            actionMapper.updateById(action);
            return overview;
        } catch (Exception e) {
            log.error("Action 撤销失败, actionId={}", actionId, e);
            throw new RuntimeException("Action 撤销失败: " + e.getMessage(), e);
        }
    }

    public List<ProductAiAction> listActionsByTask(Long taskId, String status) {
        LambdaQueryWrapper<ProductAiAction> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductAiAction::getTaskId, taskId);
        if (StringUtils.hasText(status)) {
            wrapper.eq(ProductAiAction::getStatus, status);
        }
        wrapper.orderByDesc(ProductAiAction::getCreatedAt);
        return actionMapper.selectList(wrapper);
    }

    private ProductAiAction requireAction(String actionId) {
        ProductAiAction action = actionMapper.selectOne(
                new LambdaQueryWrapper<ProductAiAction>().eq(ProductAiAction::getActionId, actionId));
        if (action == null) {
            throw new IllegalArgumentException("Action 不存在: " + actionId);
        }
        return action;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parsePayload(String json) {
        if (!StringUtils.hasText(json)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (JsonProcessingException e) {
            return Map.of();
        }
    }

    // ---------- 执行逻辑 ----------

    private ProductImportOverview doUpdateMapping(ProductAiAction action, Map<String, Object> payload) {
        Long mappingId = toLong(payload.get("mappingId"));
        action.setBeforeJson(snapshotMapping(mappingId));
        productAssistantService.updateMapping(action.getTaskId(), mappingId, payload);
        return productAssistantService.getTaskOverview(action.getTaskId());
    }

    private ProductImportOverview doBatchUpdateMapping(ProductAiAction action, Map<String, Object> payload) {
        List<Map<String, Object>> mappings = (List<Map<String, Object>>) payload.get("mappings");
        if (mappings == null || mappings.isEmpty()) {
            return productAssistantService.getTaskOverview(action.getTaskId());
        }
        for (Map<String, Object> m : mappings) {
            Long mappingId = toLong(m.get("mappingId"));
            productAssistantService.updateMapping(action.getTaskId(), mappingId, m);
        }
        return productAssistantService.getTaskOverview(action.getTaskId());
    }

    private ProductImportOverview doUpdateRow(ProductAiAction action, Map<String, Object> payload) {
        Long rowId = toLong(payload.get("rowId"));
        action.setBeforeJson(snapshotRow(rowId));
        productAssistantService.updateRow(action.getTaskId(), rowId, payload);
        return productAssistantService.getTaskOverview(action.getTaskId());
    }

    private ProductImportOverview doBatchUpdateRow(ProductAiAction action, Map<String, Object> payload) {
        List<Map<String, Object>> rows = (List<Map<String, Object>>) payload.get("rows");
        if (rows == null || rows.isEmpty()) {
            return productAssistantService.getTaskOverview(action.getTaskId());
        }
        for (Map<String, Object> r : rows) {
            Long rowId = toLong(r.get("rowId"));
            productAssistantService.updateRow(action.getTaskId(), rowId, r);
        }
        return productAssistantService.getTaskOverview(action.getTaskId());
    }

    private ProductImportOverview doFixError(ProductAiAction action, Map<String, Object> payload) {
        Long rowId = toLong(payload.get("rowId"));
        Long errorId = toLong(payload.get("errorId"));
        action.setBeforeJson(snapshotRowAndError(rowId, errorId));
        applyFix(rowId, errorId, payload);
        return productAssistantService.getTaskOverview(action.getTaskId());
    }

    private ProductImportOverview doBatchFixError(ProductAiAction action, Map<String, Object> payload) {
        List<Map<String, Object>> fixes = (List<Map<String, Object>>) payload.get("fixes");
        if (fixes == null || fixes.isEmpty()) {
            return productAssistantService.getTaskOverview(action.getTaskId());
        }
        for (Map<String, Object> fix : fixes) {
            Long rowId = toLong(fix.get("rowId"));
            Long errorId = toLong(fix.get("errorId"));
            applyFix(rowId, errorId, fix);
        }
        return productAssistantService.getTaskOverview(action.getTaskId());
    }

    private ProductImportOverview doValidate(ProductAiAction action) {
        return productAssistantService.validateTask(action.getTaskId());
    }

    private ProductImportOverview doDedupCheck(ProductAiAction action) {
        return productAssistantService.dedupCheck(action.getTaskId());
    }

    private ProductImportOverview doImport(ProductAiAction action) {
        throw new UnsupportedOperationException("商品写入主表只能通过商品助手工作台的人工确认流程执行");
    }

    // ---------- 撤销逻辑 ----------

    private ProductImportOverview revertUpdateMapping(ProductAiAction action, Map<String, Object> payload) {
        Map<String, Object> before = parsePayload(action.getBeforeJson());
        Long mappingId = toLong(payload.get("mappingId"));
        Map<String, Object> restore = new java.util.HashMap<>();
        restore.put("targetField", before.get("targetField"));
        restore.put("targetFieldName", before.get("targetFieldName"));
        restore.put("mappingStatus", before.get("mappingStatus"));
        restore.put("transformRule", before.get("transformRule"));
        productAssistantService.updateMapping(action.getTaskId(), mappingId, restore);
        return productAssistantService.getTaskOverview(action.getTaskId());
    }

    private ProductImportOverview revertBatchUpdateMapping(ProductAiAction action, Map<String, Object> payload) {
        List<Map<String, Object>> mappings = (List<Map<String, Object>>) payload.get("mappings");
        if (mappings == null || mappings.isEmpty()) {
            return productAssistantService.getTaskOverview(action.getTaskId());
        }
        for (Map<String, Object> m : mappings) {
            Long mappingId = toLong(m.get("mappingId"));
            ProductImportMapping orig = mappingMapper.selectById(mappingId);
            if (orig != null) {
                Map<String, Object> restore = new java.util.HashMap<>();
                restore.put("targetField", orig.getTargetField());
                restore.put("targetFieldName", orig.getTargetFieldName());
                restore.put("mappingStatus", orig.getMappingStatus());
                restore.put("transformRule", orig.getTransformRule());
                productAssistantService.updateMapping(action.getTaskId(), mappingId, restore);
            }
        }
        return productAssistantService.getTaskOverview(action.getTaskId());
    }

    private ProductImportOverview revertUpdateRow(ProductAiAction action, Map<String, Object> payload) {
        Map<String, Object> before = parsePayload(action.getBeforeJson());
        Long rowId = toLong(payload.get("rowId"));
        Map<String, Object> restore = new java.util.HashMap<>();
        restore.put("productCode", before.get("productCode"));
        restore.put("productName", before.get("productName"));
        restore.put("productType", before.get("productType"));
        restore.put("categoryId", before.get("categoryId"));
        restore.put("categoryName", before.get("categoryName"));
        restore.put("specModel", before.get("specModel"));
        restore.put("unit", before.get("unit"));
        restore.put("material", before.get("material"));
        restore.put("color", before.get("color"));
        restore.put("brand", before.get("brand"));
        restore.put("drawingNo", before.get("drawingNo"));
        restore.put("version", before.get("version"));
        restore.put("customerPartNo", before.get("customerPartNo"));
        restore.put("supplierPartNo", before.get("supplierPartNo"));
        restore.put("barcode", before.get("barcode"));
        restore.put("purchasePrice", before.get("purchasePrice"));
        restore.put("costPrice", before.get("costPrice"));
        restore.put("salePrice", before.get("salePrice"));
        restore.put("currency", before.get("currency"));
        restore.put("taxRate", before.get("taxRate"));
        restore.put("minOrderQty", before.get("minOrderQty"));
        restore.put("safetyStock", before.get("safetyStock"));
        restore.put("leadTimeDays", before.get("leadTimeDays"));
        restore.put("importAction", before.get("importAction"));
        productAssistantService.updateRow(action.getTaskId(), rowId, restore);
        return productAssistantService.getTaskOverview(action.getTaskId());
    }

    private ProductImportOverview revertBatchUpdateRow(ProductAiAction action, Map<String, Object> payload) {
        List<Map<String, Object>> rows = (List<Map<String, Object>>) payload.get("rows");
        if (rows == null || rows.isEmpty()) {
            return productAssistantService.getTaskOverview(action.getTaskId());
        }
        for (Map<String, Object> r : rows) {
            Long rowId = toLong(r.get("rowId"));
            ProductImportRow orig = rowMapper.selectById(rowId);
            if (orig != null) {
                Map<String, Object> restore = new java.util.HashMap<>();
                restore.put("productCode", orig.getProductCode());
                restore.put("productName", orig.getProductName());
                restore.put("productType", orig.getProductType());
                restore.put("categoryId", orig.getCategoryId());
                restore.put("categoryName", orig.getCategoryName());
                restore.put("specModel", orig.getSpecModel());
                restore.put("unit", orig.getUnit());
                restore.put("material", orig.getMaterial());
                restore.put("color", orig.getColor());
                restore.put("brand", orig.getBrand());
                restore.put("drawingNo", orig.getDrawingNo());
                restore.put("version", orig.getVersion());
                restore.put("customerPartNo", orig.getCustomerPartNo());
                restore.put("supplierPartNo", orig.getSupplierPartNo());
                restore.put("barcode", orig.getBarcode());
                restore.put("purchasePrice", orig.getPurchasePrice());
                restore.put("costPrice", orig.getCostPrice());
                restore.put("salePrice", orig.getSalePrice());
                restore.put("currency", orig.getCurrency());
                restore.put("taxRate", orig.getTaxRate());
                restore.put("minOrderQty", orig.getMinOrderQty());
                restore.put("safetyStock", orig.getSafetyStock());
                restore.put("leadTimeDays", orig.getLeadTimeDays());
                restore.put("importAction", orig.getImportAction());
                productAssistantService.updateRow(action.getTaskId(), rowId, restore);
            }
        }
        return productAssistantService.getTaskOverview(action.getTaskId());
    }

    private ProductImportOverview revertFixError(ProductAiAction action, Map<String, Object> payload) {
        Map<String, Object> before = parsePayload(action.getBeforeJson());
        Long rowId = toLong(payload.get("rowId"));
        Long errorId = toLong(payload.get("errorId"));
        if (rowId != null && before.containsKey("row")) {
            @SuppressWarnings("unchecked")
            Map<String, Object> rowSnapshot = (Map<String, Object>) before.get("row");
            productAssistantService.updateRow(action.getTaskId(), rowId, rowSnapshot);
        }
        if (errorId != null) {
            errorMapper.update(new LambdaUpdateWrapper<ProductImportError>()
                    .eq(ProductImportError::getId, errorId)
                    .set(ProductImportError::getResolved, false));
        }
        return productAssistantService.getTaskOverview(action.getTaskId());
    }

    private ProductImportOverview revertBatchFixError(ProductAiAction action, Map<String, Object> payload) {
        List<Map<String, Object>> fixes = (List<Map<String, Object>>) payload.get("fixes");
        if (fixes == null || fixes.isEmpty()) {
            return productAssistantService.getTaskOverview(action.getTaskId());
        }
        for (Map<String, Object> fix : fixes) {
            Long rowId = toLong(fix.get("rowId"));
            Long errorId = toLong(fix.get("errorId"));
            ProductImportRow orig = rowMapper.selectById(rowId);
            if (orig != null) {
                Map<String, Object> restore = new java.util.HashMap<>();
                restore.put("productCode", orig.getProductCode());
                restore.put("productName", orig.getProductName());
                productAssistantService.updateRow(action.getTaskId(), rowId, restore);
            }
            if (errorId != null) {
                errorMapper.update(new LambdaUpdateWrapper<ProductImportError>()
                        .eq(ProductImportError::getId, errorId)
                        .set(ProductImportError::getResolved, false));
            }
        }
        return productAssistantService.getTaskOverview(action.getTaskId());
    }

    // ---------- 通用工具 ----------

    private void applyFix(Long rowId, Long errorId, Map<String, Object> payload) {
        String fixActionType = (String) payload.get("fixActionType");
        Object rawPayload = payload.getOrDefault("fixActionPayload",
                payload.getOrDefault("fixActionPayloadJson", Map.of()));
        Map<String, Object> fixPayload;
        if (rawPayload instanceof String s) {
            fixPayload = parsePayload(s);
        } else if (rawPayload instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> casted = (Map<String, Object>) rawPayload;
            fixPayload = casted;
        } else {
            fixPayload = Map.of();
        }

        ProductImportRow row = rowMapper.selectById(rowId);
        if (row == null) {
            throw new IllegalArgumentException("行不存在: " + rowId);
        }

        Map<String, Object> changes = new java.util.HashMap<>();
        switch (Objects.toString(fixActionType, "")) {
            case "set_value" -> {
                String field = (String) fixPayload.get("field");
                Object value = fixPayload.get("newValue");
                if (StringUtils.hasText(field)) {
                    changes.put(field, value);
                }
            }
            case "delete_char" -> {
                String field = (String) fixPayload.get("field");
                String chars = (String) fixPayload.get("chars");
                String current = getFieldValue(row, field);
                if (current != null && StringUtils.hasText(chars)) {
                    changes.put(field, current.replace(chars, ""));
                }
            }
            case "fill_default" -> {
                String field = (String) fixPayload.get("field");
                Object defaultValue = fixPayload.get("defaultValue");
                if (StringUtils.hasText(field)) {
                    changes.put(field, defaultValue);
                }
            }
            case "trim" -> {
                String field = (String) fixPayload.get("field");
                String current = getFieldValue(row, field);
                if (current != null) {
                    changes.put(field, current.trim());
                }
            }
            case "normalize_case" -> {
                String field = (String) fixPayload.get("field");
                String targetCase = (String) fixPayload.getOrDefault("targetCase", "upper");
                String current = getFieldValue(row, field);
                if (current != null) {
                    changes.put(field, "upper".equals(targetCase) ? current.toUpperCase() : current.toLowerCase());
                }
            }
            default -> {
                String field = (String) fixPayload.get("field");
                Object value = fixPayload.get("newValue");
                if (StringUtils.hasText(field)) {
                    changes.put(field, value);
                }
            }
        }
        if (!changes.isEmpty()) {
            productAssistantService.updateRow(row.getTaskId(), rowId, changes);
        }
        if (errorId != null) {
            errorMapper.update(new LambdaUpdateWrapper<ProductImportError>()
                    .eq(ProductImportError::getId, errorId)
                    .set(ProductImportError::getResolved, true));
        }
    }

    private String getFieldValue(ProductImportRow row, String field) {
        if (field == null) {
            return null;
        }
        return switch (field) {
            case "productCode" -> row.getProductCode();
            case "productName" -> row.getProductName();
            case "productType" -> row.getProductType();
            case "categoryName" -> row.getCategoryName();
            case "specModel" -> row.getSpecModel();
            case "unit" -> row.getUnit();
            case "material" -> row.getMaterial();
            case "color" -> row.getColor();
            case "brand" -> row.getBrand();
            case "drawingNo" -> row.getDrawingNo();
            case "version" -> row.getVersion();
            case "customerPartNo" -> row.getCustomerPartNo();
            case "supplierPartNo" -> row.getSupplierPartNo();
            case "barcode" -> row.getBarcode();
            case "currency" -> row.getCurrency();
            default -> null;
        };
    }

    // ---------- 快照 ----------

    private String snapshotMapping(Long mappingId) {
        ProductImportMapping m = mappingMapper.selectById(mappingId);
        if (m == null) {
            return "{}";
        }
        try {
            return objectMapper.writeValueAsString(m);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private String snapshotRow(Long rowId) {
        ProductImportRow r = rowMapper.selectById(rowId);
        if (r == null) {
            return "{}";
        }
        try {
            return objectMapper.writeValueAsString(r);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private String snapshotRowAndError(Long rowId, Long errorId) {
        Map<String, Object> snapshot = new java.util.HashMap<>();
        snapshot.put("row", parsePayload(snapshotRow(rowId)));
        if (errorId != null) {
            ProductImportError e = errorMapper.selectById(errorId);
            if (e != null) {
                try {
                    snapshot.put("error", objectMapper.readValue(objectMapper.writeValueAsString(e), Map.class));
                } catch (JsonProcessingException ex) {
                    // ignore
                }
            }
        }
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private String snapshotAfter(ProductAiAction action) {
        Map<String, Object> payload = parsePayload(action.getPayloadJson());
        Long mappingId = toLong(payload.get("mappingId"));
        Long rowId = toLong(payload.get("rowId"));
        if (mappingId != null) {
            return snapshotMapping(mappingId);
        }
        if (rowId != null) {
            return snapshotRow(rowId);
        }
        return "{}";
    }

    private static Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
