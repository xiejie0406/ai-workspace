package com.paicli.cli;

import com.paicli.runtime.RuntimeLaunchRequest;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RuntimeLauncherTest {
    private final List<String> calls = new ArrayList<>();
    private final ByteArrayOutputStream output = new ByteArrayOutputStream();

    private int launch(Map<String, String> env, String... args) {
        PrintStream out = new PrintStream(output, true, StandardCharsets.UTF_8);
        return RuntimeLauncher.run(args, env,
                rest -> { calls.add("center:" + String.join("|", rest)); return 7; },
                rest -> { calls.add("local:" + String.join("|", rest)); return 8; }, out, out);
    }

    @Test void missingModeNeverReadsCredentialsOrStartsEitherRuntime() {
        assertEquals(0, launch(Map.of("PAICLI_CENTER_URL", "https://example.invalid",
                "PAICLI_USER_TOKEN", "private-token")));
        assertTrue(calls.isEmpty());
        assertFalse(output.toString(StandardCharsets.UTF_8).contains("private-token"));
    }

    @Test void legacyCommandRequiresExplicitMode() {
        assertEquals(2, launch(Map.of(), "runner", "--once"));
        assertTrue(calls.isEmpty());
    }

    @Test void centerFailureNeverFallsBackToLocal() {
        assertEquals(7, launch(Map.of(), "--runtime", "center", "--prompt", "测试"));
        assertEquals(List.of("center:--prompt|测试"), calls);
    }

    @Test void localDispatchDoesNotUseCenterCredentials() {
        assertEquals(8, launch(Map.of("PAICLI_USER_TOKEN", "private-token"),
                "--runtime=local", "--help"));
        assertEquals(List.of("local:--help"), calls);
    }

    @Test void conflictingOrMisplacedModeStartsNothing() {
        assertEquals(2, launch(Map.of(), "--runtime", "center", "--runtime=local"));
        assertEquals(2, launch(Map.of(), "runner", "--runtime", "local"));
        assertTrue(calls.isEmpty());
    }

    @Test void literalRuntimeTextInPromptOrCommandIsNotAnotherMode() {
        assertEquals(7, launch(Map.of(), "--runtime", "center", "--prompt", "--runtime=local"));
        assertEquals(7, launch(Map.of(), "--runtime=center", "--command", "--runtime"));
        assertEquals(List.of("center:--prompt|--runtime=local", "center:--command|--runtime"), calls);
        assertEquals(2, launch(Map.of(), "--runtime", "center", "--prompt", "text", "--runtime=local"));
        assertEquals(2, calls.size());
    }

    @Test void badModeDoesNotEchoUntrustedSecret() {
        assertEquals(2, launch(Map.of(), "--runtime", "sensitive-key"));
        assertFalse(output.toString(StandardCharsets.UTF_8).contains("sensitive-key"));
        assertEquals(2, launch(Map.of(), "--runtime"));
        assertEquals(2, launch(Map.of(), "--runtime", "center", null));
        assertTrue(calls.isEmpty());
    }

    @Test void hostedRuntimeCannotChooseLocal() {
        assertEquals(2, launch(Map.of("PAICLI_WEB_TERMINAL", "true"), "--runtime", "local"));
        assertEquals(2, launch(Map.of("PAICLI_TERMINAL_CAPABILITY_FILE", "private.json"),
                "--runtime=local"));
        assertTrue(calls.isEmpty());
    }

    @Test void fixedHostedEntryPreservesLegacyCenterArgsAndRejectsDowngrade() {
        var legacy = RuntimeLaunchRequest.hosted(new String[]{"--session", "1"});
        assertEquals(RuntimeLaunchRequest.Mode.CENTER, legacy.mode());
        assertArrayEquals(new String[]{"--session", "1"}, legacy.arguments());
        assertArrayEquals(new String[]{"--session", "1"},
                RuntimeLaunchRequest.hosted(new String[]{"--runtime", "center", "--session", "1"}).arguments());
        assertThrows(IllegalArgumentException.class,
                () -> RuntimeLaunchRequest.hosted(new String[]{"--runtime", "local"}));
    }

    @Test void requestArgumentsCannotBeMutatedAfterSelection() {
        String[] input = {"--runtime", "center", "--help"};
        var request = RuntimeLaunchRequest.parse(input);
        input[2] = "runner";
        request.arguments()[0] = "runner";
        assertArrayEquals(new String[]{"--help"}, request.arguments());
    }
}
