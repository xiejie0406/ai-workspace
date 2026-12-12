package com.yupi.yuaiagent.knowflow.erp.common.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yupi.yuaiagent.knowflow.erp.common.entity.ErpAiMessage;
import com.yupi.yuaiagent.knowflow.erp.common.mapper.ErpAiMessageMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 统一消息管理 Service
 */
@Slf4j
@Service
public class ErpAiMessageService {

    private final ErpAiMessageMapper messageMapper;
    private final ObjectMapper objectMapper;

    public ErpAiMessageService(ErpAiMessageMapper messageMapper, ObjectMapper objectMapper) {
        this.messageMapper = messageMapper;
        this.objectMapper = objectMapper;
    }

    /**
     * 保存消息
     */
    public ErpAiMessage saveMessage(Long sessionId, String role, String content) {
        return saveMessage(sessionId, role, content, null);
    }

    /**
     * 保存消息（带业务载荷）
     */
    public ErpAiMessage saveMessage(Long sessionId, String role, String content, Object businessPayload) {
        ErpAiMessage message = new ErpAiMessage();
        message.setSessionId(sessionId);
        message.setRole(role);
        message.setContent(content);
        message.setCreatedAt(LocalDateTime.now());
        if (businessPayload != null) {
            try {
                message.setBusinessPayload(objectMapper.writeValueAsString(businessPayload));
            } catch (Exception e) {
                log.warn("序列化业务载荷失败, sessionId={}", sessionId, e);
            }
        }
        messageMapper.insert(message);
        return message;
    }

    /**
     * 查询会话的消息列表
     */
    public List<ErpAiMessage> listMessages(Long sessionId) {
        LambdaQueryWrapper<ErpAiMessage> wrapper = new LambdaQueryWrapper<ErpAiMessage>()
                .eq(ErpAiMessage::getSessionId, sessionId)
                .orderByAsc(ErpAiMessage::getCreatedAt);
        return messageMapper.selectList(wrapper);
    }

    /**
     * 查询会话最近 N 条消息（用于构建 AI 上下文）
     */
    public List<ErpAiMessage> listRecentMessages(Long sessionId, int limit) {
        LambdaQueryWrapper<ErpAiMessage> wrapper = new LambdaQueryWrapper<ErpAiMessage>()
                .eq(ErpAiMessage::getSessionId, sessionId)
                .orderByDesc(ErpAiMessage::getCreatedAt)
                .last("LIMIT " + limit);
        List<ErpAiMessage> messages = messageMapper.selectList(wrapper);
        java.util.Collections.reverse(messages);
        return messages;
    }

    /**
     * 删除会话的所有消息
     */
    public void deleteBySessionId(Long sessionId) {
        LambdaQueryWrapper<ErpAiMessage> wrapper = new LambdaQueryWrapper<ErpAiMessage>()
                .eq(ErpAiMessage::getSessionId, sessionId);
        messageMapper.delete(wrapper);
    }

    /**
     * 统计会话消息数
     */
    public long countBySessionId(Long sessionId) {
        LambdaQueryWrapper<ErpAiMessage> wrapper = new LambdaQueryWrapper<ErpAiMessage>()
                .eq(ErpAiMessage::getSessionId, sessionId);
        return messageMapper.selectCount(wrapper);
    }
}
