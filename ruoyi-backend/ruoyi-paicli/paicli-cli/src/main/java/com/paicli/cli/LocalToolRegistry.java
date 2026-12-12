package com.paicli.cli;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paicli.history.ConversationLedger;
import com.paicli.hitl.HitlHandler;
import com.paicli.hitl.HitlToolRegistry;
import com.paicli.llm.LlmClient;
import com.paicli.policy.AuditLog;
import com.paicli.policy.PolicyException;
import com.paicli.policy.PathGuard;
import com.paicli.tool.ToolOutput;

import java.nio.file.Path;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** 独立模式第一条编码链的执行边界；尚未接入的扩展既不展示也不允许直接调用。 */
final class LocalToolRegistry extends HitlToolRegistry {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Set<String> ENABLED = Set.of("read_file", "list_dir", "glob_files",
            "grep_code", "write_file", "edit_file", "execute_command");
    private final ConversationLedger ledger;
    private final Path boundRoot;
    private final Path auditRoot;
    private final Object executionLock = new Object();
    private String currentCall;
    private boolean resultRecorded;
    private volatile boolean failed;

    LocalToolRegistry(Path project, HitlHandler handler, ConversationLedger ledger, AuditLog audit) throws IOException {
        super(handler, audit);
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        Path root = project.toRealPath();
        ledger.requireStrictWrites();
        audit.requireStrictWrites();
        Path actualAudit = actualPath(audit.getAuditDir());
        if (ledger.file() == null || actualPath(ledger.file()).startsWith(root)
                || actualAudit.startsWith(root)) {
            throw new IllegalArgumentException("执行账本和审计必须位于项目工具不可写的独立目录");
        }
        super.setProjectPath(root.toString());
        boundRoot = root;
        auditRoot = actualAudit;
    }

    @Override
    public void setProjectPath(String projectPath) {
        if (boundRoot == null || !boundRoot.equals(new PathGuard(projectPath).getRootPath())) {
            throw new PolicyException("本地执行期间不能更换已绑定目录，请另开会话");
        }
    }

    @Override
    public List<LlmClient.Tool> getToolDefinitions() {
        return super.getToolDefinitions().stream().filter(tool -> ENABLED.contains(tool.name())).toList();
    }

    @Override
    public ToolOutput executeToolOutput(String name, String argumentsJson) {
        synchronized (executionLock) {
            requireHealthy();
            if (!ENABLED.contains(name)) return ToolOutput.failure("该工具尚未接入独立模式编码链");
            if (argumentsJson == null || argumentsJson.length() > 128_000) {
                return ToolOutput.failure("工具参数为空或超过独立模式限制");
            }
            try {
                resultRecorded = false;
                ToolOutput result = super.executeToolOutput(name, argumentsJson);
                if (currentCall != null && !resultRecorded) {
                    // 父工具可能把执行异常转换为普通失败返回。没有执行结果回执时不能继续猜测。
                    failed = true;
                    ledger.appendEvent("local_tool_unconfirmed", "react", "local", "tool_boundary",
                            Map.of("callId", currentCall, "tool", name, "text", result.text()));
                    return ToolOutput.failure("本次工具未取得完整执行回执，已停止后续动作；" + result.text());
                }
                if (!result.successful() && Set.of("write_file", "edit_file", "execute_command").contains(name)
                        && currentCall != null) {
                    failed = true;
                    return ToolOutput.failure("写入或命令未成功，需核对已发生的影响后再继续；" + result.text());
                }
                return result;
            } catch (RuntimeException failure) {
                failed = true;
                throw failure;
            } finally {
                currentCall = null;
            }
        }
    }

    @Override
    protected void beforeToolExecution(String name, String argumentsJson) {
        requireHealthy();
        if (!ENABLED.contains(name)) throw new PolicyException("该工具未接入独立模式");
        if (argumentsJson == null || argumentsJson.length() > 128_000) {
            throw new PolicyException("最终工具参数为空或超过独立模式限制");
        }
        try {
            if (!JSON.readTree(argumentsJson).isObject()) throw new PolicyException("最终工具参数必须是JSON对象");
        } catch (IOException invalid) {
            throw new PolicyException("最终工具参数不是有效JSON");
        }
        if (!getHitlHandler().isConfirmationActive()) {
            throw new PolicyException("独立执行需要有效的操作确认策略");
        }
        currentCall = UUID.randomUUID().toString();
        // 这里收到的是批准后的最终参数，不是可能已被用户修改的原提议。
        ledger.appendEvent("local_tool_intent", "react", "local", "tool_boundary",
                Map.of("callId", currentCall, "tool", name, "arguments", argumentsJson));
        getAuditLog().recordBeforeExecution(name, argumentsJson);
    }

    @Override
    protected void afterToolExecution(String name, String argumentsJson, ToolOutput output) {
        // 即使后续审计失败，也先保存实际工具结果；不得以失败响应触发工具重放。
        ledger.appendEvent("local_tool_result", "react", "local", "tool_boundary",
                Map.of("callId", currentCall, "tool", name, "arguments", argumentsJson,
                        "successful", output.successful(), "text", output.text()));
        resultRecorded = true;
    }

    private void requireHealthy() {
        if (failed) throw new IllegalStateException("本地执行记录发生异常，必须停止当前执行并核对结果");
        ledger.requireWritable();
        getAuditLog().requireWritable();
        try {
            if (!actualPath(getAuditLog().getAuditDir()).equals(auditRoot)
                    || actualPath(ledger.file()).startsWith(boundRoot)) {
                failed = true;
                throw new IllegalStateException("执行记录路径发生变化，已停止本地执行");
            }
        } catch (IOException invalid) {
            failed = true;
            throw new IllegalStateException("无法核对执行记录路径，已停止本地执行");
        }
    }

    /** 复用真实祖先解析，未创建后缀也不能经符号链接进入项目目录。 */
    private static Path actualPath(Path requested) throws IOException {
        Path absolute = requested.toAbsolutePath();
        Path normalized = absolute.normalize();
        if (!absolute.equals(normalized)) throw new IOException("执行记录路径不能包含折叠路径段");
        Path existing = normalized;
        while (!Files.exists(existing, LinkOption.NOFOLLOW_LINKS)) {
            if (!Files.notExists(existing, LinkOption.NOFOLLOW_LINKS) || existing.getParent() == null) {
                throw new IOException("无法核对记录路径");
            }
            existing = existing.getParent();
        }
        Path actual = existing.toRealPath().resolve(existing.relativize(normalized)).normalize();
        if (!actual.equals(normalized)) throw new IOException("记录路径包含别名或重解析跳转");
        return actual;
    }

    void requireReadyForNextTurn() {
        synchronized (executionLock) {
            requireHealthy();
        }
    }
}
