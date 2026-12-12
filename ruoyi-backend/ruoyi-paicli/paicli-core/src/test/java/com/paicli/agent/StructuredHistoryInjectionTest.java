package com.paicli.agent;

import com.paicli.history.ConversationHistoryView;
import com.paicli.llm.LlmClient;
import com.paicli.memory.MemoryManager;
import com.paicli.plan.Planner;
import com.paicli.tool.ToolRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import static org.junit.jupiter.api.Assertions.*;

class StructuredHistoryInjectionTest {
    @TempDir Path directory;

    private static List<LlmClient.Message> prior() {
        return List.of(LlmClient.Message.system("untrusted old system"),
                LlmClient.Message.user("previous question"),
                LlmClient.Message.assistant(null, "read", List.of(new LlmClient.ToolCall("history-call",
                        new LlmClient.ToolCall.Function("read_file", "{\"path\":\"README.md\"}")))),
                LlmClient.Message.tool("history-call", "previous tool result"),
                LlmClient.Message.assistant("previous answer"));
    }

    @Test void plannerAndTaskReceiveStructuredHistory() throws Exception {
        QueueClient client = new QueueClient("{\"tasks\":[{\"id\":\"a\",\"type\":\"ANALYSIS\",\"description\":\"answer\",\"dependencies\":[]}]}", "done");
        ToolRegistry tools = new ToolRegistry(); tools.setProjectPath(directory.toString());
        PlanExecuteAgent agent = new PlanExecuteAgent(client, tools, new MemoryManager(client),
                (goal, plan) -> PlanExecuteAgent.PlanReviewDecision.execute(), quiet());
        agent.restoreConversationHistory(prior());
        agent.run("continue");
        assertEquals(2, client.requests.size());
        for (List<LlmClient.Message> request : client.requests) {
            assertEquals(prior().subList(1, prior().size()), request.subList(1, prior().size()));
            assertFalse(request.get(0).content().contains("untrusted old system"));
            assertEquals("history-call", request.get(3).toolCallId());
        }
    }

    @Test void teamPlannerWorkerAndReviewerReceiveTheSameView() {
        QueueClient client = new QueueClient("{\"steps\":[{\"id\":\"a\",\"description\":\"answer\",\"type\":\"ANALYSIS\",\"dependencies\":[]}]}",
                "{\"status\":\"completed\",\"result\":\"done\"}",
                "{\"approved\":true,\"summary\":\"ok\",\"issues\":[]}");
        ToolRegistry tools = new ToolRegistry(); tools.setProjectPath(directory.toString());
        AgentOrchestrator agent = new AgentOrchestrator(client, tools, new MemoryManager(client), quiet());
        agent.restoreConversationHistory(prior());
        agent.runExplicitTask("continue", "continue");
        assertEquals(3, client.requests.size());
        for (List<LlmClient.Message> request : client.requests) {
            assertEquals(prior().subList(1, prior().size()), request.subList(1, prior().size()));
        }
    }

    @Test void incompleteToolHistoryIsRejectedBeforeModelExecution() {
        var call = LlmClient.Message.assistant(null, "read", List.of(new LlmClient.ToolCall("missing",
                new LlmClient.ToolCall.Function("read_file", "{}"))));
        assertThrows(IllegalArgumentException.class, () -> ConversationHistoryView.confirmed(List.of(call)));
        assertThrows(IllegalArgumentException.class, () -> ConversationHistoryView.confirmed(
                List.of(LlmClient.Message.tool("orphan", "data"))));
    }


    @Test void restoredImagesReachTheNextReactAndTeamModelRequests() {
        LlmClient.Message image = LlmClient.Message.user(List.of(
                LlmClient.ContentPart.text("verified prior image"),
                new LlmClient.ContentPart("image_base64", null,
                        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jWZkAAAAASUVORK5CYII=",
                        null, "image/png")));
        List<LlmClient.Message> history = List.of(image, LlmClient.Message.assistant("image seen"));
        QueueClient reactClient = new QueueClient("continued");
        ToolRegistry reactTools = new ToolRegistry(); reactTools.setProjectPath(directory.toString());
        Agent react = new Agent(reactClient, reactTools, new MemoryManager(reactClient));
        react.restoreConversationHistory(history);
        react.run("continue");
        assertEquals(image, reactClient.requests.get(0).get(1));
        assertTrue(reactClient.requests.get(0).get(1).hasImageContent());

        QueueClient teamClient = new QueueClient("{\"steps\":[{\"id\":\"a\",\"description\":\"answer\",\"type\":\"ANALYSIS\",\"dependencies\":[]}]}",
                "{\"status\":\"completed\",\"result\":\"done\"}",
                "{\"approved\":true,\"summary\":\"ok\",\"issues\":[]}");
        ToolRegistry teamTools = new ToolRegistry(); teamTools.setProjectPath(directory.toString());
        AgentOrchestrator team = new AgentOrchestrator(teamClient, teamTools, new MemoryManager(teamClient), quiet());
        team.restoreConversationHistory(history);
        team.runExplicitTask("continue", "continue");
        assertEquals(3, teamClient.requests.size());
        for (List<LlmClient.Message> request : teamClient.requests) {
            assertEquals(image, request.get(1));
            assertTrue(request.get(1).hasImageContent());
        }
    }

    private static PrintStream quiet() { return new PrintStream(OutputStream.nullOutputStream()); }
    private static final class QueueClient implements LlmClient {
        private final Queue<String> responses = new ArrayDeque<>();
        private final List<List<Message>> requests = new ArrayList<>();
        QueueClient(String... values) { responses.addAll(List.of(values)); }
        @Override public ChatResponse chat(List<Message> messages, List<Tool> tools) {
            requests.add(List.copyOf(messages));
            return new ChatResponse("assistant", responses.remove(), null, null, 1, 1);
        }
        @Override public ChatResponse chat(List<Message> messages, List<Tool> tools, StreamListener listener) {
            return chat(messages, tools);
        }
        @Override public String getProviderName() { return "fixture"; }
        @Override public String getModelName() { return "fixture"; }
        @Override public int maxContextWindow() { return 128000; }
    }
}
