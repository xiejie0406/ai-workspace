package com.yupi.yuaiagent.knowflow.erp.common.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.yupi.yuaiagent.knowflow.erp.common.entity.ErpAiSession;
import com.yupi.yuaiagent.knowflow.erp.common.mapper.ErpAiSessionMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 统一会话管理 Service
 */
@Slf4j
@Service
public class ErpAiSessionService {

    private final ErpAiSessionMapper sessionMapper;

    public ErpAiSessionService(ErpAiSessionMapper sessionMapper) {
        this.sessionMapper = sessionMapper;
    }

    /**
     * 查询指定助手类型的会话列表
     */
    public List<ErpAiSession> listSessions(String assistantType) {
        LambdaQueryWrapper<ErpAiSession> wrapper = new LambdaQueryWrapper<ErpAiSession>()
                .eq(ErpAiSession::getAssistantType, assistantType)
                .eq(ErpAiSession::getDeleted, false)
                .orderByDesc(ErpAiSession::getUpdatedAt);
        return sessionMapper.selectList(wrapper);
    }

    /**
     * 创建新会话
     */
    public ErpAiSession createSession(String assistantType, String title) {
        ErpAiSession session = new ErpAiSession();
        session.setAssistantType(assistantType);
        session.setTitle(title);
        session.setStatus("active");
        session.setCreatedBy(0L);
        session.setCreatedAt(LocalDateTime.now());
        session.setUpdatedAt(LocalDateTime.now());
        session.setDeleted(false);
        sessionMapper.insert(session);
        return session;
    }

    /**
     * 重命名会话
     */
    public ErpAiSession renameSession(Long sessionId, String newTitle) {
        ErpAiSession session = sessionMapper.selectById(sessionId);
        if (session == null || Boolean.TRUE.equals(session.getDeleted())) {
            throw new IllegalArgumentException("会话不存在, sessionId=" + sessionId);
        }
        session.setTitle(newTitle);
        session.setUpdatedAt(LocalDateTime.now());
        sessionMapper.updateById(session);
        return session;
    }

    /**
     * 根据第一条消息自动重命名会话
     */
    public void autoRenameByFirstMessage(Long sessionId, String firstMessage) {
        if (firstMessage == null || firstMessage.isBlank()) {
            return;
        }
        String title = firstMessage.length() > 20
                ? firstMessage.substring(0, 20) + "..."
                : firstMessage;
        LambdaUpdateWrapper<ErpAiSession> wrapper = new LambdaUpdateWrapper<ErpAiSession>()
                .eq(ErpAiSession::getId, sessionId)
                .eq(ErpAiSession::getTitle, "新建会话")
                .set(ErpAiSession::getTitle, title)
                .set(ErpAiSession::getUpdatedAt, LocalDateTime.now());
        sessionMapper.update(null, wrapper);
    }

    /**
     * 删除会话（软删除）
     */
    public void deleteSession(Long sessionId) {
        LambdaUpdateWrapper<ErpAiSession> wrapper = new LambdaUpdateWrapper<ErpAiSession>()
                .eq(ErpAiSession::getId, sessionId)
                .set(ErpAiSession::getDeleted, true)
                .set(ErpAiSession::getUpdatedAt, LocalDateTime.now());
        sessionMapper.update(null, wrapper);
    }

    /**
     * 获取会话详情
     */
    public ErpAiSession getSession(Long sessionId) {
        ErpAiSession session = sessionMapper.selectById(sessionId);
        if (session != null && Boolean.TRUE.equals(session.getDeleted())) {
            return null;
        }
        return session;
    }

    /**
     * 更新会话时间戳
     */
    public void touchSession(Long sessionId) {
        LambdaUpdateWrapper<ErpAiSession> wrapper = new LambdaUpdateWrapper<ErpAiSession>()
                .eq(ErpAiSession::getId, sessionId)
                .set(ErpAiSession::getUpdatedAt, LocalDateTime.now());
        sessionMapper.update(null, wrapper);
    }

    /**
     * 生成下一个默认会话标题
     */
    public String generateDefaultTitle(String assistantType) {
        LambdaQueryWrapper<ErpAiSession> wrapper = new LambdaQueryWrapper<ErpAiSession>()
                .eq(ErpAiSession::getAssistantType, assistantType)
                .likeRight(ErpAiSession::getTitle, "新建会话");
        Long count = sessionMapper.selectCount(wrapper);
        return "新建会话" + (count + 1);
    }
}
