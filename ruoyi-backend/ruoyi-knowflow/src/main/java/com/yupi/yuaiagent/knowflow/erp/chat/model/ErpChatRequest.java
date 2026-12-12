package com.yupi.yuaiagent.knowflow.erp.chat.model;

import java.util.List;
import java.util.Map;

/**
 * ERP AI 助手统一聊天请求
 */
public record ErpChatRequest(
        String module,
        String message,
        Long taskId,
        Long quoteId,
        String planId,
        List<ChatMessage> history,
        Map<String, Object> extra
) {
    public record ChatMessage(String role, String content) {
    }
}
