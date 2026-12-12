package com.yupi.yuaiagent.knowflow.erp.finance.security;

import com.yupi.yuaiagent.knowflow.erp.finance.config.FinanceProductionProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;
import java.util.UUID;

@Component
public class FinanceUserContextInterceptor implements HandlerInterceptor {

    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_USER_NAME = "X-User-Name";
    public static final String HEADER_USER_ROLES = "X-User-Roles";
    public static final String HEADER_REQUEST_ID = "X-Request-Id";
    public static final String HEADER_IDEMPOTENCY_KEY = "Idempotency-Key";

    private final FinanceProductionProperties properties;

    public FinanceUserContextInterceptor(FinanceProductionProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String requestId = text(request.getHeader(HEADER_REQUEST_ID), UUID.randomUUID().toString());
        String idempotencyKey = text(request.getHeader(HEADER_IDEMPOTENCY_KEY), null);
        String clientIp = clientIp(request);
        String userAgent = text(request.getHeader("User-Agent"), "");
        var login = com.ruoyi.common.utils.SecurityUtils.getLoginUser();
        java.util.Set<String> roles = new java.util.LinkedHashSet<>();
        if (login.getUser().getRoles() != null) {
            login.getUser().getRoles().forEach(role -> roles.add(role.getRoleKey()));
        }
        if (com.ruoyi.common.utils.SecurityUtils.isAdmin(login.getUserId())) {
            roles.add(FinanceRoles.ADMIN);
        }
        FinanceUserContext context = new FinanceUserContext(login.getUserId(), login.getUsername(), roles,
                requestId, idempotencyKey, clientIp, userAgent, false);

        FinanceUserContextHolder.set(context);
        response.setHeader(HEADER_REQUEST_ID, requestId);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        FinanceUserContextHolder.clear();
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String text(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
