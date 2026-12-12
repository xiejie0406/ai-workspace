package com.ruoyi.paiagent.config;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.context.request.RequestAttributes;

/**
 * 每次后台执行独立的属性容器，仅支持若依权限上下文使用的 request 属性。
 * 不持有 ServletRequest、会话或令牌，原 HTTP 请求结束后仍可完成当前已授权任务。
 */
public final class PaiAgentTaskRequestAttributes implements RequestAttributes, AutoCloseable {
    private final Map<String, Object> attributes = new LinkedHashMap<>();
    private boolean closed;

    @Override
    public Object getAttribute(String name, int scope) { requireRequestScope(scope); return attributes.get(name); }

    @Override
    public void setAttribute(String name, Object value, int scope) {
        requireRequestScope(scope);
        if (value == null) attributes.remove(name); else attributes.put(name, value);
    }

    @Override
    public void removeAttribute(String name, int scope) { requireRequestScope(scope); attributes.remove(name); }

    @Override
    public String[] getAttributeNames(int scope) { requireRequestScope(scope); return attributes.keySet().toArray(String[]::new); }

    @Override
    public void registerDestructionCallback(String name, Runnable callback, int scope) {
        throw new UnsupportedOperationException("后台任务属性不支持Servlet生命周期回调");
    }

    @Override
    public Object resolveReference(String key) { throw unsupportedSessionOrRequest(); }

    @Override
    public String getSessionId() { throw unsupportedSessionOrRequest(); }

    @Override
    public Object getSessionMutex() { throw unsupportedSessionOrRequest(); }

    @Override
    public void close() { attributes.clear(); closed = true; }

    private void requireRequestScope(int scope) {
        if (closed) throw new IllegalStateException("后台任务属性已经销毁");
        if (scope != SCOPE_REQUEST) throw unsupportedSessionOrRequest();
    }

    private UnsupportedOperationException unsupportedSessionOrRequest() {
        return new UnsupportedOperationException("后台任务不提供HTTP请求或会话引用");
    }
}
