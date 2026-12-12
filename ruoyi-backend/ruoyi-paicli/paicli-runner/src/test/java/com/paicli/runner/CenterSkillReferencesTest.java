package com.paicli.runner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.paicli.skill.SkillRegistry;
import com.paicli.tool.ToolOutput;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/** 真实Registry/消费绑定/回执组合；中心用受控HTTP fixture，不调用模型或真实业务库。 */
class CenterSkillReferencesTest {
    private static final String SKILL = "web-access";
    private static final String BEFORE = "a".repeat(64);
    private static final String AFTER = "b".repeat(64);
    private static final String WRITE = "save_skill_reference";
    private static final String READ = "load_skill";
    @TempDir(factory = RunnerPrivateTempDirFactory.class) Path container;

    @Test
    void writeThenReadUseConsumedCenterBindingsAndReturnedFingerprintWithoutHostOverlay() throws Exception {
        try (Fixture fixture = new Fixture(null)) {
            ToolOutput written = fixture.tools.executeToolOutput(WRITE, writeArguments());
            assertTrue(written.successful(), written.text());
            assertEquals("center write committed", written.text());
            ToolOutput loaded = fixture.tools.executeToolOutput(READ, readArguments());
            assertTrue(loaded.successful(), loaded.text());
            assertEquals("center reference body", loaded.text());
            assertNull(fixture.dispatchFailure.get());
            assertEquals(List.of(WRITE, READ), fixture.operationTools);
            assertEquals(2, fixture.consumptions.size());
            assertEquals(2, fixture.receipts.size());
            assertEquals(BEFORE, fixture.receipts.get(0).path("beforeHash").asText());
            assertEquals(AFTER, fixture.receipts.get(0).path("afterHash").asText());
            assertEquals(AFTER, fixture.receipts.get(1).path("beforeHash").asText());
            assertEquals(AFTER, fixture.receipts.get(1).path("afterHash").asText());
            assertTrue(fixture.spool.pending().isEmpty());
            assertDoesNotThrow(fixture.lease::ensureActive);
            // 任何宿主Skill正文/overlay查询都会触碰此mock；中心资料不应访问它。
            verifyNoInteractions(fixture.hostSkills);
        }
    }

    static Stream<org.junit.jupiter.params.provider.Arguments> mismatchedResponses() {
        return Stream.of(WRITE, READ).flatMap(tool -> Stream.of(
                "taskId", "toolCallId", "leaseId", "fencingToken", "version", "name", "file", "fingerprint")
                .map(field -> org.junit.jupiter.params.provider.Arguments.of(tool, field)));
    }

    @ParameterizedTest
    @MethodSource("mismatchedResponses")
    void mismatchedResultStopsLeaseAndNeverReplaysAnUncertainOperation(String tool, String badField) throws Exception {
        try (Fixture fixture = new Fixture(badField)) {
            String arguments = WRITE.equals(tool) ? writeArguments() : readArguments();
            ToolOutput first = fixture.tools.executeToolOutput(tool, arguments);
            assertFalse(first.successful(), first.text());
            assertNull(fixture.dispatchFailure.get());
            assertThrows(IOException.class, fixture.lease::ensureActive);
            assertEquals(List.of(tool), fixture.operationTools);
            assertEquals(1, fixture.consumptions.size());
            assertTrue(fixture.receipts.isEmpty(), "不明结果不能用普通失败回执清掉已消费记录");
            assertEquals(1, fixture.spool.pending().size());
            assertEquals("CONSUMED", fixture.spool.read(fixture.spool.pending().get(0)).path("phase").asText());
            int requestsBeforeRetry = fixture.server.getRequestCount();
            assertFalse(fixture.tools.executeToolOutput(tool, arguments).successful());
            assertEquals(requestsBeforeRetry, fixture.server.getRequestCount());
            assertEquals(1, fixture.operationTools.size(), "中心可能已产生副作用，不能再次执行");
            verifyNoInteractions(fixture.hostSkills);
        }
    }

    @Test
    void deniedPermitNeverCallsReferenceEndpointOrTouchesHostSkillState() throws Exception {
        try (Fixture fixture = new Fixture("deny-permit")) {
            assertFalse(fixture.tools.executeToolOutput(WRITE, writeArguments()).successful());
            assertNull(fixture.dispatchFailure.get());
            assertTrue(fixture.operationTools.isEmpty());
            assertTrue(fixture.consumptions.isEmpty());
            assertTrue(fixture.spool.pending().isEmpty());
            assertEquals(1, fixture.server.getRequestCount());
            verifyNoInteractions(fixture.hostSkills);
        }
    }

    @Test
    void unapprovedSkillCannotAcquireAPermitOrReadHostOverlay() throws Exception {
        try (Fixture fixture = new Fixture(null)) {
            fixture.tools.setCentralSkillBindings(CanonicalJson.MAPPER.createArrayNode());
            assertFalse(fixture.tools.executeToolOutput(READ, readArguments()).successful());
            assertEquals(0, fixture.server.getRequestCount());
            assertTrue(fixture.spool.pending().isEmpty());
            verifyNoInteractions(fixture.hostSkills);
        }
    }

    private static String writeArguments() {
        return "{\"name\":\"web-access\",\"file\":\"references/site.md\",\"content\":\"verified central note\",\"overwrite\":false}";
    }
    private static String readArguments() {
        return "{\"name\":\"web-access\",\"file\":\"references/site.md\",\"offset\":1,\"limit\":20}";
    }

