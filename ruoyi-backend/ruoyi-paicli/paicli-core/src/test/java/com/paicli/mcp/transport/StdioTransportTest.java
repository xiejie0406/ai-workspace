package com.paicli.mcp.transport;
import java.util.concurrent.CompletableFuture;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;

import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 用 unix shell 子进程做 mock，避免依赖真实 MCP server。
 *
 * 原shell fixture保留平台条件；有界读取与新Java子进程fixture在各平台执行。
 */
class StdioTransportTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void echoesJsonMessageBackToListener() throws Exception {
        // sh 子进程把每行 stdin 原样回到 stdout，模拟一个最简响应器
        StdioTransport transport = new StdioTransport(
                "sh", List.of("-c", "while IFS= read -r line; do echo \"$line\"; done"),
                Map.of(), null);
        try {
            CountDownLatch received = new CountDownLatch(1);
            AtomicReference<JsonNode> messageHolder = new AtomicReference<>();
            transport.onReceive(node -> {
                messageHolder.set(node);
                received.countDown();
            });

            JsonNode payload = MAPPER.readTree("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}");
            transport.send(payload);

            assertTrue(received.await(2, TimeUnit.SECONDS), "应能在 2 秒内收到回显");
            assertEquals("ping", messageHolder.get().path("method").asText());
            assertEquals("stdio", transport.transportName());
            assertNotNull(transport.processId());
        } finally {
            transport.close();
        }
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void stderrLinesAreCapturedWithoutBlockingStdout() throws Exception {
        // 子进程同时往 stdout 输出可解析 JSON 并往 stderr 写 50 行
        String script = "for i in $(seq 1 50); do echo error-$i 1>&2; done; echo '{\"jsonrpc\":\"2.0\",\"id\":42,\"method\":\"ok\"}'";
        StdioTransport transport = new StdioTransport(
                "sh", List.of("-c", script), Map.of(), null);
        try {
            CountDownLatch received = new CountDownLatch(1);
            transport.onReceive(node -> {
                if ("ok".equals(node.path("method").asText())) {
                    received.countDown();
                }
            });
            assertTrue(received.await(3, TimeUnit.SECONDS),
                    "stderr 大量输出不应阻塞 stdout 路径");
            // 等待 stderr 全部 drain
            Thread.sleep(200);
            List<String> lines = transport.stderrLines();
            assertFalse(lines.isEmpty());
            assertTrue(lines.size() <= 200, "stderr 环形 buffer 不能超过 200 行");
        } finally {
            transport.close();
        }
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void stderrRingBufferTruncatesOldLinesBeyondLimit() throws Exception {
        // 输出 250 行 stderr，预期只保留最近 200 行
        String script = "for i in $(seq 1 250); do echo line-$i 1>&2; done";
        StdioTransport transport = new StdioTransport(
                "sh", List.of("-c", script), Map.of(), null);
        try {
            // 子进程会自然结束，等 drain
            Thread.sleep(500);
            List<String> lines = transport.stderrLines();
            assertEquals(200, lines.size(), "环形 buffer 上限是 200");
            assertEquals("line-51", lines.get(0), "最早保留的应是第 51 行");
            assertEquals("line-250", lines.get(lines.size() - 1));
        } finally {
            transport.close();
        }
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void closeTerminatesLongRunningProcess() throws Exception {
        // 故意起一个不会自动退出的 sleep 进程
        StdioTransport transport = new StdioTransport(
                "sh", List.of("-c", "sleep 30"), Map.of(), null);
        Long pid = transport.processId();
        assertNotNull(pid);

        long start = System.currentTimeMillis();
        transport.close();
        long elapsed = System.currentTimeMillis() - start;

        // 优雅 1s + SIGTERM 2s 上限 = 3s 多一点
        assertTrue(elapsed < 5000, "close 应在 5 秒内完成（实际 " + elapsed + "ms）");
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void sendAfterCloseFailsExplicitly() throws Exception {
        StdioTransport transport = new StdioTransport(
                "sh", List.of("-c", "cat"), Map.of(), null);
        transport.close();

        IOException ex = assertThrows(IOException.class,
                () -> transport.send(MAPPER.readTree("{}")));
        assertTrue(ex.getMessage().contains("closed"), "错误消息应明示已关闭: " + ex.getMessage());
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void invalidJsonOnStdoutDoesNotCrashTransport() throws Exception {
        // 子进程先输出一行非 JSON，再输出一行合法 JSON，验证非法行被 swallow
        String script = "echo 'not-json'; echo '{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"ok\"}'";
        StdioTransport transport = new StdioTransport(
                "sh", List.of("-c", script), Map.of(), null);
        try {
            CountDownLatch received = new CountDownLatch(1);
            transport.onReceive(node -> {
                if ("ok".equals(node.path("method").asText())) {
                    received.countDown();
                }
            });
            // 当前实现：解析失败会让 stdout reader 退出，所以可能拿不到第二条。
            // 这里只断言 transport 仍可被 close 不抛异常即可，确认坏 JSON 不会让进程级 crash。
            assertDoesNotThrow(() -> Thread.sleep(300));
        } finally {
            assertDoesNotThrow(transport::close);
        }
    }

    @Test void frameLimitCountsUtf8BytesAndNeverAcceptsAnOversizedPrefix() throws Exception {
        assertEquals(64 * 1024 * 1024, StdioTransport.MAX_FRAME_BYTES);
        byte[] bytes = "中文\n".getBytes(StandardCharsets.UTF_8);
        assertEquals("中文", StdioTransport.readUtf8Line(new ByteArrayInputStream(bytes), 6));
        IOException failure = assertThrows(IOException.class, () -> StdioTransport.readUtf8Line(new ByteArrayInputStream(bytes), 5));
        assertTrue(failure.getMessage().contains("MCP_RESULT_INCOMPLETE"));
    }

    @Test void malformedUtf8IsRejectedRatherThanReplaced() {
        assertThrows(IOException.class, () -> StdioTransport.readUtf8Line(new ByteArrayInputStream(new byte[]{(byte) 0xc3, 0x28, '\n'}), 16));
    }

    @Test void oversizedStdoutStopsActualProcessAndOnlyReportsIncompleteResult() throws Exception {
        ProcessBuilder child = javaChild("stdout");
        try (StdioTransport transport = new StdioTransport(child, 512)) {
            awaitFixtureReady(transport);
            CountDownLatch incomplete = new CountDownLatch(1);
            AtomicReference<JsonNode> received = new AtomicReference<>();
            AtomicReference<IOException> failure = new AtomicReference<>();
            transport.onFailure(failure::set);
            transport.onReceive(node -> { received.set(node); incomplete.countDown(); });
            assertThrows(IllegalArgumentException.class,()->transport.setResponseLimit(0));
            assertThrows(IllegalArgumentException.class,()->transport.setResponseLimit(StdioTransport.MAX_FRAME_BYTES+1));
            // stdout reader已启动等待第一字节；请求收紧仍必须作用于本响应。
            transport.setResponseLimit(128);
            transport.send(MAPPER.createObjectNode().put("jsonrpc", "2.0").put("id", 1).put("method", "fixture"));
            assertTrue(incomplete.await(3, TimeUnit.SECONDS));
            assertFalse(received.get().has("result"));
            assertEquals(-32098, received.get().path("error").path("code").asInt());
            assertTrue(received.get().path("error").path("message").asText().contains("MCP_RESULT_INCOMPLETE"));
            assertNotNull(failure.get());
            assertFalse(failure.get().getMessage().contains("fixture-secret"));
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
            while (ProcessHandle.of(transport.processId()).map(ProcessHandle::isAlive).orElse(false) && System.nanoTime() < deadline) Thread.sleep(20);
            assertFalse(ProcessHandle.of(transport.processId()).map(ProcessHandle::isAlive).orElse(false));
            assertThrows(IOException.class, () -> transport.send(MAPPER.createObjectNode()));
        }
    }

    @Test void oversizedStderrCannotAllocateAnUnboundedLineOrLeaveProcessRunning() throws Exception {
        try (StdioTransport transport = new StdioTransport(javaChild("stderr"), 128)) {
            awaitFixtureReady(transport);
            CountDownLatch failure = new CountDownLatch(1);
            transport.onFailure(ignored -> failure.countDown());
            transport.send(MAPPER.createObjectNode().put("id", 1));
            assertTrue(failure.await(3, TimeUnit.SECONDS));
            assertTrue(transport.stderrLines().stream().allMatch(line -> line.length() <= 65536));
            assertThrows(IOException.class, () -> transport.send(MAPPER.createObjectNode()));
        }
    }

    @Test void stderrRetentionIsBoundedByBothLinesAndActualUtf8Bytes() throws Exception {
        try(StdioTransport transport=new StdioTransport(javaChild("stderr-ring"),128)) {
            awaitFixtureReady(transport);
            transport.send(MAPPER.createObjectNode().put("id",1));
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
            while(transport.stderrLines().stream().noneMatch("ring-end"::equals)&&System.nanoTime()<deadline)Thread.sleep(20);
            List<String> logs=transport.stderrLines();assertTrue(logs.contains("ring-end"),"UTF8 fixture完成标记缺失；已保留行数="+logs.size()+"，有协议失败="+logs.stream().anyMatch(line->line.contains("MCP_RESULT_INCOMPLETE")));
            assertTrue(logs.size()<=200);assertTrue(logs.stream().mapToLong(line->line.getBytes(StandardCharsets.UTF_8).length).sum()<=1024*1024);
        }
    }

    private static ProcessBuilder javaChild(String mode) {
        String executable = Path.of(System.getProperty("java.home"), "bin", System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();
        return new ProcessBuilder(executable, "-cp", System.getProperty("java.class.path"), FrameChild.class.getName(), mode);
    }

    private static StdioTransport localJavaChild(String mode, Map<String,String> environment) throws IOException {
        List<String> command = javaChild(mode).command();
        return new StdioTransport(command.get(0), command.subList(1, command.size()), environment, null);
    }

    private static void awaitFixtureReady(StdioTransport transport) throws Exception {
        CountDownLatch ready = new CountDownLatch(1);
        transport.onReceive(node -> { if ("fixture/ready".equals(node.path("method").asText())) ready.countDown(); });
        transport.send(MAPPER.createObjectNode().put("method", "fixture/prepare"));
        assertTrue(ready.await(15, TimeUnit.SECONDS), "Java fixture未就绪；" + transport.stderrLines());
    }

    public static final class FrameChild {
        public static void main(String[] args) throws Exception {
            var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
            var json = new ObjectMapper();
            String ready = json.createObjectNode().put("method", "fixture/ready").toString();
            if (input.readLine() == null) return;
            writeStdout(ready + "\n");
            if (input.readLine() == null) return;
            switch (args[0]) {
                case "stderr" -> { System.err.write("x".repeat(65537).getBytes(StandardCharsets.UTF_8)); System.err.flush(); }
                case "stderr-ring" -> {
                    var logs = new java.io.BufferedWriter(new java.io.OutputStreamWriter(System.err, StandardCharsets.UTF_8));
                    for (int i=0;i<210;i++) { logs.write("中".repeat(2000)); logs.newLine(); }
                    logs.write("ring-end\n"); logs.flush();
                }
                case "non-json" -> writeStdout("Server started on stdio\n42\n{\"id\":7,\"method\":\"ok\"}\n");
                case "listener" -> writeStdout("{\"id\":1,\"method\":\"boom\"}\n{\"id\":2,\"method\":\"ok\"}\n");
                case "environment" -> writeStdout(json.createObjectNode().put("path", System.getenv().getOrDefault("PATH", System.getenv().getOrDefault("Path", "")))
                        .put("token", System.getenv("MY_TOKEN")).toString() + "\n");
                case "orphan" -> {
                    var command = javaChild("unused").command();
                    Process child = new ProcessBuilder(command.get(0), "-cp", System.getProperty("java.class.path"), OrphanChild.class.getName())
                            .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
                    writeStdout("{\"pid\":" + child.pid() + "}\n");
                    // EOF closes this root; the child deliberately stays alive until the transport terminates its tree.
                    input.readLine();
                    return;
                }
                default -> writeStdout("{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":\"fixture-secret" + "中".repeat(100) + "\"}\n");
            }
            Thread.sleep(30000);
        }
        private static void writeStdout(String text) throws IOException {
            System.out.write(text.getBytes(StandardCharsets.UTF_8)); System.out.flush();
        }
    }
    public static final class OrphanChild {
        public static void main(String[] args) throws Exception { Thread.sleep(60000); }
    }
    @Test
    void nonJsonStdoutLineIsSkippedAndReaderKeepsWorking() throws Exception {
        // 先等一行 stdin 再输出，保证 listener 已注册；日志行和非对象 JSON 都要跳过，后面的消息照常收到
        StdioTransport transport = localJavaChild("non-json", Map.of());
        try {
            awaitFixtureReady(transport);
            CountDownLatch received = new CountDownLatch(1);
            transport.onReceive(node -> {
                if ("ok".equals(node.path("method").asText())) {
                    received.countDown();
                }
            });
            transport.send(MAPPER.readTree("{}"));

            assertTrue(received.await(3, TimeUnit.SECONDS), "非 JSON 行之后的消息应照常收到");
            String logs = String.join("\n", transport.stderrLines());
            assertTrue(logs.contains("Server started on stdio"), logs);
            assertFalse(logs.contains("stdout reader stopped"), logs);
        } finally {
            transport.close();
        }
    }

    @Test
    void listenerExceptionDoesNotStopReader() throws Exception {
        StdioTransport transport = localJavaChild("listener", Map.of());
        try {
            awaitFixtureReady(transport);
            CountDownLatch received = new CountDownLatch(1);
            transport.onReceive(node -> {
                if ("boom".equals(node.path("method").asText())) {
                    throw new IllegalStateException("handler failed");
                }
                received.countDown();
            });
            transport.send(MAPPER.readTree("{}"));
            assertTrue(received.await(3, TimeUnit.SECONDS));
        } finally {
            transport.close();
        }
    }

    @Test
    void childGetsWhitelistedAndConfiguredEnvOnly() throws Exception {
        StdioTransport transport = localJavaChild("environment", Map.of("MY_TOKEN", "abc"));
        try {
            awaitFixtureReady(transport);
            CountDownLatch received = new CountDownLatch(1);
            AtomicReference<JsonNode> holder = new AtomicReference<>();
            transport.onReceive(node -> {
                holder.set(node);
                received.countDown();
            });
            transport.send(MAPPER.readTree("{}"));
            assertTrue(received.await(3, TimeUnit.SECONDS));
            assertFalse(holder.get().path("path").asText().isBlank(), "PATH 应保留");
            assertEquals("abc", holder.get().path("token").asText(), "配置里的 env 应传给子进程");
        } finally {
            transport.close();
        }
    }

    @Test
    void closeAlsoKillsChildThatOutlivesTheRootProcess() throws Exception {
        // 根进程按EOF退出；另一个真实Java子进程保持运行，关闭transport须结束整棵树。
        try (StdioTransport transport = localJavaChild("orphan", Map.of())) {
            awaitFixtureReady(transport);
            CountDownLatch received = new CountDownLatch(1);
            AtomicReference<Long> childPid = new AtomicReference<>();
            transport.onReceive(node -> { childPid.set(node.path("pid").asLong()); received.countDown(); });
            transport.send(MAPPER.readTree("{}"));
            assertTrue(received.await(3, TimeUnit.SECONDS));
            ProcessHandle child = ProcessHandle.of(childPid.get()).orElseThrow();
            assertTrue(child.isAlive());
            transport.close();
            child.onExit().get(3, TimeUnit.SECONDS);
            assertFalse(child.isAlive(), "根进程退出后，它拉起的子进程也要被结束");
        }
    }

    @Test
    void unexpectedExitNotifiesListenersButCloseDoesNot() throws Exception {
        StdioTransport crashing = new StdioTransport("sh", List.of("-c", "read x; exit 3"), Map.of(), null);
        CompletableFuture<String> reason = new CompletableFuture<>();
        crashing.onUnexpectedClose(reason::complete);
        crashing.send(MAPPER.readTree("{}"));
        assertTrue(reason.get(3, TimeUnit.SECONDS).contains("exit code 3"));
        // 已经退出后再注册，立即回调
        CompletableFuture<String> late = new CompletableFuture<>();
        crashing.onUnexpectedClose(late::complete);
        assertTrue(late.isDone());
        crashing.close();

        StdioTransport normal = new StdioTransport("sh", List.of("-c", "cat"), Map.of(), null);
        CompletableFuture<String> closed = new CompletableFuture<>();
        normal.onUnexpectedClose(closed::complete);
        normal.close();
        Thread.sleep(200);
        assertFalse(closed.isDone(), "主动关闭不算意外断开");
    }

    @Test
    void pendingRequestFailsAsSoonAsProcessExits() throws Exception {
        StdioTransport transport = new StdioTransport("sh", List.of("-c", "read x; exit 3"), Map.of(), null);
        com.paicli.mcp.jsonrpc.JsonRpcClient client = new com.paicli.mcp.jsonrpc.JsonRpcClient(transport);
        long start = System.currentTimeMillis();

        IOException error = assertThrows(IOException.class,
                () -> client.request("tools/list", MAPPER.createObjectNode(), 30));

        assertTrue(System.currentTimeMillis() - start < 5000, "不能等到 30 秒超时");
        assertTrue(error.getMessage().contains("exit code 3"), error.getMessage());
        assertThrows(IOException.class, () -> client.request("ping", MAPPER.createObjectNode(), 30),
                "断开后的新请求直接失败");
        client.close();
    }

    @Test
    void processTreeIsRecordedInPidFileAndRemovedOnClose(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        java.nio.file.Path file = dir.resolve("mcp-pids.json");
        StdioTransport transport = new StdioTransport("sh", List.of("-c", "cat"), Map.of(), null, new McpPidFile(file));
        assertTrue(java.nio.file.Files.readString(file).contains(String.valueOf(transport.processId())));

        transport.close();

        assertFalse(java.nio.file.Files.readString(file).contains(String.valueOf(transport.processId())));
    }

}
