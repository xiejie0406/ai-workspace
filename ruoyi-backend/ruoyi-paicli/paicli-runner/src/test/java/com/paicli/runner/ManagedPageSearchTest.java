package com.paicli.runner;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.paicli.llm.BudgetedLlmClient;
import com.paicli.llm.LlmClient;
import com.paicli.tool.ToolRegistry;
import com.paicli.web.DeepSeekSearchProvider;
import com.paicli.web.FetchResult;
import com.paicli.web.PageFetcher;
import com.paicli.web.SearchProvider;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 真实受控装配、grant刷新HTTP、预算与ToolRegistry fetch选择；仅供应商网络调用用mock替代。 */
class ManagedPageSearchTest {
    private static final String URL = "https://8.8.8.8/fixture"; // 数字公网地址，策略校验不查询外部DNS
    @TempDir Path directory;

    @Test void fetchSurvivesToolSelectionUsesRefreshedGrantAndReportsProviderUsage() throws Exception {
        try (Fixture f = new Fixture("deepseek"); var constructed = mockConstruction(DeepSeekSearchProvider.class, (provider, construction) -> {
            assertEquals("refreshed-key", construction.arguments().get(0));
            when(provider.fetchPage(URL, 1024)).thenReturn(FetchResult.ok(URL, "title", "controlled markdown", 19, false));
            when(provider.consumeUsage()).thenReturn(new DeepSeekSearchProvider.Usage(13, 7, 2, true));
        })) {
            f.context.withObject("/searchSecret").put("expiresAt", Instant.now().plusSeconds(2).toString());
            ObjectNode refreshed = f.context.deepCopy(); refreshed.withObject("/searchSecret")
                    .put("apiKey", "refreshed-key").put("expiresAt", Instant.now().plusSeconds(90).toString());
            f.server.enqueue(ok(refreshed)); f.configure(10_000);
            PageFetcher fetcher = assertInstanceOf(PageFetcher.class, f.search.get());
            ToolRegistry registry = new ToolRegistry(); registry.setCentralSearchProvider(f.search.get());
            var selector = ToolRegistry.class.getDeclaredMethod("webFetcher"); selector.setAccessible(true);
            assertSame(fetcher, selector.invoke(registry), "ToolRegistry必须保留供应商PageFetcher而非退为HTML直抓");
            assertEquals("controlled markdown", fetcher.fetchPage(URL, 1024).markdown());
            assertEquals(1, constructed.constructed().size());
            assertEquals("/paicli/runner/v1/provider-context", f.server.takeRequest().getPath());
            assertEquals(1, f.server.getRequestCount());
            assertEquals(1, f.usage.size()); var usage = f.usage.get(0);
            assertTrue(usage.usagePresent()); assertEquals(13, usage.inputTokens()); assertEquals(7, usage.outputTokens());
            assertEquals(2, usage.cachedInputTokens()); assertEquals("SEARCH", usage.callIdentity().capability());
        }
    }

    @Test void policyLeaseAndBudgetRefusalsNeverReachProviderOrRefreshHttp() throws Exception {
        try (Fixture f = new Fixture("deepseek"); var constructed = mockConstruction(DeepSeekSearchProvider.class)) {
            f.configure(10_000); PageFetcher fetcher = (PageFetcher) f.search.get();
            for (String url : List.of("http://127.0.0.1/private", "http://localhost/private", "file:///secret", "https://u:p@8.8.8.8/"))
                assertThrows(IOException.class, () -> fetcher.fetchPage(url, 1024));
            assertThrows(IOException.class, () -> fetcher.fetchPage(URL, 0));
            f.controls.configureSearchBudget(f.tools, f.budget(1));
            assertThrows(IOException.class, () -> fetcher.fetchPage(URL, 1024));
            f.lease.invalidate(); assertThrows(IOException.class, () -> fetcher.fetchPage(URL, 1024));
            assertEquals(0, constructed.constructed().size()); assertEquals(0, f.server.getRequestCount()); assertTrue(f.usage.isEmpty());
        }
    }

    @Test void missingBudgetFailsClosedInsteadOfFetchingWithoutUsage() throws Exception {
        try (Fixture f = new Fixture("deepseek"); var constructed = mockConstruction(DeepSeekSearchProvider.class)) {
            f.controls.configureDerivedState(f.tools, f.context, f.lease);
            assertThrows(IOException.class, () -> ((PageFetcher) f.search.get()).fetchPage(URL, 1024));
            assertTrue(constructed.constructed().isEmpty()); assertEquals(0, f.server.getRequestCount());
        }
    }

    @Test void changedGrantDefinitionInvalidatesLeaseAndRetainsUncertainReservation() throws Exception {
        try (Fixture f = new Fixture("deepseek"); var constructed = mockConstruction(DeepSeekSearchProvider.class)) {
            f.context.withObject("/searchSecret").put("expiresAt", Instant.now().plusSeconds(2).toString());
            ObjectNode changed = f.context.deepCopy(); changed.withObject("/searchConfig").put("model", "changed-model");
            f.server.enqueue(ok(changed)); f.configure(10_000);
            assertThrows(IOException.class, () -> ((PageFetcher) f.search.get()).fetchPage(URL, 1024));
            assertThrows(IOException.class, f.lease::ensureActive); assertTrue(constructed.constructed().isEmpty());
            assertEquals(1, f.usage.size()); assertEquals("UNCERTAIN", f.usage.get(0).status());
        }
    }

