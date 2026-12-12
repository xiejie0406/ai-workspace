package com.paicli.wechat;

import com.paicli.agent.Agent;
import com.paicli.config.PaiCliConfig;
import com.paicli.history.ConversationLedger;
import com.paicli.llm.LlmClient;
import com.paicli.llm.LlmClientFactory;
import com.paicli.runtime.CancellationContext;
import com.paicli.runtime.CancellationToken;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@Timeout(10)
class WechatAgentSessionTest {
    @Test
    void consecutiveTurnsBindTheirOwnTokenWithoutChangingTheSubmittersContext() throws Exception {
        List<CancellationToken> seen = new CopyOnWriteArrayList<>();
        PaiCliConfig config = mock(PaiCliConfig.class);
        LlmClient client = mock(LlmClient.class);
        try (MockedStatic<PaiCliConfig> configs = mockStatic(PaiCliConfig.class);
             MockedStatic<LlmClientFactory> clients = mockStatic(LlmClientFactory.class);
             MockedStatic<ConversationLedger> ledgers = mockStatic(ConversationLedger.class);
             MockedConstruction<WechatToolRegistry> tools = mockConstruction(WechatToolRegistry.class);
             MockedConstruction<Agent> agents = mockConstruction(Agent.class, (agent, context) ->
                     when(agent.run(anyString())).thenAnswer(call -> {
                         CancellationToken token = CancellationContext.current();
                         assertNotNull(token);
                         assertFalse(token.isCancelled());
                         seen.add(token);
                         return call.getArgument(0);
                     }))) {
            configs.when(PaiCliConfig::load).thenReturn(config);
            clients.when(() -> LlmClientFactory.createFromConfig(config)).thenReturn(client);
            ledgers.when(() -> ConversationLedger.openDefault(any())).thenReturn(null);
            WechatAccount account = new WechatAccount("", "test", "", "", ".", "", "");
            CancellationToken caller = CancellationContext.startRun();
            try (WechatAgentSession session = new WechatAgentSession(account, text -> fail("unexpected external send"))) {
                assertEquals("first", session.submit("first").get(5, TimeUnit.SECONDS));
                assertSame(caller, CancellationContext.current());
                assertEquals("first", session.awaitCurrent());
                seen.get(0).cancel();
                assertEquals("second", session.submit("second").get(5, TimeUnit.SECONDS));
                assertEquals("second", session.awaitCurrent());
                assertEquals(2, seen.size());
                assertNotSame(seen.get(0), seen.get(1));
                assertSame(caller, CancellationContext.current());
                assertFalse(caller.isCancelled());
            } finally {
                CancellationContext.clear(caller);
            }
        }
    }
}
