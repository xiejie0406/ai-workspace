package com.paicli.cli;

import com.paicli.history.ConversationLedger;
import com.paicli.hitl.ApprovalRequest;
import com.paicli.hitl.ApprovalResult;
import com.paicli.hitl.HitlHandler;
import com.paicli.policy.AuditLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class LocalToolRegistryTest {
    @TempDir Path temporary;

    private Path project() throws Exception {
        return Files.createDirectories(temporary.resolve("project"));
    }

    private ConversationLedger ledger() throws Exception {
        return ConversationLedger.openStrict(temporary.resolve("history"), "test");
    }

    private LocalToolRegistry registry(ConversationLedger ledger, AuditLog audit,
                                       Function<ApprovalRequest, ApprovalResult> decision) throws Exception {
        return new LocalToolRegistry(project(), new Handler(decision), ledger, audit);
    }

    @Test void realWriteAndReadHaveIntentAndFullResultWithOneCallId() throws Exception {
        var ledger = ledger();
        var audit = AuditLog.strict(temporary.resolve("audit"));
        var registry = registry(ledger, audit, request -> ApprovalResult.approve());
        assertTrue(registry.executeToolOutput("write_file", "{\"path\":\"result.txt\",\"content\":\"中文内容\"}").successful());
        assertEquals("中文内容", Files.readString(project().resolve("result.txt")));
        assertTrue(registry.executeToolOutput("read_file", "{\"path\":\"result.txt\"}").text().contains("中文内容"));
        var entries = ledger.readAll();
        assertEquals(4, entries.size());
        assertEquals("local_tool_intent", entries.get(0).event());
        assertEquals("local_tool_result", entries.get(1).event());
        assertEquals(entries.get(0).metadata().get("callId"), entries.get(1).metadata().get("callId"));
        assertEquals(AuditLog.OUTCOME_PENDING, audit.readRecent(10).get(0).outcome());
    }

    @Test void userModifiedArgumentsAreTheRecordedAndExecutedArguments() throws Exception {
        var ledger = ledger();
        var registry = registry(ledger, AuditLog.strict(temporary.resolve("audit")),
                request -> ApprovalResult.modify("{\"path\":\"approved.txt\",\"content\":\"approved\"}"));
        assertTrue(registry.executeToolOutput("write_file", "{\"path\":\"original.txt\",\"content\":\"old\"}").successful());
        assertFalse(Files.exists(project().resolve("original.txt")));
        assertEquals("approved", Files.readString(project().resolve("approved.txt")));
        assertTrue(ledger.readAll().get(0).metadata().get("arguments").toString().contains("approved.txt"));
    }

    @Test void humanRejectionNeverRecordsAnExecutionIntentOrChangesFiles() throws Exception {
        var ledger = ledger();
        var registry = registry(ledger, AuditLog.strict(temporary.resolve("audit")), request -> ApprovalResult.reject("no"));
        assertFalse(registry.executeToolOutput("write_file", "{\"path\":\"no.txt\",\"content\":\"no\"}").successful());
        assertFalse(Files.exists(project().resolve("no.txt")));
        assertTrue(ledger.readAll().isEmpty());
    }

    @Test void oversizedUserModifiedArgumentsAreCheckedAgainBeforeExecution() throws Exception {
        var ledger = ledger();
        String huge = "{\"path\":\"huge.txt\",\"content\":\"" + "x".repeat(128_000) + "\"}";
        var registry = registry(ledger, AuditLog.strict(temporary.resolve("audit")), request -> ApprovalResult.modify(huge));
        assertFalse(registry.executeToolOutput("write_file", "{\"path\":\"small.txt\",\"content\":\"ok\"}").successful());
        assertFalse(Files.exists(project().resolve("huge.txt")));
        assertTrue(ledger.readAll().isEmpty());
    }

    @Test void failedPreExecutionAuditPreventsThisAndLaterWrites() throws Exception {
        var ledger = ledger();
        Path blocked = temporary.resolve("blocked-audit");
        Files.writeString(blocked, "not-directory");
        var registry = registry(ledger, AuditLog.strict(blocked), request -> ApprovalResult.approve());
        assertThrows(RuntimeException.class, () -> registry.executeToolOutput("write_file", "{\"path\":\"no.txt\",\"content\":\"no\"}"));
        assertThrows(RuntimeException.class, () -> registry.executeToolOutput("write_file", "{\"path\":\"later.txt\",\"content\":\"no\"}"));
        assertFalse(Files.exists(project().resolve("no.txt")));
        assertFalse(Files.exists(project().resolve("later.txt")));
    }

    @Test void resultIsPreservedBeforePostExecutionAuditFailureAndNextActionStops() throws Exception {
        var ledger = ledger();
        Path auditPath = temporary.resolve("audit");
        var registry = registry(ledger, AuditLog.strict(auditPath), request -> ApprovalResult.approve());
        registry.setWriteFileObserver((path, values) -> {
            try {
                java.util.List<Path> existing;
                try (var files = Files.list(auditPath)) { existing = files.toList(); }
                for (Path file : existing) Files.delete(file);
                Files.delete(auditPath);
                Files.writeString(auditPath, "now-blocked");
            } catch (Exception failure) { throw new IllegalStateException(failure); }
        });
        assertThrows(RuntimeException.class, () -> registry.executeToolOutput("write_file", "{\"path\":\"written.txt\",\"content\":\"already-written\"}"));
        assertEquals("already-written", Files.readString(project().resolve("written.txt")));
        assertEquals("local_tool_result", ledger.readAll().get(1).event());
        assertEquals(true, ledger.readAll().get(1).metadata().get("successful"));
        assertThrows(RuntimeException.class, () -> registry.executeToolOutput("write_file", "{\"path\":\"later.txt\",\"content\":\"no\"}"));
        assertFalse(Files.exists(project().resolve("later.txt")));
    }

    @Test void unintegratedToolsAreHiddenAndRejectedAtExecutionBoundary() throws Exception {
        var registry = registry(ledger(), AuditLog.strict(temporary.resolve("audit")), request -> ApprovalResult.approve());
        assertEquals(Set.of("read_file", "list_dir", "glob_files", "grep_code", "write_file", "edit_file", "execute_command"),
                registry.getToolDefinitions().stream().map(tool -> tool.name()).collect(Collectors.toSet()));
        assertFalse(registry.executeToolOutput("create_project", "{\"name\":\"hidden\",\"type\":\"java\"}").successful());
        assertFalse(registry.executeToolOutput("mcp__hidden__write", "{}").successful());
        assertFalse(Files.exists(project().resolve("hidden")));
    }

    @Test void exceptionConvertedToFailureByTheToolCannotLoseIntentAndContinue() throws Exception {
        var ledger = ledger();
        var registry = registry(ledger, AuditLog.strict(temporary.resolve("audit")), request -> ApprovalResult.approve());
        var result = registry.executeToolOutput("write_file", "{\"path\":\"../escape.txt\",\"content\":\"no\"}");
        assertFalse(result.successful());
        assertEquals("local_tool_unconfirmed", ledger.readAll().get(1).event());
        assertFalse(Files.exists(temporary.resolve("escape.txt")));
        assertThrows(IllegalStateException.class, () -> registry.executeToolOutput("write_file",
                "{\"path\":\"later.txt\",\"content\":\"no\"}"));
        assertFalse(Files.exists(project().resolve("later.txt")));
    }

    @Test void failureReturnedInsideAWriteToolStopsLaterActions() throws Exception {
        var registry = registry(ledger(), AuditLog.strict(temporary.resolve("audit")), request -> ApprovalResult.approve());
        Files.createDirectory(project().resolve("directory"));
        assertFalse(registry.executeToolOutput("write_file", "{\"path\":\"directory\",\"content\":\"no\"}").successful());
        assertThrows(IllegalStateException.class, () -> registry.executeToolOutput("write_file",
                "{\"path\":\"later.txt\",\"content\":\"no\"}"));
        assertFalse(Files.exists(project().resolve("later.txt")));
    }

    @Test void auditAliasIntoProjectIsRejectedEvenWithAnUncreatedSuffix() throws Exception {
        Path alias = temporary.resolve("audit-alias");
        try { Files.createSymbolicLink(alias, project()); }
        catch (java.io.IOException | UnsupportedOperationException | SecurityException unavailable) {
            org.junit.jupiter.api.Assumptions.assumeTrue(false, "当前系统未提供创建符号链接的权限");
        }
        assertThrows(java.io.IOException.class, () -> registry(ledger(),
                AuditLog.strict(alias.resolve("new-audit")), request -> ApprovalResult.approve()));
        assertFalse(Files.exists(project().resolve("new-audit")));
    }

    @Test void localBoundaryRejectsBestEffortLedgerAndAudit() throws Exception {
        var legacy = ConversationLedger.open(temporary.resolve("legacy"), "legacy");
        assertThrows(IllegalStateException.class, () -> registry(legacy,
                AuditLog.strict(temporary.resolve("audit")), request -> ApprovalResult.approve()));
        assertThrows(IllegalStateException.class, () -> registry(ledger(),
                new AuditLog(temporary.resolve("audit")), request -> ApprovalResult.approve()));
    }

    @Test void toolsCannotBeGivenWriteAccessToTheirOwnExecutionEvidence() throws Exception {
        var inside = ConversationLedger.openStrict(project().resolve("history"), "inside");
        assertThrows(IllegalArgumentException.class, () -> registry(inside,
                AuditLog.strict(temporary.resolve("audit")), request -> ApprovalResult.approve()));
        assertThrows(IllegalArgumentException.class, () -> registry(ledger(),
                AuditLog.strict(project().resolve("audit")), request -> ApprovalResult.approve()));
    }

    @Test void directoryCannotBeChangedToIncludeExecutionEvidence() throws Exception {
        var registry = registry(ledger(), AuditLog.strict(temporary.resolve("audit")), request -> ApprovalResult.approve());
        assertThrows(RuntimeException.class, () -> registry.setProjectPath(temporary.toString()));
        assertEquals(project().toRealPath().toString(), registry.getProjectPath());
    }

    @Test void auditPathCannotNormalizeAwayParentTraversalBeforeFileAccess() throws Exception {
        Path unnormalized = temporary.resolve("nonexistent/../audit");
        assertThrows(java.io.IOException.class, () -> registry(ledger(),
                AuditLog.strict(unnormalized), request -> ApprovalResult.approve()));
        assertFalse(Files.exists(temporary.resolve("nonexistent")));
    }

    private static final class Handler implements HitlHandler {
        private final Function<ApprovalRequest, ApprovalResult> decision;
        Handler(Function<ApprovalRequest, ApprovalResult> decision) { this.decision = decision; }
        @Override public ApprovalResult requestApproval(ApprovalRequest request) { return decision.apply(request); }
        @Override public boolean isEnabled() { return true; }
        @Override public void setEnabled(boolean enabled) { }
    }
}
