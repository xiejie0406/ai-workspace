package com.paicli.runner;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.paicli.memory.MemoryEntry;
import okhttp3.mockwebserver.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class HttpCentralMemoryStoreTest {
    @TempDir(factory=RunnerPrivateTempDirFactory.class) Path temp;

    @Test void readsBothScopesAndNormalizesPersonalWithoutLosingProjectBinding() throws Exception {
        RunnerLease lease = lease();
        try (var server = new MockWebServer()) {
            server.enqueue(ok(entry("project", "PROJECT", "7", "11")));
            server.enqueue(ok(entry("personal", "PERSONAL", "7", null)));
            server.start();
            try (var center = new CenterHttpClient(server.url("/").toString(), "fixture", true)) {
                var store = new HttpCentralMemoryStore(center, lease, "question", "canonical-project", () -> null);
                var entries = store.list();
                assertEquals(List.of("project", "personal"), entries.stream().map(MemoryEntry::getId).toList());
                assertEquals("project", entries.get(0).getMetadata().get("scope"));
                assertEquals("canonical-project", entries.get(0).getMetadata().get("project"));
                assertEquals("global", entries.get(1).getMetadata().get("scope"));
                assertFalse(entries.get(1).getMetadata().containsKey("project"));
                ObjectNode project = (ObjectNode) CanonicalJson.MAPPER.readTree(server.takeRequest().getBody().readUtf8());
                ObjectNode global = (ObjectNode) CanonicalJson.MAPPER.readTree(server.takeRequest().getBody().readUtf8());
                assertEquals("project", project.path("scope").asText());
                assertEquals("global", global.path("scope").asText());
                for (ObjectNode request : List.of(project, global)) {
                    assertEquals("7", request.path("ownerUserId").asText());
                    assertEquals("11", request.path("directoryContextId").asText());
                    assertEquals("list", request.path("action").asText());
                }
                var fact = new MemoryEntry("id", "fact", MemoryEntry.MemoryType.FACT, Map.of("scope", "global"), 1);
                assertThrows(IllegalStateException.class, () -> store.write(fact, null, false, "ignored"));
                assertEquals(2, server.getRequestCount());
            }
        }
    }

    @Test void rejectsCrossOwnerCrossDirectoryAndWrongScopeResponses() throws Exception {
        for (ObjectNode bad : List.of(entry("id", "PROJECT", "8", "11"),
                entry("id", "PROJECT", "7", "12"), entry("id", "PERSONAL", "7", null))) {
            try (var server = new MockWebServer()) {
                server.enqueue(ok(bad)); server.start();
                try (var center = new CenterHttpClient(server.url("/").toString(), "fixture", true)) {
                    var store = new HttpCentralMemoryStore(center, lease(), "question", "project", () -> null);
                    assertThrows(IllegalStateException.class, store::list);
                    assertEquals(1, server.getRequestCount());
                }
            }
        }
    }

    @Test void frozenMemoryVersionDoesNotReplaceTaskLeaseVersion() throws Exception {
        RunnerLease lease = lease();
        ObjectNode consumed = lease.identity().put("toolCallId", "call").put("permitToken", "permit");
        ObjectNode frozen = CanonicalJson.MAPPER.createObjectNode().put("scope", "global").put("id", "99").put("version", 7);
        try (var server = new MockWebServer()) {
            server.enqueue(new MockResponse().setHeader("Content-Type", "application/json").setBody("{\"code\":200,\"data\":{\"deleted\":true}}"));
            server.enqueue(new MockResponse().setHeader("Content-Type", "application/json").setBody("{\"code\":200,\"data\":{\"cleared\":true}}"));
            server.start();
            try (var center = new CenterHttpClient(server.url("/").toString(), "fixture", true)) {
                var store = new HttpCentralMemoryStore(center, lease, "", "project", () -> consumed).withControlArguments(frozen);
                assertTrue(store.delete("99"));
                ObjectNode request = (ObjectNode) CanonicalJson.MAPPER.readTree(server.takeRequest().getBody().readUtf8());
                assertEquals(1, request.path("version").asLong());
                assertEquals(7, request.path("memoryVersion").asLong());
                assertEquals("global", request.path("scope").asText());
                store.clear();
                ObjectNode clear = (ObjectNode) CanonicalJson.MAPPER.readTree(server.takeRequest().getBody().readUtf8());
                assertEquals(1, clear.path("version").asLong());
                assertFalse(clear.has("memoryVersion"));
            }
        }
    }

    @Test void centralCompactionFlagsAreExplicitAndDefaultIndependentlyOfHost() {
        ObjectNode context = CanonicalJson.MAPPER.createObjectNode();
        assertEquals(new com.paicli.memory.AutoCompactionManager.Policy(true, false), NativeTaskExecutor.compactionPolicy(context));
        context.put("autoCompactionEnabled", false).put("sessionMemoryEnabled", true);
        assertEquals(new com.paicli.memory.AutoCompactionManager.Policy(false, true), NativeTaskExecutor.compactionPolicy(context));
    }

    private RunnerLease lease() throws Exception {
        return new RunnerLease(PersonalDirectoryContextTest.claim(temp.toRealPath(), "7"));
    }
    private static ObjectNode entry(String id, String scope, String owner, String directory) {
        ObjectNode value = CanonicalJson.MAPPER.createObjectNode().put("id", id).put("content", "记忆 " + id)
                .put("type", "FACT").put("timestamp", "2026-12-06T00:00:00Z").put("lastVerifiedAt", "2026-12-06T00:00:00Z")
                .put("ownerUserId", owner).put("directoryContextId", directory);
        value.putObject("metadata").put("scope", scope);
        return value;
    }
    private static MockResponse ok(ObjectNode entry) {
        ObjectNode data = CanonicalJson.MAPPER.createObjectNode(); data.putArray("entries").add(entry);
        return new MockResponse().setHeader("Content-Type", "application/json")
                .setBody(CanonicalJson.MAPPER.createObjectNode().put("code", 200).set("data", data).toString());
    }
}
