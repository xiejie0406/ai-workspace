package com.yupi.yuaiagent.knowflow.erp.chat;

import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatReply;
import com.yupi.yuaiagent.knowflow.erp.chat.model.ErpChatRequest;
import com.yupi.yuaiagent.knowflow.erp.planning.service.PlanningService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * ERP AI 助手统一聊天入口
 */
@Slf4j
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/erp-ai")
public class ErpAiChatController {

    @Resource
    private ErpAiChatService erpAiChatService;

    @Resource
    private PlanningService planningService;

    /**
     * 统一聊天接口
     */
    @PostMapping("/chat")
    public ErpChatReply chat(@RequestBody ErpChatRequest request) {
        return erpAiChatService.chat(request);
    }

    /**
     * 排产助手流式聊天（排产模块使用 Flux 流式响应，单独提供接口）
     */
    @GetMapping(value = "/planning/{planId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamPlanningChat(
            @PathVariable String planId,
            @RequestParam String message) {
        return planningService.streamAiChat(planId, message);
    }
}
