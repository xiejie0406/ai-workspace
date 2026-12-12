package com.yupi.yuaiagent.knowflow.erp.chat.model;

import java.util.List;
import java.util.Map;

/**
 * ERP AI 助手统一聊天响应
 */
public record ErpChatReply(
        String replyText,
        List<ErpAiAction> actions,
        boolean needsConfirm,
        Map<String, Object> overview
) {
    public static ErpChatReply text(String replyText) {
        return new ErpChatReply(replyText, List.of(), false, null);
    }

    public static ErpChatReply text(String replyText, Map<String, Object> overview) {
        return new ErpChatReply(replyText, List.of(), false, overview);
    }
}