    @Test void providerFailureAndLeaseLostAfterResponseDoNotReturnSuccessfulFetch() throws Exception {
        try (Fixture f = new Fixture("deepseek"); var constructed = mockConstruction(DeepSeekSearchProvider.class, (provider, construction) -> {
            when(provider.fetchPage(URL, 1024)).thenThrow(new IOException("fixture transport failed"));
        })) {
            f.configure(10_000);
            assertThrows(IOException.class, () -> ((PageFetcher) f.search.get()).fetchPage(URL, 1024));
            assertEquals(1, constructed.constructed().size()); assertEquals("UNCERTAIN", f.usage.get(0).status());
        }
        try (Fixture f = new Fixture("deepseek"); var constructed = mockConstruction(DeepSeekSearchProvider.class, (provider, construction) -> {
            when(provider.fetchPage(URL, 1024)).thenAnswer(call -> { f.lease.invalidate(); return FetchResult.ok(URL, "", "body", 4, false); });
            when(provider.consumeUsage()).thenReturn(new DeepSeekSearchProvider.Usage(0, 0, 0, false));
        })) {
            f.configure(10_000);
            assertThrows(IOException.class, () -> ((PageFetcher) f.search.get()).fetchPage(URL, 1024));
            assertEquals(1, constructed.constructed().size()); assertEquals("UNCERTAIN", f.usage.get(0).status());
        }
    }

    @Test void missingSupplierUsageRemainsEstimatedAndOtherSearchProvidersRetainHttpFallback() throws Exception {
        try (Fixture f = new Fixture("deepseek"); var constructed = mockConstruction(DeepSeekSearchProvider.class, (provider, construction) -> {
            when(provider.fetchPage(URL, 1024)).thenReturn(FetchResult.ok(URL, "", "body", 4, false));
            when(provider.consumeUsage()).thenReturn(new DeepSeekSearchProvider.Usage(0, 0, 0, false));
        })) {
            f.configure(10_000); ((PageFetcher) f.search.get()).fetchPage(URL, 1024);
            assertFalse(f.usage.get(0).usagePresent()); assertTrue(f.usage.get(0).totalTokens() > 0);
        }
        try (Fixture f = new Fixture("searxng")) { f.configure(10_000); assertFalse(f.search.get() instanceof PageFetcher); }
    }

    private static MockResponse ok(ObjectNode value) {
        return new MockResponse().setHeader("Content-Type", "application/json")
                .setBody(CanonicalJson.MAPPER.createObjectNode().put("code", 200).set("data", value).toString());
    }
    private final class Fixture implements AutoCloseable {
        final MockWebServer server = new MockWebServer(); final CenterHttpClient center;
        final CenterToolRegistry tools = mock(CenterToolRegistry.class); final NativeControlExecutor controls;
        final AtomicReference<SearchProvider> search = new AtomicReference<>(); final RunnerLease lease;
        final ObjectNode context = CanonicalJson.MAPPER.createObjectNode(); final List<BudgetedLlmClient.Usage> usage = new ArrayList<>();
        Fixture(String provider) throws Exception {
            server.start(); center = new CenterHttpClient(server.url("/").toString(), "fixture", true);
            Path root = Files.createTempDirectory(directory, "project-");
            when(tools.getProjectPath()).thenReturn(root.toString());
            doAnswer(call -> { search.set(call.getArgument(0)); return null; }).when(tools).setCentralSearchProvider(any(SearchProvider.class));
            when(tools.getCentralSearchProvider()).thenAnswer(call -> search.get());
            lease = new RunnerLease(CanonicalJson.MAPPER.createObjectNode().put("taskId", "1").put("sessionId", "2")
                    .put("leaseId", "3").put("fencingToken", 4).put("version", 1).put("policyVersion", 1)
                    .put("rootFingerprint", "fixture").put("expiresAt", Instant.now().plusSeconds(90).toString()));
            context.putObject("searchConfig").put("provider", provider).put("model", "fixture-model").put("baseUrl", "https://8.8.8.8/");
            context.putObject("searchSecret").put("secretRef", "fixture-search").put("apiKey", "initial-key")
                    .put("expiresAt", Instant.now().plusSeconds(90).toString());
            controls = new NativeControlExecutor(center, directory.resolve("state"), ignored -> mock(LlmClient.class));
        }
        BudgetedLlmClient budget(long tokens) { return new BudgetedLlmClient(mock(LlmClient.class), tokens, 512, usage::add); }
        void configure(long tokens) throws IOException { controls.configureDerivedState(tools, context, lease); controls.configureSearchBudget(tools, budget(tokens)); }
        public void close() throws Exception { controls.close(); center.close(); server.close(); }
    }
}
