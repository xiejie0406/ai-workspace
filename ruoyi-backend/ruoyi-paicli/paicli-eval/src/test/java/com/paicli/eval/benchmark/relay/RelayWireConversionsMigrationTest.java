package com.paicli.eval.benchmark.relay;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paicli.llm.LlmClient;
import com.paicli.prompt.TurnReminder;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RelayWireConversionsMigrationTest {
    @Test void messageRoundTripPreservesReminderAndEncryptedResponseItems() throws Exception {
        var item = new ObjectMapper().readTree("{\"type\":\"reasoning\",\"encrypted_content\":\"synthetic-state\"}");
        var user = new LlmClient.Message("user", "继续", null, null, null, null, null,
                new TurnReminder("2026-12-06", "Asia/Shanghai", "使用原目录"));
        var assistant = new LlmClient.Message("assistant", "已完成", null, null, null, null, List.of(item));
        var restored = RelayWireConversions.fromWireMessages(RelayWireConversions.toWireMessages(List.of(user, assistant)));
        assertEquals(user.role(), restored.get(0).role());
        assertEquals(user.content(), restored.get(0).content());
        assertEquals(user.turnReminder(), restored.get(0).turnReminder());
        assertEquals(assistant.responseItems(), restored.get(1).responseItems());
        assertEquals("已完成", restored.get(1).content());
    }

    @Test void responseRoundTripDoesNotDiscardResponsesContinuationState() throws Exception {
        var item = new ObjectMapper().readTree("{\"type\":\"reasoning\",\"encrypted_content\":\"synthetic-state\"}");
        var response = new LlmClient.ChatResponse("assistant", "继续", null, List.of(), 10, 2, 0,
                "fixture-model", true, List.of(item));
        var restored = RelayWireConversions.fromWireResponse(RelayWireConversions.toWireResponse(response));
        assertEquals(response, restored);
    }
}
