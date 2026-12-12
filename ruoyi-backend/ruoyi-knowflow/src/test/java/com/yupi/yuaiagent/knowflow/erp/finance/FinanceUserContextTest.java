package com.yupi.yuaiagent.knowflow.erp.finance;

import com.yupi.yuaiagent.knowflow.erp.finance.security.FinanceRoles;
import com.yupi.yuaiagent.knowflow.erp.finance.security.FinanceUserContext;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinanceUserContextTest {

    @Test
    void adminHasAllFinancePermissions() {
        FinanceUserContext context = new FinanceUserContext(
                1L,
                "admin",
                Set.of(FinanceRoles.ADMIN),
                "req-1",
                "idem-1",
                "127.0.0.1",
                "JUnit",
                false);

        assertTrue(context.hasAnyRole(FinanceRoles.FINANCE_SUPERVISOR));
        assertTrue(context.hasAnyRole(FinanceRoles.FINANCE_AUDITOR));
    }

    @Test
    void cashierCannotApproveHighRiskPayment() {
        FinanceUserContext context = new FinanceUserContext(
                2L,
                "cashier",
                Set.of(FinanceRoles.FINANCE_CASHIER),
                "req-2",
                "idem-2",
                "127.0.0.1",
                "JUnit",
                false);

        assertTrue(context.hasAnyRole(FinanceRoles.FINANCE_CASHIER));
        assertFalse(context.hasAnyRole(FinanceRoles.FINANCE_SUPERVISOR));
    }
}
