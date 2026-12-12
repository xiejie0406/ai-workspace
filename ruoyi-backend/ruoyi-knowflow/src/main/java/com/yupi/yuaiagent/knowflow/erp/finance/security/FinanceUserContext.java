package com.yupi.yuaiagent.knowflow.erp.finance.security;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public record FinanceUserContext(
        Long userId,
        String username,
        Set<String> roles,
        String requestId,
        String idempotencyKey,
        String clientIp,
        String userAgent,
        boolean fallbackUser
) {

    public boolean hasAnyRole(String... requiredRoles) {
        if (roles.contains(FinanceRoles.ADMIN)) {
            return true;
        }
        return Arrays.stream(requiredRoles).anyMatch(roles::contains);
    }

    public String roleText() {
        return String.join(",", roles);
    }

    public static FinanceUserContext fallback(String requestId, String idempotencyKey, String clientIp, String userAgent) {
        return new FinanceUserContext(
                1L,
                "本地财务主管",
                new LinkedHashSet<>(Set.of(
                        FinanceRoles.ADMIN,
                        FinanceRoles.FINANCE_SUPERVISOR,
                        FinanceRoles.FINANCE_CASHIER,
                        FinanceRoles.AR_ACCOUNTANT,
                        FinanceRoles.AP_ACCOUNTANT,
                        FinanceRoles.FINANCE_AUDITOR
                )),
                requestId,
                idempotencyKey,
                clientIp,
                userAgent,
                true
        );
    }

    public static Set<String> parseRoles(String rolesText) {
        if (rolesText == null || rolesText.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(rolesText.split(","))
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public static Long parseUserId(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public static String requireText(String value, String fallback) {
        return Objects.requireNonNullElse(value, fallback);
    }
}
