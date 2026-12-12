package com.yupi.yuaiagent.knowflow.erp.finance;

import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceAiAction;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceAiCitation;
import com.yupi.yuaiagent.knowflow.erp.finance.model.FinanceAssistantModels.FinanceSourcedAiReply;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinancePhase4ModelTest {

    @Test
    void sourcedAiReplyCarriesCitationsAndGuardedActions() {
        FinanceSourcedAiReply reply = new FinanceSourcedAiReply(
                "优先催收华南客户 A。",
                List.of(new FinanceAiCitation("erp_fin_receivable", 1L, "SO-24018", "应收单", "unpaid_amount", "￥126000", 95)),
                List.of(new FinanceAiAction("generate_collection_list", "生成催收清单", true))
        );

        assertEquals(1, reply.citations().size());
        assertEquals("SO-24018", reply.citations().get(0).sourceNo());
        assertTrue(reply.actions().get(0).requiresConfirmation());
    }
}
