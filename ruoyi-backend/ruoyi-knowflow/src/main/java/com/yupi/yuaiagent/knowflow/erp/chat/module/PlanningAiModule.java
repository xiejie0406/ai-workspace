package com.yupi.yuaiagent.knowflow.erp.chat.module;

import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatReply;
import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatRequest;
import com.yupi.yuaiagent.knowflow.erp.planning.service.PlanningService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 排产助手 AI 聊天模块（同步版本）
 * <p>流式接口直接走 PlanningController，不经过此 Module。</p>
 */
@Slf4j
@Component
public class PlanningAiModule implements ErpAiModule {

    @Resource
    private PlanningService planningService;

    @Override
    public String getModuleKey() {
        return "planning";
    }

    @Override
    public ErpChatReply chat(ErpChatRequest request) {
        if (request.planId() == null) {
            return ErpChatReply.text("请先选择一个排产方案。");
        }

        try {
            StringBuilder sb = new StringBuilder();
            planningService.streamAiChat(request.planId(), request.message())
                    .doOnNext(sb::append)
                    .blockLast();

            return ErpChatReply.text(sb.toString(), Map.of("planId", request.planId()));
        } catch (Exception e) {
            log.error("排产助手 AI 聊天失败, planId={}", request.planId(), e);
            return ErpChatReply.text("排产助手处理失败，请稍后重试。");
        }
    }
}