    private final class Fixture implements AutoCloseable {
        final MockWebServer server = new MockWebServer();
        final AtomicReference<Throwable> dispatchFailure = new AtomicReference<>();
        final List<JsonNode> consumptions = new ArrayList<>();
        final List<JsonNode> receipts = new ArrayList<>();
        final List<String> operationTools = new ArrayList<>();
        final SkillRegistry hostSkills = mock(SkillRegistry.class);
        final AtomicReference<String> fingerprint = new AtomicReference<>(BEFORE);
        final CenterHttpClient client;
        final RunnerLease lease;
        final ReceiptSpool spool;
        final CenterToolRegistry tools;

        Fixture(String badField) throws Exception {
            Path unique = RunnerPrivateDirectory.createDirectories(container.resolve(java.util.UUID.randomUUID().toString()));
            Path root = RunnerPrivateDirectory.createDirectories(unique.resolve("workspace"));
            Path state = RunnerPrivateDirectory.createDirectories(unique.resolve("state"));
            ObjectNode claim = CanonicalJson.MAPPER.createObjectNode().put("taskId", "1").put("sessionId", "2")
                    .put("leaseId", "3").put("fencingToken", 8).put("version", 4).put("policyVersion", 1)
                    .put("rootFingerprint", new ResourceFingerprint(root).rootFingerprint())
                    .put("expiresAt", Instant.now().plusSeconds(120).toString());
            lease = new RunnerLease(claim);
            spool = new ReceiptSpool(state.resolve("receipts"));
            server.setDispatcher(new Dispatcher() {
                @Override public MockResponse dispatch(RecordedRequest request) {
                    try {
                        assertEquals("POST", request.getMethod());
                        ObjectNode body = (ObjectNode) CanonicalJson.MAPPER.readTree(request.getBody().readUtf8());
                        String path = request.getPath();
                        if (path.endsWith("/proposals")) {
                            assertEquals(fingerprint.get(), body.path("resourceHash").asText());
                            assertEquals(CanonicalJson.hash(body.path("arguments")), body.path("argsHash").asText());
                            if ("deny-permit".equals(badField)) return ok(body.deepCopy().put("decision", "DENIED"));
                            return ok(body.deepCopy().put("decision", "PERMITTED").put("permitToken", "fixture-permit")
                                    .put("expiresAt", Instant.now().plusSeconds(120).toString()));
                        }
                        if (path.endsWith("/permits/consume")) {
                            assertFalse(body.has("arguments"));
                            consumptions.add(body.deepCopy());
                            return ok(body.deepCopy().put("consumed", true));
                        }
                        if (path.contains("/skill-references/")) {
                            assertEquals(1 + operationTools.size(), consumptions.size(), "每次资料操作先消费自己的许可");
                            JsonNode consumed = consumptions.get(consumptions.size() - 1);
                            for (String field : List.of("taskId", "toolCallId", "leaseId", "fencingToken", "version",
                                    "argsHash", "resourceHash", "permitToken")) {
                                assertEquals(consumed.path(field), body.path(field), field);
                            }
                            assertEquals(CanonicalJson.hash(body.path("arguments")), body.path("argsHash").asText());
                            assertEquals(SKILL, body.path("arguments").path("name").asText());
                            boolean write = path.endsWith("/write");
                            String tool = write ? WRITE : READ;
                            assertEquals(tool, body.path("toolName").asText());
                            assertEquals(CanonicalJson.parseObject(write ? writeArguments() : readArguments()), body.path("arguments"));
                            operationTools.add(tool);
                            if (write) fingerprint.set(AFTER);
                            ObjectNode result = body.deepCopy().put("name", SKILL).put("fingerprint", fingerprint.get())
                                    .put("file", body.path("arguments").path("file").asText())
                                    .put("text", write ? "center write committed" : "center reference body");
                            if (badField != null) result.put(badField, "mismatched");
                            return ok(result);
                        }
                        assertTrue(path.endsWith("/receipts"), path);
                        assertEquals(fingerprint.get(), body.path("afterHash").asText());
                        assertTrue(body.path("result").path("successful").asBoolean());
                        receipts.add(body.deepCopy());
                        ObjectNode ack = body.deepCopy(); ack.remove("permitToken");
                        return ok(ack.put("accepted", true).put("acknowledged", true).put("archived", false));
                    } catch (Throwable invalid) {
                        dispatchFailure.compareAndSet(null, invalid);
                        return new MockResponse().setResponseCode(500);
                    }
                }
            });
            server.start();
            client = new CenterHttpClient(server.url("/").toString(), "fixture", true);
            tools = new CenterToolRegistry(client, lease, spool, root);
            tools.setCentralStateMode(true);
            tools.setSkillRegistry(hostSkills);
            tools.setCentralSkillBindings(CanonicalJson.MAPPER.createArrayNode().add(
                    CanonicalJson.MAPPER.createObjectNode().put("id", "7").put("version", "1")
                            .put("name", SKILL).put("scope", "USER").put("enabled", true)
                            .put("resourceFingerprint", BEFORE)));
        }
        @Override public void close() throws Exception { client.close(); server.close(); }
    }
    private static MockResponse ok(JsonNode body) {
        return new MockResponse().setHeader("Content-Type", "application/json").setBody("{\"code\":200,\"data\":" + body + "}");
    }
}
