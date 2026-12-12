package com.yupi.yuaiagent.knowflow.erp.chat.module;

import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpAiAction;
import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatReply;
import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatRequest;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.AiActionItem;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.AiChatMessage;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.AiChatRequest;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.AiChatResponse;
import com.yupi.yuaiagent.knowflow.erp.product.service.ProductChatService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 商品助手 AI 聊天模块
 */
@Component
public class ProductAiModule implements ErpAiModule {

    @Resource
    private ProductChatService productChatService;

    @Override
    public String getModuleKey() {
        return "item";
    }

    @Override
    public ErpChatReply chat(ErpChatRequest request) {
        List<AiChatMessage> history = null;
        if (request.history() != null) {
            history = request.history().stream()
                    .map(m -> new AiChatMessage(m.role(), m.content()))
                    .toList();
        }

        AiChatRequest productRequest = new AiChatRequest(
                request.taskId(),
                null,
                null,
                request.message(),
                history
        );

        AiChatResponse response = productChatService.chat(productRequest);

        List<ErpAiAction> actions = response.actions() != null
                ? response.actions().stream().map(this::toErpAiAction).toList()
                : List.of();

        return new ErpChatReply(
                response.replyText(),
                actions,
                Boolean.TRUE.equals(response.needsConfirm()),
                response.taskOverview() != null ? Map.of("taskOverview", response.taskOverview()) : null
        );
    }

    private ErpAiAction toErpAiAction(AiActionItem item) {
        return new ErpAiAction(
                item.actionId(),
                item.intent(),
                item.title(),
                item.description(),
                item.payload(),
                item.confidence(),
                Boolean.TRUE.equals(item.needsConfirm()),
                item.aiReason()
        );
    }
}
