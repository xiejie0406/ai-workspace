package com.yupi.yuaiagent.knowflow.erp.chat.module;

import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpAiAction;
import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatReply;
import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatRequest;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteAiAction;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.QuoteAiChatResult;
import com.yupi.yuaiagent.knowflow.erp.quote.service.QuoteAssistantService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 报价助手 AI 聊天模块
 */
@Component
public class QuoteAiModule implements ErpAiModule {

    @Resource
    private QuoteAssistantService quoteAssistantService;

    @Override
    public String getModuleKey() {
        return "quote";
    }

    @Override
    public ErpChatReply chat(ErpChatRequest request) {
        if (request.quoteId() == null) {
            return ErpChatReply.text("请先选择一个报价单。");
        }

        Map<String, Object> body = new HashMap<>();
        body.put("message", request.message());
        if (request.history() != null) {
            body.put("history", request.history());
        }
        if (request.extra() != null) {
            body.putAll(request.extra());
        }

        QuoteAiChatResult result = quoteAssistantService.chat(request.quoteId(), body);

        List<ErpAiAction> actions = result.actions() != null
                ? result.actions().stream().map(this::toErpAiAction).toList()
                : List.of();

        return new ErpChatReply(
                result.replyText(),
                actions,
                result.needsConfirm(),
                result.quoteOverview() != null ? Map.of("quoteOverview", result.quoteOverview()) : null
        );
    }

    private ErpAiAction toErpAiAction(ErpQuoteAiAction a) {
        return new ErpAiAction(
                a.getId() != null ? String.valueOf(a.getId()) : null,
                a.getActionType(),
                a.getActionTitle(),
                null,
                null,
                null,
                Boolean.TRUE.equals(a.getNeedsConfirm()),
                null
        );
    }
}
