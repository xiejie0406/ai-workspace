package com.yupi.yuaiagent.knowflow.erp.common.controller;

import com.yupi.yuaiagent.knowflow.erp.common.entity.ErpAiMessage;
import com.yupi.yuaiagent.knowflow.erp.common.entity.ErpAiSession;
import com.yupi.yuaiagent.knowflow.erp.common.service.ErpAiMessageService;
import com.yupi.yuaiagent.knowflow.erp.common.service.ErpAiSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 统一会话管理控制器
 *
 * 提供所有 AI 助手的会话增删改查和消息管理接口。
 */
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/erp-ai/sessions")
@Tag(name = "AI 会话管理（通用）", description = "所有 AI 助手的统一会话管理接口")
public class ErpAiSessionController {

    private final ErpAiSessionService sessionService;
    private final ErpAiMessageService messageService;

    public ErpAiSessionController(ErpAiSessionService sessionService, ErpAiMessageService messageService) {
        this.sessionService = sessionService;
        this.messageService = messageService;
    }

    @Operation(summary = "查询会话列表")
    @GetMapping
    public List<ErpAiSession> listSessions(@RequestParam String assistantType) {
        return sessionService.listSessions(assistantType);
    }

    @Operation(summary = "创建新会话")
    @PostMapping
    public ErpAiSession createSession(@RequestBody Map<String, String> body) {
        String assistantType = body.getOrDefault("assistantType", "item");
        String title = body.getOrDefault("title", "");
        if (title.isBlank()) {
            title = sessionService.generateDefaultTitle(assistantType);
        }
        return sessionService.createSession(assistantType, title);
    }

    @Operation(summary = "重命名会话")
    @PutMapping("/{sessionId}")
    public ErpAiSession renameSession(@PathVariable Long sessionId, @RequestBody Map<String, String> body) {
        String title = body.getOrDefault("title", "");
        return sessionService.renameSession(sessionId, title);
    }

    @Operation(summary = "删除会话")
    @DeleteMapping("/{sessionId}")
    public Boolean deleteSession(@PathVariable Long sessionId) {
        sessionService.deleteSession(sessionId);
        messageService.deleteBySessionId(sessionId);
        return true;
    }

    @Operation(summary = "查询会话消息列表")
    @GetMapping("/{sessionId}/messages")
    public List<ErpAiMessage> listMessages(@PathVariable Long sessionId) {
        return messageService.listMessages(sessionId);
    }

    @Operation(summary = "发送消息（保存用户消息）")
    @PostMapping("/{sessionId}/messages")
    public ErpAiMessage saveMessage(@PathVariable Long sessionId, @RequestBody Map<String, Object> body) {
        String role = (String) body.getOrDefault("role", "user");
        String content = (String) body.getOrDefault("content", "");
        Object businessPayload = body.get("businessPayload");
        ErpAiMessage message = messageService.saveMessage(sessionId, role, content, businessPayload);
        // 首条消息自动重命名
        if ("user".equals(role)) {
            sessionService.autoRenameByFirstMessage(sessionId, content);
        }
        sessionService.touchSession(sessionId);
        return message;
    }
}
