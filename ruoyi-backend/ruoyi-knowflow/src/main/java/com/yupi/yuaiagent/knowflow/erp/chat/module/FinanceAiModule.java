package com.yupi.yuaiagent.knowflow.erp.chat.module;

import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpAiAction;
import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatReply;
import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatRequest;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceAiReply;
import com.yupi.yuaiagent.knowflow.erp.finance.service.FinanceAssistantService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 财务助手 AI 聊天模块
 */
@Component
public class FinanceAiModule implements ErpAiModule {

    @Resource
    private FinanceAssistantService financeAssistantService;

    @Override
    public String getModuleKey() {
        return "finance";
    }

    @Override
    public ErpChatReply chat(ErpChatRequest request) {
        Map<String, Object> body = new HashMap<>();
        body.put("message", request.message());
        if (request.extra() != null) {
            body.putAll(request.extra());
        }

        FinanceAiReply reply = financeAssistantService.chat(body);

        List<ErpAiAction> actions = reply.nextActions() != null
                ? reply.nextActions().stream().map(actionText -> new ErpAiAction(
                        null, null, actionText, null, null, null, false, null
                )).toList()
                : List.of();

        return new ErpChatReply(
                reply.answer(),
                actions,
                !actions.isEmpty(),
                reply.sources() != null ? Map.of("sources", reply.sources()) : null
        );
    }
}
