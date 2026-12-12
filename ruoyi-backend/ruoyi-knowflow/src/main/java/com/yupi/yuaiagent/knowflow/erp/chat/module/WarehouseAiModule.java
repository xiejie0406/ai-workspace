package com.yupi.yuaiagent.knowflow.erp.chat.module;

import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpAiAction;
import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatReply;
import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatRequest;
import com.yupi.yuaiagent.knowflow.erp.warehouse.model.WarehouseAssistantModels.AiActionResponse;
import com.yupi.yuaiagent.knowflow.erp.warehouse.service.WarehouseAssistantService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 仓库助手 AI 聊天模块
 */
@Component
public class WarehouseAiModule implements ErpAiModule {

    @Resource
    private WarehouseAssistantService warehouseAssistantService;

    @Override
    public String getModuleKey() {
        return "warehouse";
    }

    @Override
    public ErpChatReply chat(ErpChatRequest request) {
        Map<String, Object> body = new HashMap<>();
        body.put("message", request.message());
        if (request.extra() != null) {
            body.putAll(request.extra());
        }

        List<AiActionResponse> responses = warehouseAssistantService.chat(body);

        List<ErpAiAction> actions = responses.stream()
                .map(this::toErpAiAction)
                .toList();

        String replyText = responses.isEmpty()
                ? "已收到您的请求。"
                : responses.get(0).message();

        return new ErpChatReply(replyText, actions, !actions.isEmpty(), null);
    }

    private ErpAiAction toErpAiAction(AiActionResponse r) {
        return new ErpAiAction(
                null,
                r.type(),
                r.title(),
                r.message(),
                r.payload(),
                null,
                true,
                r.action()
        );
    }
}
