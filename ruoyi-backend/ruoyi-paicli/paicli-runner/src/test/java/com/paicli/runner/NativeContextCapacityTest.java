package com.paicli.runner;

import com.fasterxml.jackson.databind.node.ObjectNode;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.io.IOException;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

/** 实际分页HTTP协议；各维度超限均不返回局部历史，也不修改原派发对象。 */
class NativeContextCapacityTest {
    private RunnerLease lease() throws IOException {
        return new RunnerLease(CanonicalJson.MAPPER.createObjectNode().put("taskId", "1").put("sessionId", "2")
                .put("leaseId", "3").put("fencingToken", 4).put("version", 1).put("policyVersion", 1)
                .put("rootFingerprint", "fixture").put("expiresAt", Instant.now().plusSeconds(90).toString()));
    }
    private ObjectNode initial() {
        ObjectNode node = CanonicalJson.MAPPER.createObjectNode().put("endSequence", 3).put("historyCursor", 1)
                .put("historyHasMore", true).put("ledgerCursor", 1);
        node.putArray("history").addObject().put("role", "user").put("content", "first");
        node.putArray("ledgerEntries").addObject().put("sequence", 1);
        return node;
    }
    private MockResponse ok(ObjectNode body) {
        return new MockResponse().setHeader("Content-Type", "application/json")
                .setBody(CanonicalJson.MAPPER.createObjectNode().put("code", 200).set("data", body).toString());
    }
    private ObjectNode historyPage() {
        ObjectNode page = CanonicalJson.MAPPER.createObjectNode().put("endSequence", 3).put("cursor", 2)
                .put("summaryOffset", 0).put("hasMore", true);
        page.putArray("messages").addObject().put("role", "user").put("content", "next");
        return page;
    }
    @ParameterizedTest @ValueSource(strings = {"bytes", "records", "media", "tokens"})
    void cumulativePageLimitsRejectBeforeFollowingRequest(String dimension) throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            ObjectNode input = initial(), page = historyPage();
            NativeContextAssembler.Capacity limits = switch (dimension) {
                case "bytes" -> new NativeContextAssembler.Capacity(110, 100, 100, 100_000);
                case "records" -> new NativeContextAssembler.Capacity(100_000, 2, 100, 100_000);
                case "media" -> new NativeContextAssembler.Capacity(100_000, 100, 1, 100_000);
                default -> new NativeContextAssembler.Capacity(100_000, 100, 100, 40);
            };
            if (dimension.equals("bytes") || dimension.equals("tokens"))
                ((ObjectNode) page.path("messages").get(0)).put("content", "中".repeat(100));
            if (dimension.equals("media")) {
                ((ObjectNode) input.path("history").get(0)).putArray("contentParts").addObject().put("type", "image_artifact").put("artifactId", "11");
                ((ObjectNode) page.path("messages").get(0)).putArray("contentParts").addObject().put("type", "image_artifact").put("artifactId", "12");
            }
            var original = input.deepCopy(); server.enqueue(ok(page)); server.start();
            try (CenterHttpClient center = new CenterHttpClient(server.url("/").toString(), "fixture", true)) {
                IOException rejected = assertThrows(IOException.class, () -> NativeContextAssembler.load(center, lease(), input, limits));
                assertTrue(rejected.getMessage().contains("容量"), rejected.toString());
                assertEquals(1, server.getRequestCount()); assertEquals(original, input);
                assertEquals("/paicli/runner/v1/history/read", server.takeRequest().getPath());
            }
        }
    }
    @Test void originalLedgerSharesCapacityInsteadOfGettingFreshAllowance() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            ObjectNode input = initial(); input.put("historyHasMore", false).put("ledgerHasMore", true);
            ObjectNode page = CanonicalJson.MAPPER.createObjectNode().put("endSequence", 3).put("cursor", 2).put("hasMore", true);
            page.putArray("entries").addObject().put("sequence", 2);
            server.enqueue(ok(page)); server.start();
            try (CenterHttpClient center = new CenterHttpClient(server.url("/").toString(), "fixture", true)) {
                assertThrows(IOException.class, () -> NativeContextAssembler.load(center, lease(), input,
                        new NativeContextAssembler.Capacity(100_000, 2, 100, 100_000)));
                assertEquals(1, server.getRequestCount()); assertEquals("/paicli/runner/v1/ledger/read", server.takeRequest().getPath());
                assertEquals(1, input.path("ledgerEntries").size());
            }
        }
    }
    @Test void oversizedInitialPageIsRejectedWithoutHttpAndExactCapacityPreservesAllRecords() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.start(); ObjectNode input = initial(); input.put("historyHasMore", false);
            try (CenterHttpClient center = new CenterHttpClient(server.url("/").toString(), "fixture", true)) {
                assertThrows(IOException.class, () -> NativeContextAssembler.load(center, lease(), input,
                        new NativeContextAssembler.Capacity(100_000, 1, 100, 100_000)));
                var loaded = NativeContextAssembler.load(center, lease(), input,
                        new NativeContextAssembler.Capacity(100_000, 2, 0, 100_000));
                assertEquals(input.path("history"), loaded.path("history"));
                assertEquals(input.path("ledgerEntries"), loaded.path("ledgerEntries"));
                ((ObjectNode) loaded.path("history").get(0)).put("content", "changed");
                assertEquals("first", input.path("history").get(0).path("content").asText());
                assertEquals(0, server.getRequestCount());
            }
        }
    }
}
