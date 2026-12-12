package com.paicli.cli;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paicli.agent.Agent;
import com.paicli.history.ConversationLedger;
import com.paicli.hitl.HitlHandler;
import com.paicli.llm.LlmClient;
import com.paicli.memory.CentralMemoryStore;
import com.paicli.memory.LongTermMemory;
import com.paicli.memory.MemoryEntry;
import com.paicli.memory.MemoryManager;
import com.paicli.memory.MemoryWriteResult;
import com.paicli.policy.AuditLog;
import com.paicli.render.Renderer;
import com.paicli.runtime.CancellationContext;
import com.paicli.runtime.CancellationToken;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** 本地直接编码会话。目录租约和私有状态父链由外层运行装配持有；本类不启动外部扩展。 */
final class LocalCodingSession {
    private static final ObjectMapper JSON = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private static final int MAX_ENTRIES = 100_000;
    private final Path project;
    private final ConversationLedger ledger;
    private final LocalToolRegistry tools;
    private final Agent agent;
    private boolean ledgerAttached;
    private boolean stopped;
    private volatile Agent.RunOutcome lastOutcome = Agent.RunOutcome.NOT_RUN;

    LocalCodingSession(LlmClient client, Path project, ConversationLedger ledger,
                       AuditLog audit, Renderer renderer, HitlHandler handler) throws IOException {
        Objects.requireNonNull(client, "client");
        this.project = Objects.requireNonNull(project, "project").toRealPath();
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.tools = new LocalToolRegistry(this.project, Objects.requireNonNull(handler, "handler"),
                ledger, Objects.requireNonNull(audit, "audit"));
        List<ConversationLedger.Entry> existing = ledger.readAll();
        List<LlmClient.Message> restored = existing.isEmpty() ? List.of() : rebuild(this.project, existing);
        if (!existing.isEmpty() && !ledger.sessionId().equals(existing.get(0).sessionId())) {
            throw invalidHistory();
        }
        // 本切片没有持久记忆能力；复用原接口提供空只读存储，避免读取宿主默认记忆文件。
        MemoryManager memory = new MemoryManager(client, 0, client.maxContextWindow(),
                new LongTermMemory(new UnavailableMemoryStore()));
        memory.setAutoFactExtractionEnabled(false);
        this.agent = new Agent(client, tools, memory,
                new com.paicli.prompt.PromptAssembler(new com.paicli.prompt.PromptRepository(
                        null, this.project.resolve(".paicli/prompts"))));
        agent.setUserMessageFactory(LlmClient.Message::user);
        agent.setRenderer(Objects.requireNonNull(renderer, "renderer"));
        agent.setReturnFinalResponseWhenStreamed(true);
        if (!restored.isEmpty()) agent.restoreConversationHistory(restored);
        if (existing.isEmpty()) {
            ledger.appendEvent("session_start", "react", "local", "local_session",
                    Map.of("channel", "local", "projectPath", this.project.toString()));
        }
    }

    synchronized String run(String input) {
        if (input == null || input.isBlank()) throw new IllegalArgumentException("请输入编码要求");
        if (stopped) throw new IllegalStateException("本地会话已停止，请先核对记录再恢复");
        CancellationToken token = CancellationContext.startRun();
        lastOutcome = Agent.RunOutcome.RUNNING;
        try {
            tools.requireReadyForNextTurn();
            if (!ledgerAttached) {
                agent.setConversationLedger(ledger);
                ledgerAttached = true;
            }
            tools.startAutoReviewTurn();
            String result = agent.run(input);
            tools.requireReadyForNextTurn();
            lastOutcome = agent.getLastRunOutcome();
            if (lastOutcome == Agent.RunOutcome.COMPLETED) {
                try {
                    rebuild(project, ledger.readAll());
                } catch (IOException incomplete) {
                    throw new IllegalStateException("本地执行结果需核对，不能记为完成", incomplete);
                }
                ledger.appendEvent("view_checkpoint", "react", "local", "local_session",
                        Map.of("messages", List.copyOf(agent.getConversationHistory())));
            } else {
                stopped = true;
            }
            return result;
        } catch (RuntimeException failure) {
            stopped = true;
            lastOutcome = Agent.RunOutcome.FAILED;
            throw failure;
        } finally {
            CancellationContext.clear(token);
        }
    }

    Agent.RunOutcome getLastRunOutcome() {
        return lastOutcome;
    }

