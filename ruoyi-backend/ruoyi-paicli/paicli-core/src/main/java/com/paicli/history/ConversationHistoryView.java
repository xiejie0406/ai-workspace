package com.paicli.history;

import com.paicli.llm.LlmClient;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** 已确认的结构化模型投递视图；旧系统消息不成为本次运行的规则或权限。 */
public final class ConversationHistoryView {
    private ConversationHistoryView() { }

    public static List<LlmClient.Message> confirmed(List<LlmClient.Message> history) {
        Objects.requireNonNull(history, "history");
        List<LlmClient.Message> result = new ArrayList<>();
        Set<String> pending = new HashSet<>();
        for (LlmClient.Message message : history) {
            Objects.requireNonNull(message, "history message");
            if ("system".equals(message.role())) continue;
            if (!Set.of("user", "assistant", "tool").contains(message.role())) {
                throw new IllegalArgumentException("不支持的历史消息角色");
            }
            if ("tool".equals(message.role())) {
                if (message.toolCallId() == null || !pending.remove(message.toolCallId())) {
                    throw new IllegalArgumentException("历史工具结果没有匹配的调用");
                }
            } else {
                if (!pending.isEmpty()) throw new IllegalArgumentException("历史工具调用缺少结果");
                if (message.toolCalls() != null && !message.toolCalls().isEmpty()) {
                    if (!"assistant".equals(message.role())) {
                        throw new IllegalArgumentException("历史工具调用角色不正确");
                    }
                    for (LlmClient.ToolCall call : message.toolCalls()) {
                        if (call == null || call.id() == null || call.id().isBlank()
                                || call.function() == null || !pending.add(call.id())) {
                            throw new IllegalArgumentException("历史工具调用不完整或编号重复");
                        }
                    }
                }
            }
            // 保留原消息中的工具关联、媒体、Responses协议项和本轮提醒，不拼成纯文本。
            result.add(message);
        }
        if (!pending.isEmpty()) throw new IllegalArgumentException("历史工具调用缺少结果");
        return List.copyOf(result);
    }
}
