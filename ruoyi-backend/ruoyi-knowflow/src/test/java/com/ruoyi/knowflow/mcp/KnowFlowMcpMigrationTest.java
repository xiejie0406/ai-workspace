package com.ruoyi.knowflow.mcp;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KnowFlowMcpMigrationTest {
    @TempDir Path directory;

    @Test void disabledProviderDoesNotReadConfigOrStartProcess() {
        try (var provider = new KnowFlowMcpProvider(false, "", "missing-file.json", "")) {
            assertEquals(0, provider.getToolCallbacks().length);
        }
    }

    @Test void stdioRetainsArgumentsAndResolvesOnlyEnvironmentReferences() throws Exception {
        Path config = directory.resolve("mcp.json");
        Files.writeString(config, """
            {"mcpServers":{"maps":{"command":"approved-command","args":["--stdio"],"env":{"API_KEY":"${KNOWFLOW_MAPS_KEY}"}}}}
            """);
        var result = KnowFlowMcpProvider.parseStdio(config, Set.of("approved-command"), name -> "test-only-value");
        assertEquals(1, result.size());
        assertEquals("--stdio", result.get(0).getArgs().get(0));
        assertEquals("test-only-value", result.get(0).getEnv().get("API_KEY"));
        assertThrows(SecurityException.class, () -> KnowFlowMcpProvider.parseStdio(config, Set.of("other-command"), name -> "test"));
        assertThrows(IllegalStateException.class, () -> KnowFlowMcpProvider.parseStdio(config, Set.of("approved-command"), name -> null));
    }

    @Test void plainCredentialIsRejectedWithoutStartingServer() throws Exception {
        Path config = directory.resolve("mcp.json");
        Files.writeString(config, """
            {"mcpServers":{"maps":{"command":"approved-command","env":{"API_KEY":"literal-test-value"}}}}
            """);
        assertThrows(IllegalArgumentException.class, () -> KnowFlowMcpProvider.parseStdio(config, Set.of("approved-command"), name -> "ignored"));
    }

    @Test void childProcessEnvironmentDoesNotInheritPlatformSecrets() {
        var environment = KnowFlowMcpProvider.isolatedProcessBuilder().environment();
        assertTrue(environment.keySet().stream().allMatch(key -> Set.of("PATH", "PATHEXT", "SYSTEMROOT", "WINDIR", "COMSPEC", "TEMP", "TMP", "HOME", "USERPROFILE", "APPDATA", "LOCALAPPDATA", "HOMEDRIVE", "HOMEPATH", "LANG", "LC_ALL").contains(key.toUpperCase(java.util.Locale.ROOT))));
        assertFalse(environment.containsKey("KNOWFLOW_AI_API_KEY"));
        assertFalse(environment.containsKey("KNOWFLOW_POSTGRES_PASSWORD"));
    }
}
