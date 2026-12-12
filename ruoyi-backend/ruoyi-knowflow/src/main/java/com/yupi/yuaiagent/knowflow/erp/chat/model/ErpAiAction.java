package com.yupi.yuaiagent.knowflow.erp.chat.model;

import java.math.BigDecimal;
import java.util.Map;

/**
 * ERP AI 助手统一动作模型
 */
public record ErpAiAction(
        String actionId,
        String actionType,
        String title,
        String description,
        Map<String, Object> payload,
        BigDecimal confidence,
        boolean needsConfirm,
        String aiReason
) {
}
