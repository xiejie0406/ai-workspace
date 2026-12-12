package com.paicli.cli;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.paicli.agent.Agent;
import com.paicli.history.ConversationLedger;
import com.paicli.hitl.ApprovalRequest;
import com.paicli.hitl.ApprovalResult;
import com.paicli.hitl.HitlHandler;
import com.paicli.llm.LlmClient;
import com.paicli.policy.AuditLog;
import com.paicli.prompt.PromptRepository;
import com.paicli.render.PlainRenderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Queue;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(20)
class LocalCodingSessionTest {
    @TempDir Path temporary;

    private Path project() throws IOException {
        return Files.createDirectories(temporary.resolve("project"));
    }

    private ConversationLedger ledger() throws IOException {
        return ConversationLedger.openStrict(temporary.resolve("state/history"), "local-test");
    }

    private LocalCodingSession session(ScriptedClient client, Path project, ConversationLedger ledger) throws IOException {
        return new LocalCodingSession(client, project, ledger, AuditLog.strict(temporary.resolve("state/audit")),
                new PlainRenderer(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8),
                        new BufferedReader(new StringReader(""))), new Approver());
    }

    @Test void twoRoundsUseRealToolsAndCheckpointCanRestoreWithoutReplayingWrites() throws Exception {
        Path project = project();
        var ledger = ledger();
        ScriptedClient client = new ScriptedClient(
                tool("write-1", "write_file", "{\"path\":\"result.txt\",\"content\":\"中文内容\"}"), answer("written"),
                tool("read-1", "read_file", "{\"path\":\"result.txt\"}"), answer("read"));
        LocalCodingSession session = session(client, project, ledger);
        assertEquals("written", session.run("请创建 result.txt 并写入中文内容"));
        assertEquals("中文内容", Files.readString(project.resolve("result.txt")));
        assertEquals("read", session.run("请读取刚才创建的 result.txt"));
        assertEquals(Agent.RunOutcome.COMPLETED, session.getLastRunOutcome());
        assertEquals(4, client.requests.size());
        assertTrue(client.requests.get(2).stream().anyMatch(m -> "tool".equals(m.role()) && "write-1".equals(m.toolCallId())));
        List<ConversationLedger.Entry> entries = ledger.readAll();
        assertEquals(2, entries.stream().filter(e -> "view_checkpoint".equals(e.event())).count());
        List<LlmClient.Message> rebuilt = LocalCodingSession.rebuild(project, entries);
        assertTrue(rebuilt.stream().anyMatch(m -> "read-1".equals(m.toolCallId()) && m.content().contains("中文内容")));
        byte[] beforeRestore = Files.readAllBytes(ledger.file());
        ScriptedClient nextClient = new ScriptedClient(answer("resumed"));
        LocalCodingSession resumed = session(nextClient, project, ledger);
        assertArrayEquals(beforeRestore, Files.readAllBytes(ledger.file()), "构造恢复不得重写原始记录");
        assertEquals("resumed", resumed.run("继续解释之前文件的内容"));
        assertTrue(nextClient.requests.get(0).stream().anyMatch(m -> "write-1".equals(m.toolCallId())));
        assertEquals(1, ledger.readAll().stream().filter(e -> "local_tool_intent".equals(e.event())
                && e.metadata().get("tool").equals("write_file")).count());
    }

    @Test void javaSourceIsReallyCompiledAndExecutedByTheTool() throws Exception {
        Path root = project();
        var ledger = ledger();
        boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
        Path javaHome = Path.of(System.getProperty("java.home"));
        Path javac = javaHome.resolve("bin").resolve(windows ? "javac.exe" : "javac");
        Path java = javaHome.resolve("bin").resolve(windows ? "java.exe" : "java");
        assertTrue(Files.isRegularFile(javac), "真实检查要求JDK javac");
        assertTrue(Files.isRegularFile(java));
        String source = "public class Hello { public static void main(String[] args) { System.out.print(\"CHECK_OK\"); } }";
        ObjectMapper json = new ObjectMapper();
        String write = json.writeValueAsString(Map.of("path", "Hello.java", "content", source));
        String command = shellQuote(javac) + " -encoding UTF-8 Hello.java && " + shellQuote(java) + " -cp . Hello";
        String execute = json.writeValueAsString(Map.of("command", command));
        ScriptedClient client = new ScriptedClient(tool("java-source", "write_file", write),
                tool("java-check", "execute_command", execute), answer("verified"));
        LocalCodingSession session = session(client, root, ledger);
        assertEquals("verified", session.run("生成固定Java程序，然后真实编译运行检查"));
        assertEquals(source, Files.readString(root.resolve("Hello.java")));
        assertTrue(Files.isRegularFile(root.resolve("Hello.class")));
        ConversationLedger.Entry result = ledger.readAll().stream().filter(e -> "local_tool_result".equals(e.event())
                && "execute_command".equals(e.metadata().get("tool"))).findFirst().orElseThrow();
        assertEquals(true, result.metadata().get("successful"));
        assertTrue(result.metadata().get("text").toString().contains("CHECK_OK"));
        assertEquals(Agent.RunOutcome.COMPLETED, session.getLastRunOutcome());
    }

    @Test void failedMutatingResultsCannotBeResumedBehindACompleteCheckpoint() throws Exception {
        Path root = project();
        var ledger = ledger();
        session(new ScriptedClient(answer("done")), root, ledger).run("说明项目");
        List<ConversationLedger.Entry> base = ledger.readAll();
        long next = base.get(base.size() - 1).sequence() + 1;
        for (String tool : List.of("write_file", "edit_file", "execute_command")) {
            List<ConversationLedger.Entry> entries = new ArrayList<>(base);
            entries.add(new ConversationLedger.Entry(1, ledger.sessionId(), next, 1,
                    "local_tool_intent", "react", "local", "tool_boundary", null,
                    Map.of("callId", "failed", "tool", tool, "arguments", "{}")));
            entries.add(new ConversationLedger.Entry(1, ledger.sessionId(), next + 1, 2,
                    "local_tool_result", "react", "local", "tool_boundary", null,
                    Map.of("callId", "failed", "tool", tool, "successful", false, "text", "partial failure")));
            // 即使存在后加的完整视图，也不能抹去失败副作用的核对要求。
            ConversationLedger.Entry checkpoint = base.get(base.size() - 1);
            entries.add(new ConversationLedger.Entry(1, ledger.sessionId(), next + 2, 3,
                    checkpoint.event(), checkpoint.mode(), checkpoint.actor(), checkpoint.source(),
                    checkpoint.message(), checkpoint.metadata()));
            assertThrows(IOException.class, () -> LocalCodingSession.rebuild(root, entries), tool);
        }
    }

    private static String shellQuote(Path path) {
        return "'" + path.toAbsolutePath().toString().replace('\\', '/').replace("'", "'\"'\"'") + "'";
    }

    @Test void otherProjectAndLegacyHistoryAreRejectedWithoutChangingSource() throws Exception {
        var ledger = ledger();
        session(new ScriptedClient(answer("ok")), project(), ledger).run("说明项目目录");
        byte[] original = Files.readAllBytes(ledger.file());
        Path other = Files.createDirectories(temporary.resolve("other"));
        assertThrows(IOException.class, () -> session(new ScriptedClient(), other, ledger));
        assertArrayEquals(original, Files.readAllBytes(ledger.file()));
        var legacy = ConversationLedger.openStrict(temporary.resolve("legacy"), "legacy");
        legacy.appendMessage("react", "agent", "user_input", LlmClient.Message.user("old"));
        byte[] old = Files.readAllBytes(legacy.file());
        assertThrows(IOException.class, () -> session(new ScriptedClient(), project(), legacy));
        assertArrayEquals(old, Files.readAllBytes(legacy.file()));
    }

    @Test void incompleteModelTailIsExcludedButRawLedgerIsUntouched() throws Exception {
        Path root = project();
        var ledger = ledger();
        session(new ScriptedClient(answer("complete")), root, ledger).run("解释代码结构");
        List<LlmClient.Message> completed = LocalCodingSession.rebuild(root, ledger.readAll());
        ledger.appendMessage("react", "agent", "user_input", LlmClient.Message.user("unfinished"));
        ledger.appendMessage("react", "agent", "llm_response", LlmClient.Message.assistant(null, null,
                List.of(new LlmClient.ToolCall("not-executed", new LlmClient.ToolCall.Function("read_file", "{}")))));
        byte[] before = Files.readAllBytes(ledger.file());
        assertEquals(completed, LocalCodingSession.rebuild(root, ledger.readAll()));
        assertArrayEquals(before, Files.readAllBytes(ledger.file()));
    }

    @Test void completeRawTurnBeforeCheckpointCanBeRecoveredWithToolIds() throws Exception {
        Path root = project();
        var ledger = ledger();
        session(new ScriptedClient(tool("w", "write_file", "{\"path\":\"a.txt\",\"content\":\"a\"}"),
                answer("finished")), root, ledger).run("请生成a.txt");
        List<ConversationLedger.Entry> full = ledger.readAll();
        List<ConversationLedger.Entry> withoutCheckpoint = full.subList(0, full.size() - 1);
        List<LlmClient.Message> rebuilt = LocalCodingSession.rebuild(root, withoutCheckpoint);
        assertEquals("finished", rebuilt.get(rebuilt.size() - 1).content());
        assertTrue(rebuilt.stream().anyMatch(m -> "w".equals(m.toolCallId())));
    }

    @Test void unmatchedToolIntentPreventsRestoreEvenWhenThereIsAnEarlierCheckpoint() throws Exception {
        Path root = project();
        var ledger = ledger();
        session(new ScriptedClient(answer("done")), root, ledger).run("解释目录");
        ledger.appendEvent("local_tool_intent", "react", "local", "tool_boundary",
                Map.of("callId", "uncertain", "tool", "write_file", "arguments", "{}"));
        byte[] before = Files.readAllBytes(ledger.file());
        assertThrows(IOException.class, () -> LocalCodingSession.rebuild(root, ledger.readAll()));
        assertThrows(IOException.class, () -> session(new ScriptedClient(), root, ledger));
        assertArrayEquals(before, Files.readAllBytes(ledger.file()));
    }

    @Test void unconfirmedToolCannotBeTurnedIntoCompletedByTheModel() throws Exception {
        Path root = project();
        var ledger = ledger();
        ScriptedClient client = new ScriptedClient(
                tool("escape", "write_file", "{\"path\":\"../escape.txt\",\"content\":\"no\"}"), answer("all done"));
        LocalCodingSession session = session(client, root, ledger);
        assertThrows(IllegalStateException.class, () -> session.run("请处理给定文件"));
        assertEquals(Agent.RunOutcome.FAILED, session.getLastRunOutcome());
        assertFalse(Files.exists(temporary.resolve("escape.txt")));
        assertTrue(ledger.readAll().stream().anyMatch(e -> "local_tool_unconfirmed".equals(e.event())));
        assertFalse(ledger.readAll().stream().anyMatch(e -> "view_checkpoint".equals(e.event())));
        int calls = client.requests.size();
        assertThrows(IllegalStateException.class, () -> session.run("再试一次"));
        assertEquals(calls, client.requests.size());
    }

    @Test void failedLedgerWriteNeverReturnsCompletedOrCallsTheModel() throws Exception {
        var ledger = ledger();
        ScriptedClient client = new ScriptedClient(answer("should not run"));
        LocalCodingSession session = session(client, project(), ledger);
        Files.delete(ledger.file());
        Files.createDirectory(ledger.file());
        assertThrows(RuntimeException.class, () -> session.run("解释代码"));
        assertEquals(Agent.RunOutcome.FAILED, session.getLastRunOutcome());
        assertTrue(client.requests.isEmpty());
    }

    @Test void sequenceGapsAndNonzeroStartAreRejected() throws Exception {
        Path root = project();
        var ledger = ledger();
        session(new ScriptedClient(answer("done")), root, ledger).run("说明项目");
        List<ConversationLedger.Entry> valid = ledger.readAll();
        List<ConversationLedger.Entry> missing = new ArrayList<>(valid);
        missing.remove(1);
        assertThrows(IOException.class, () -> LocalCodingSession.rebuild(root, missing));
        List<ConversationLedger.Entry> shifted = valid.stream()
                .map(e -> copyWithSequence(e, e.sequence() + 1)).toList();
        assertThrows(IOException.class, () -> LocalCodingSession.rebuild(root, shifted));
    }

    @Test void successfulWriteWithoutFinalAnswerCannotBeDiscardedOrHiddenByCheckpoint() throws Exception {
        Path root = project();
        var ledger = ledger();
        session(new ScriptedClient(tool("write-tail", "write_file",
                "{\"path\":\"tail.txt\",\"content\":\"already changed\"}"), answer("done")), root, ledger)
                .run("创建固定文件并报告结果");
        assertEquals("already changed", Files.readString(root.resolve("tail.txt")));
        List<ConversationLedger.Entry> full = ledger.readAll();
        int lastAssistant = -1;
        for (int i = 0; i < full.size(); i++) {
            LlmClient.Message message = full.get(i).message();
            if (message != null && "assistant".equals(message.role())
                    && (message.toolCalls() == null || message.toolCalls().isEmpty())) lastAssistant = i;
        }
        assertTrue(lastAssistant > 0);
        List<ConversationLedger.Entry> crashed = new ArrayList<>(full.subList(0, lastAssistant));
        IOException pending = assertThrows(IOException.class, () -> LocalCodingSession.rebuild(root, crashed));
        assertTrue(pending.getMessage().contains("未确认"));
        ConversationLedger.Entry checkpoint = full.get(full.size() - 1);
        crashed.add(copyWithSequence(checkpoint, crashed.get(crashed.size() - 1).sequence() + 1));
        IOException concealed = assertThrows(IOException.class, () -> LocalCodingSession.rebuild(root, crashed));
        assertTrue(concealed.getMessage().contains("未确认"));
    }

    @Test void malformedToolFunctionsDoNotBecomeCompletedRawTurnsOrCheckpoints() throws Exception {
        Path root = project();
        var ledger = ledger();
        session(new ScriptedClient(answer("earlier")), root, ledger).run("说明项目");
        List<ConversationLedger.Entry> base = ledger.readAll();
        List<LlmClient.Message> confirmed = LocalCodingSession.rebuild(root, base);
        List<LlmClient.ToolCall> invalidCalls = List.of(
                new LlmClient.ToolCall("bad", null),
                new LlmClient.ToolCall("bad", new LlmClient.ToolCall.Function(" ", "{}")),
                new LlmClient.ToolCall("bad", new LlmClient.ToolCall.Function("read_file", null)),
                new LlmClient.ToolCall("bad", new LlmClient.ToolCall.Function("read_file", "not-json")),
                new LlmClient.ToolCall("bad", new LlmClient.ToolCall.Function("read_file", "{} trailing")));
        for (LlmClient.ToolCall call : invalidCalls) {
            List<LlmClient.Message> tail = List.of(LlmClient.Message.user("next"),
                    LlmClient.Message.assistant(null, null, List.of(call)),
                    LlmClient.Message.tool("bad", "result"), LlmClient.Message.assistant("fake complete"));
            List<ConversationLedger.Entry> raw = new ArrayList<>(base);
            long next = base.get(base.size() - 1).sequence() + 1;
            for (int i = 0; i < tail.size(); i++) {
                raw.add(new ConversationLedger.Entry(1, ledger.sessionId(), next++, 1,
                        "message", "react", "agent", i == 0 ? "user_input" : "llm_response", tail.get(i), Map.of()));
            }
            assertEquals(confirmed, LocalCodingSession.rebuild(root, raw));
            raw.add(new ConversationLedger.Entry(1, ledger.sessionId(), next, 1,
                    "view_checkpoint", "react", "local", "local_session", null, Map.of("messages", tail)));
            assertThrows(IOException.class, () -> LocalCodingSession.rebuild(root, raw));
        }
    }

    @Test void localProjectPromptIsIndependentFromBoundCenterPrompt() throws Exception {
        Path root = project();
        Path personality = root.resolve(".paicli/prompts/personalities/calm.md");
        Files.createDirectories(personality.getParent());
        Files.writeString(personality, "LOCAL_PROJECT_MARKER");
        ScriptedClient client = new ScriptedClient(answer("done"));
        PromptRepository center = PromptRepository.central(
                Map.of("personalities/calm.md", "CENTER_SCOPE_MARKER"), Map.of());
        try (var bound = PromptRepository.bindCentral(center)) {
            session(client, root, ledger()).run("说明项目");
        }
        String system = client.requests.get(0).get(0).content();
        assertTrue(system.contains("LOCAL_PROJECT_MARKER"));
        assertFalse(system.contains("CENTER_SCOPE_MARKER"));
    }

    private static ConversationLedger.Entry copyWithSequence(ConversationLedger.Entry entry, long sequence) {
        return new ConversationLedger.Entry(entry.schemaVersion(), entry.sessionId(), sequence, entry.timestamp(),
                entry.event(), entry.mode(), entry.actor(), entry.source(), entry.message(), entry.metadata());
    }

    private static LlmClient.ChatResponse tool(String id, String name, String arguments) {
        return new LlmClient.ChatResponse("assistant", null,
                List.of(new LlmClient.ToolCall(id, new LlmClient.ToolCall.Function(name, arguments))), 10, 5);
    }

    private static LlmClient.ChatResponse answer(String text) {
        return new LlmClient.ChatResponse("assistant", text, null, 10, 5);
    }

    private static final class ScriptedClient implements LlmClient {
        private final Queue<ChatResponse> responses = new ArrayDeque<>();
        private final List<List<Message>> requests = new ArrayList<>();
        ScriptedClient(ChatResponse... responses) { this.responses.addAll(List.of(responses)); }
        @Override public ChatResponse chat(List<Message> messages, List<Tool> tools) throws IOException {
            requests.add(List.copyOf(messages));
            ChatResponse response = responses.poll();
            if (response == null) throw new IOException("test responses exhausted");
            return response;
        }
        @Override public ChatResponse chat(List<Message> messages, List<Tool> tools, StreamListener listener) throws IOException {
            return chat(messages, tools);
        }
        @Override public String getModelName() { return "local-fixture"; }
        @Override public String getProviderName() { return "fixture"; }
    }

    private static final class Approver implements HitlHandler {
        @Override public ApprovalResult requestApproval(ApprovalRequest request) { return ApprovalResult.approve(); }
        @Override public boolean isEnabled() { return true; }
        @Override public void setEnabled(boolean enabled) { }
    }
}
