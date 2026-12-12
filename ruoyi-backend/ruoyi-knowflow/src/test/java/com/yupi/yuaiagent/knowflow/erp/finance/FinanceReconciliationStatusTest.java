package com.yupi.yuaiagent.knowflow.erp.finance;

import com.yupi.yuaiagent.knowflow.erp.finance.model.enums.FinanceReconciliationStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinanceReconciliationStatusTest {

    @Test
    void draftCanSubmitButNeedsReviewBeforeConfirm() {
        FinanceReconciliationStatus status = FinanceReconciliationStatus.from("draft");

        assertTrue(status.editable());
        assertTrue(status.canSubmit());
        assertFalse(status.canConfirm());
        assertTrue(status.active());
    }

    @Test
    void pendingReviewCanConfirmButCannotEdit() {
        FinanceReconciliationStatus status = FinanceReconciliationStatus.from("pending_review");

        assertFalse(status.editable());
        assertFalse(status.canSubmit());
        assertTrue(status.canConfirm());
        assertTrue(status.active());
    }

    @Test
    void confirmedCannotBeChangedAgain() {
        FinanceReconciliationStatus status = FinanceReconciliationStatus.from("confirmed");

        assertFalse(status.editable());
        assertFalse(status.canSubmit());
        assertFalse(status.canReject());
        assertFalse(status.canCancel());
        assertTrue(status.canConfirm());
        assertFalse(status.active());
    }

    @Test
    void rejectedAndCancelledCannotConfirm() {
        assertFalse(FinanceReconciliationStatus.from("rejected").canConfirm());
        assertFalse(FinanceReconciliationStatus.from("cancelled").canConfirm());
    }

    @Test
    void unknownStatusFailsFast() {
        assertThrows(IllegalArgumentException.class, () -> FinanceReconciliationStatus.from("unknown"));
    }
}
