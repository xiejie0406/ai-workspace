package com.yupi.yuaiagent.knowflow.erp.product.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportError;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportMapping;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportRow;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportTask;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductImportErrorMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductImportMappingMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductImportRowMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductImportTaskMapper;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.AiActionItem;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.AiChatMessage;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.AiChatRequest;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.AiChatResponse;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductImportOverview;
import lombok.extern.slf4j.Slf4j;
import cn.knowflow.vendor.springai.chat.client.ChatClient;
import cn.knowflow.vendor.springai.chat.model.ChatModel;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ProductChatService {

    private static final String CHAT_SYSTEM_PROMPT = """
            你是 ERP 商品导入 AI 助手，负责理解用户意图并生成可执行的操作建议。
            你只能返回严格 JSON，格式如下：
            {
              "replyText": "对用户的自然语言回复（使用中文，简洁友好）",
              "actions": [
                {
                  "actionId": "uuid-短码-16位",
                  "intent": "update_mapping|batch_update_mapping|update_row|batch_update_row|fix_error|batch_fix_error|validate|dedup_check|chat",
                  "title": "操作标题",
                  "description": "操作说明",
                  "payload": { ... },
                  "confidence": 92.5,
                  "needsConfirm": true,
                  "aiReason": "为什么给出这个建议"
                }
              ]
            }

            规则：
            1. 商品助手 MVP 只负责识别、整理、建议和生成待人工确认动作。
            2. 所有 action 都必须 needsConfirm = true，不允许自动执行。
            3. confidence < 60 时，不生成 action，只给建议文字。
            4. 不允许生成 import action；写入 product 主表只能让用户点击工作台中的“确认写入”按钮。
            5. 批量修改、判重、修复错误都必须由前端按钮或用户逐条确认后执行。
            6. 用户说"确认""执行""同意"时，不要生成 confirm_pending，不要代表用户执行待确认操作，只提示他点击操作卡片或工作台按钮。
            7. 对于模糊意图（如"帮我看看""有什么问题"），只回复文字分析和建议，不生成 action。

            Action payload 规范：
            - update_mapping: { "mappingId": 123, "targetField": "productCode", "targetFieldName": "商品编码" }
            - batch_update_mapping: { "mappings": [{"mappingId":123,"targetField":"productCode"}] }
            - update_row: { "rowId": 456, "changes": { "productName": "新名称" } }
            - batch_update_row: { "rows": [{"rowId":456,"changes":{"productName":"新名称"}}] }
            - fix_error: { "rowId": 456, "errorId": 789, "fixActionType": "set_value", "fixActionPayload": { "field": "productName", "newValue": "修正后名称" } }
            - batch_fix_error: { "fixes": [{"rowId":456,"errorId":789,"fixActionType":"trim","fixActionPayload":{"field":"productName"}}] }
            - validate: { }
            - dedup_check: { }
            """;

    private static final Set<String> BLOCKED_CHAT_INTENTS = Set.of("import", "confirm_pending");
    private static final Set<String> SUPPORTED_ACTION_INTENTS = Set.of(
            "update_mapping", "batch_update_mapping", "update_row", "batch_update_row",
            "fix_error", "batch_fix_error", "validate", "dedup_check");

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;
    private final ProductImportTaskMapper taskMapper;
    private final ProductImportMappingMapper mappingMapper;
    private final ProductImportRowMapper rowMapper;
    private final ProductImportErrorMapper errorMapper;
    private final ProductAiActionService actionService;
    private final ProductAssistantService productAssistantService;

    public ProductChatService(
            ChatModel chatModel,
            ObjectMapper objectMapper,
            ProductImportTaskMapper taskMapper,
            ProductImportMappingMapper mappingMapper,
            ProductImportRowMapper rowMapper,
            ProductImportErrorMapper errorMapper,
            ProductAiActionService actionService,
            ProductAssistantService productAssistantService) {
        this.chatClient = ChatClient.builder(chatModel)
                .defaultSystem(CHAT_SYSTEM_PROMPT)
                .build();
        this.objectMapper = objectMapper;
        this.taskMapper = taskMapper;
        this.mappingMapper = mappingMapper;
        this.rowMapper = rowMapper;
        this.errorMapper = errorMapper;
        this.actionService = actionService;
        this.productAssistantService = productAssistantService;
    }

    public AiChatResponse chat(AiChatRequest request) {
        Long taskId = request.taskId();
        String message = request.message();
        if (!StringUtils.hasText(message)) {
            return new AiChatResponse("请输入您想执行的操作或遇到的问题。", List.of(), false,
                    taskId == null ? null : productAssistantService.getTaskOverview(taskId));
        }

        String context = buildTaskContext(taskId);
        String history = formatHistory(request.history());

        String prompt = """
                %s

                [对话历史]
                %s

                [用户当前输入]
                %s
                """.formatted(context, history, message);

        String aiJson;
        try {
            aiJson = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("AI 对话调用失败, taskId={}", taskId, e);
            return fallbackResponse(taskId, "AI 服务暂时不可用，请稍后重试或手动操作。");
        }

        Map<String, Object> aiResult;
        try {
            aiResult = objectMapper.readValue(extractJson(aiJson), new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            log.warn("AI 返回非标准 JSON, taskId={}, raw={}", taskId, aiJson);
            return fallbackResponse(taskId, cleanText(aiJson));
        }

        String replyText = (String) aiResult.getOrDefault("replyText", "已收到您的请求。");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> actionMaps = (List<Map<String, Object>>) aiResult.get("actions");

        List<AiActionItem> actions = new ArrayList<>();
        boolean anyNeedsConfirm = false;

        if (actionMaps != null && !actionMaps.isEmpty()) {
            for (Map<String, Object> am : actionMaps) {
                String intent = (String) am.get("intent");
                BigDecimal confidence = toBigDecimal(am.get("confidence"));
                @SuppressWarnings("unchecked")
                Map<String, Object> payload = (Map<String, Object>) am.getOrDefault("payload", Map.of());

                if (BLOCKED_CHAT_INTENTS.contains(intent)) {
                    replyText = appendNotice(replyText, "写入商品主表或批量确认必须在工作台中点击“确认写入”，我不会在聊天里代替用户执行。");
                    continue;
                }

                if ("cancel_pending".equals(intent)) {
                    List<com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAiAction> pending =
                            actionService.listActionsByTask(taskId, "pending_confirm");
                    if (!pending.isEmpty()) {
                        for (com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAiAction pa : pending) {
                            actionService.cancelAction(pa.getActionId());
                        }
                        return new AiChatResponse("已取消所有待确认的操作。",
                                List.of(), false, productAssistantService.getTaskOverview(taskId));
                    }
                    continue;
                }
                if ("chat".equals(intent) || confidence.compareTo(BigDecimal.valueOf(60)) < 0
                        || !SUPPORTED_ACTION_INTENTS.contains(intent)) {
                    continue;
                }

                anyNeedsConfirm = true;
                com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAiAction saved =
                        actionService.createAction(taskId, intent, payload, confidence,
                                (String) am.get("aiReason"));
                actions.add(new AiActionItem(
                        saved.getActionId(),
                        intent,
                        (String) am.get("title"),
                        (String) am.get("description"),
                        payload,
                        confidence,
                        true,
                        (String) am.get("aiReason")
                ));
            }
        }

        ProductImportOverview overview = taskId == null ? null : productAssistantService.getTaskOverview(taskId);
        return new AiChatResponse(replyText, actions, anyNeedsConfirm, overview);
    }

    private String buildTaskContext(Long taskId) {
        if (taskId == null) {
            return "[当前状态] 用户尚未选择导入任务。";
        }
        ProductImportTask task = taskMapper.selectById(taskId);
        if (task == null) {
            return "[当前状态] 任务不存在。";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("[当前任务状态]\n");
        sb.append("任务编号: ").append(task.getTaskNo()).append("\n");
        sb.append("任务名称: ").append(task.getTaskName()).append("\n");
        sb.append("当前步骤: ").append(task.getCurrentStep()).append("\n");
        sb.append("总数据行: ").append(task.getTotalRows()).append("\n");
        sb.append("有效行: ").append(task.getValidRows()).append("\n");
        sb.append("警告行: ").append(task.getWarningRows()).append("\n");
        sb.append("错误行: ").append(task.getErrorRows()).append("\n");

        List<ProductImportMapping> unmapped = mappingMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ProductImportMapping>()
                        .eq(ProductImportMapping::getTaskId, taskId)
                        .and(w -> w.isNull(ProductImportMapping::getTargetField).or().eq(ProductImportMapping::getTargetField, "")));
        if (!unmapped.isEmpty()) {
            sb.append("\n[未映射列]\n");
            for (ProductImportMapping m : unmapped) {
                sb.append("- ").append(m.getSourceColumn())
                        .append(" (样例: ").append(StringUtils.hasText(m.getSampleValue()) ? m.getSampleValue() : "无")
                        .append(")\n");
            }
        }

        List<ProductImportError> errors = errorMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ProductImportError>()
                        .eq(ProductImportError::getTaskId, taskId)
                        .eq(ProductImportError::getResolved, false));
        if (!errors.isEmpty()) {
            sb.append("\n[未修复错误]\n");
            Map<String, Long> errorTypeCount = errors.stream()
                    .collect(Collectors.groupingBy(e -> Objects.toString(e.getErrorType(), "其他"), Collectors.counting()));
            errorTypeCount.forEach((type, count) -> sb.append("- ").append(type).append(": ").append(count).append(" 条\n"));
        }

        if (task.getErrorRows() == 0 && task.getTotalRows() > 0) {
            sb.append("\n[提示] 当前任务无阻断错误，可执行校验或写入。");
        }

        List<com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAiAction> pending =
                actionService.listActionsByTask(taskId, "pending_confirm");
        if (!pending.isEmpty()) {
            sb.append("\n[待确认操作]\n");
            for (com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAiAction pa : pending) {
                sb.append("- ").append(pa.getIntent()).append(" (actionId=").append(pa.getActionId()).append(")\n");
            }
        }

        return sb.toString();
    }

    private String formatHistory(List<AiChatMessage> history) {
        if (history == null || history.isEmpty()) {
            return "无";
        }
        return history.stream()
                .map(h -> h.role() + ": " + h.content())
                .collect(Collectors.joining("\n"));
    }

    private String extractJson(String raw) {
        if (raw == null) {
            return "{}";
        }
        String trimmed = raw.trim();
        int start = trimmed.indexOf('{');
        int end = trimmed.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1);
        }
        return trimmed;
    }

    private String cleanText(String raw) {
        if (raw == null) {
            return "";
        }
        String text = raw.replaceAll("(?s)```json.*?```", "")
                .replaceAll("(?s)```.*?```", "")
                .replaceAll("[{}\\[\\]\"]", "")
                .trim();
        return text.isEmpty() ? "已收到您的请求。" : text;
    }

    private String appendNotice(String replyText, String notice) {
        if (!StringUtils.hasText(replyText)) {
            return notice;
        }
        if (replyText.contains(notice)) {
            return replyText;
        }
        return replyText + "\n\n" + notice;
    }

    private AiChatResponse fallbackResponse(Long taskId, String message) {
        return new AiChatResponse(message, List.of(), false,
                taskId == null ? null : productAssistantService.getTaskOverview(taskId));
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue());
        }
        if (value == null) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
