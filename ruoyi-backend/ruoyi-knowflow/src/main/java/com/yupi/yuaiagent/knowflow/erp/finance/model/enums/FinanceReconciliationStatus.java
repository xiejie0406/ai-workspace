package com.yupi.yuaiagent.knowflow.erp.finance.model.enums;

import java.util.Arrays;
import java.util.Set;

public enum FinanceReconciliationStatus {

    DRAFT("draft"),
    PENDING_REVIEW("pending_review"),
    PENDING_APPROVAL("pending_approval"),
    CONFIRMED("confirmed"),
    REJECTED("rejected"),
    CANCELLED("cancelled");

    private final String code;

    FinanceReconciliationStatus(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public boolean editable() {
        return this == DRAFT || this == REJECTED;
    }

    public boolean active() {
        return this == DRAFT || this == PENDING_REVIEW || this == PENDING_APPROVAL;
    }

    public boolean canSubmit() {
        return this == DRAFT || this == REJECTED;
    }

    public boolean canReject() {
        return this == DRAFT || this == PENDING_REVIEW || this == PENDING_APPROVAL;
    }

    public boolean canCancel() {
        return this == DRAFT || this == PENDING_REVIEW || this == PENDING_APPROVAL;
    }

    public boolean canConfirm() {
        return this == PENDING_REVIEW || this == PENDING_APPROVAL || this == CONFIRMED;
    }

    public static FinanceReconciliationStatus from(String code) {
        return Arrays.stream(values())
                .filter(status -> status.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未知核销状态：" + code));
    }

    public static Set<String> activeCodes() {
        return Set.of(DRAFT.code, PENDING_REVIEW.code, PENDING_APPROVAL.code);
    }
}
