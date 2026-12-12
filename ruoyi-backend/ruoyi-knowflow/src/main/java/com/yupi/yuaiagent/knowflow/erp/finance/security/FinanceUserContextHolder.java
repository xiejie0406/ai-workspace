package com.yupi.yuaiagent.knowflow.erp.finance.security;

public final class FinanceUserContextHolder {

    private static final ThreadLocal<FinanceUserContext> HOLDER = new ThreadLocal<>();

    private FinanceUserContextHolder() {
    }

    public static void set(FinanceUserContext context) {
        HOLDER.set(context);
    }

    public static FinanceUserContext get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
