package com.ruoyi.knowflow;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

/** 客户端会话ID始终置于登录用户命名空间，防止共享ChatMemory串话。 */
public final class KnowFlowIdentity {
    private KnowFlowIdentity() { }
    public static String scopeChatId(String externalId) {
        return scopeChatId(com.ruoyi.common.utils.SecurityUtils.getUserId(), externalId);
    }
    public static String scopeChatId(Long userId, String externalId) {
        if (userId == null) throw new SecurityException("KnowFlow会话需要登录用户");
        String id = externalId == null || externalId.isBlank() ? UUID.randomUUID().toString() : externalId.trim();
        if (id.length() > 1024) throw new IllegalArgumentException("会话标识过长");
        try {
            return "knowflow-u" + userId + "-" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(id.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }
}