    /** 仅构建投递视图，不修改原账本；存在未确认文件／命令副作用时拒绝恢复。 */
    static List<LlmClient.Message> rebuild(Path project, List<ConversationLedger.Entry> entries) throws IOException {
        Objects.requireNonNull(entries, "entries");
        Path root = Objects.requireNonNull(project, "project").toRealPath();
        if (entries.isEmpty() || entries.size() > MAX_ENTRIES) throw invalidHistory();
        ConversationLedger.Entry start = entries.get(0);
        if (start == null || start.sessionId() == null || start.sessionId().isBlank()) throw invalidHistory();
        Map<String, Object> identity = start.metadata();
        if (!"session_start".equals(start.event()) || identity == null
                || !"local".equals(identity.get("channel"))
                || !(identity.get("projectPath") instanceof String path)) throw invalidHistory();
        try {
            if (!root.equals(Path.of(path).toRealPath())) throw invalidHistory();
        } catch (RuntimeException invalid) {
            throw invalidHistory();
        }
        List<LlmClient.Message> confirmed = new ArrayList<>();
        List<LlmClient.Message> pendingTurn = new ArrayList<>();
        Map<String, String> pendingTools = new HashMap<>();
        boolean inTurn = false;
        boolean pendingSideEffects = false;
        long previous = -1;
        for (int i = 0; i < entries.size(); i++) {
            ConversationLedger.Entry entry = entries.get(i);
            if (entry == null) throw invalidHistory();
            if (entry.schemaVersion() != 1 || !start.sessionId().equals(entry.sessionId())
                    || entry.sequence() != previous + 1 || i > 0 && "session_start".equals(entry.event())) {
                throw invalidHistory();
            }
            previous = entry.sequence();
            Map<String, Object> metadata = entry.metadata();
            if ("local_tool_unconfirmed".equals(entry.event())) throw unresolvedExecution();
            if ("local_tool_intent".equals(entry.event())) {
                String id = required(metadata, "callId");
                if (pendingTools.putIfAbsent(id, required(metadata, "tool")) != null) throw invalidHistory();
            } else if ("local_tool_result".equals(entry.event())) {
                String id = required(metadata, "callId");
                String tool = required(metadata, "tool");
                if (!tool.equals(pendingTools.remove(id))) throw invalidHistory();
                if (Set.of("write_file", "edit_file", "execute_command").contains(tool)) {
                    if (!Boolean.TRUE.equals(metadata.get("successful"))) throw unresolvedExecution();
                    pendingSideEffects = true;
                }
            } else if ("view_checkpoint".equals(entry.event())) {
                if (!pendingTools.isEmpty() || pendingSideEffects) throw unresolvedExecution();
                List<LlmClient.Message> messages = checkpoint(metadata);
                if (!complete(messages)) throw invalidHistory();
                confirmed = new ArrayList<>(messages);
                pendingTurn.clear();
                inTurn = false;
            } else if (entry.message() != null) {
                LlmClient.Message message = entry.message();
                if ("system".equals(message.role())) continue;
                if ("user".equals(message.role()) && "user_input".equals(entry.source())) {
                    if (!pendingTools.isEmpty() || pendingSideEffects) throw unresolvedExecution();
                    pendingTurn.clear();
                    inTurn = true;
                }
                if (!inTurn) continue;
                pendingTurn.add(message);
                if ("assistant".equals(message.role())
                        && (message.toolCalls() == null || message.toolCalls().isEmpty())
                        && complete(pendingTurn)) {
                    confirmed.addAll(pendingTurn);
                    pendingTurn.clear();
                    inTurn = false;
                    pendingSideEffects = false;
                }
            }
        }
        if (!pendingTools.isEmpty() || pendingSideEffects) throw unresolvedExecution();
        return List.copyOf(confirmed);
    }

    private static List<LlmClient.Message> checkpoint(Map<String, Object> metadata) throws IOException {
        if (metadata == null || !(metadata.get("messages") instanceof List<?> list)
                || list.isEmpty() || list.size() > MAX_ENTRIES) throw invalidHistory();
        try {
            List<LlmClient.Message> messages = JSON.convertValue(list, new TypeReference<>() { });
            return messages.stream().filter(message -> !"system".equals(message.role())).toList();
        } catch (IllegalArgumentException | NullPointerException malformed) {
            throw invalidHistory();
        }
    }

    private static boolean complete(List<LlmClient.Message> messages) {
        if (messages.isEmpty() || !"user".equals(messages.get(0).role())) return false;
        Set<String> pending = new HashSet<>();
        for (LlmClient.Message message : messages) {
            if (message == null || message.role() == null) return false;
            switch (message.role()) {
                case "user" -> { if (!pending.isEmpty()) return false; }
                case "assistant" -> {
                    if (!pending.isEmpty()) return false;
                    if (message.toolCalls() != null) for (LlmClient.ToolCall call : message.toolCalls()) {
                        if (!validToolCall(call) || !pending.add(call.id())) return false;
                    }
                }
                case "tool" -> { if (!pending.remove(message.toolCallId())) return false; }
                default -> { return false; }
            }
        }
        LlmClient.Message last = messages.get(messages.size() - 1);
        return pending.isEmpty() && "assistant".equals(last.role())
                && (last.toolCalls() == null || last.toolCalls().isEmpty());
    }

    private static boolean validToolCall(LlmClient.ToolCall call) {
        if (call == null || call.id() == null || call.id().isBlank() || call.function() == null
                || call.function().name() == null || call.function().name().isBlank()
                || call.function().arguments() == null) return false;
        try {
            var arguments = JSON.readTree(call.function().arguments());
            return arguments != null && arguments.isObject();
        } catch (IOException malformed) {
            return false;
        }
    }

    private static String required(Map<String, Object> values, String name) throws IOException {
        if (values == null || !(values.get(name) instanceof String value) || value.isBlank()) throw invalidHistory();
        return value;
    }

    private static IOException invalidHistory() {
        return new IOException("本地会话记录的身份、版本或结构不匹配，未恢复原记录");
    }

    private static IOException unresolvedExecution() {
        return new IOException("本地会话存在未确认的工具操作，请核对实际文件和执行记录；不会自动重跑");
    }

    private static final class UnavailableMemoryStore implements CentralMemoryStore {
        @Override public List<MemoryEntry> list() { return List.of(); }
        @Override public MemoryWriteResult write(MemoryEntry entry, String replaceId, boolean allowConflict, String projectKey) {
            throw new IllegalStateException("持久记忆尚未接入当前独立编码切片");
        }
        @Override public boolean proposeAutomatic(MemoryEntry entry) { return false; }
        @Override public Optional<MemoryEntry> verify(String id, Instant verifiedAt) { return Optional.empty(); }
        @Override public boolean delete(String id) { throw new IllegalStateException("持久记忆未启用"); }
        @Override public void clear() { throw new IllegalStateException("持久记忆未启用"); }
    }
}
