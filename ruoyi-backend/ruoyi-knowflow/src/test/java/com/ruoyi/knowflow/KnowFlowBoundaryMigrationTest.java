package com.ruoyi.knowflow;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;

/** 完全离线的迁移边界检查；不启动应用、不访问数据库、模型或工具。 */
class KnowFlowBoundaryMigrationTest {
    @Test void disabledModuleRegistersNoBusinessOrDatabase() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(KnowFlowModuleConfiguration.class); context.refresh();
            assertFalse(context.containsBean("erpDataSource"));
            assertFalse(context.containsBean("knowflowKnowledgeDataSource"));
            assertEquals(0, context.getBeanNamesForType(cn.knowflow.vendor.springai.chat.model.ChatModel.class).length);
        }
    }
    @Test void privateAiAndExistingM5LoadTogetherAndConstructWithoutNetwork() throws Exception {
        Class<?> oldModel = Class.forName("org.springframework.ai.chat.model.ChatModel");
        Class<?> newModel = cn.knowflow.vendor.springai.chat.model.ChatModel.class;
        assertNotEquals(oldModel, newModel);
        assertFalse(oldModel.isAssignableFrom(newModel));
        var config = new com.yupi.yuaiagent.config.KnowFlowAiConfiguration();
        var api = config.knowflowDashScopeApi("offline-construction-only");
        var model = config.dashscopeChatModel(api,"qwen-plus");
        assertNotNull(model);
        assertNotNull(new com.yupi.yuaiagent.app.LoveApp(model));
        assertNotNull(config.dashscopeEmbeddingModel(api));
        assertNotNull(config.ollamaChatModel("http://127.0.0.1:9", "offline-model"));
        assertEquals(0, config.toolCallbackProvider(false, "", "", "").getToolCallbacks().length);
    }
    @Test void privateAiBeansWireInSpring7ContextWithoutExternalServices() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(new org.springframework.core.env.MapPropertySource(
                    "offline-check", java.util.Map.of("knowflow.ai.api-key", "offline-construction-only")));
            context.register(com.yupi.yuaiagent.config.KnowFlowAiConfiguration.class);
            context.refresh();
            assertNotNull(context.getBean("dashscopeChatModel"));
            assertNotNull(context.getBean("dashscopeEmbeddingModel"));
            assertEquals(0, context.getBean("toolCallbackProvider", cn.knowflow.vendor.springai.tool.ToolCallbackProvider.class)
                    .getToolCallbacks().length);
        }
    }
    @Test void sameClientChatIdIsIsolatedByUser() {
        assertNotEquals(KnowFlowIdentity.scopeChatId(12L,"same"),KnowFlowIdentity.scopeChatId(13L,"same"));
        assertEquals(KnowFlowIdentity.scopeChatId(12L,"same"),KnowFlowIdentity.scopeChatId(12L,"same"));
        assertThrows(SecurityException.class, () -> KnowFlowIdentity.scopeChatId(null,"same"));
    }
    @Test void toolsDenyBeforeAnySideEffectByDefault() {
        String previous = System.getProperty("knowflow.tools.enabled");
        try {
            System.setProperty("knowflow.tools.enabled", "false");
            assertThrows(SecurityException.class, KnowFlowToolGuard::requireEnabled);
            assertThrows(SecurityException.class, () -> new com.yupi.yuaiagent.tools.FileOperationTool().readFile("migration-must-not-be-read.txt"));
            assertThrows(SecurityException.class, () -> new com.yupi.yuaiagent.tools.TerminalOperationTool().executeTerminalCommand(null));
        } finally {
            if (previous != null) System.setProperty("knowflow.tools.enabled",previous);
            else System.clearProperty("knowflow.tools.enabled");
        }
    }
    @Test void boundedExecutionCarriesAndClearsRequestIdentity() throws Exception {
        var authentication = new UsernamePasswordAuthenticationToken("offline-user", "unused");
        SecurityContextHolder.getContext().setAuthentication(authentication);
        var actual = new AtomicReference<Object>();
        try {
            KnowFlowExecution.runAsync(() -> actual.set(SecurityContextHolder.getContext().getAuthentication()))
                    .get(5, TimeUnit.SECONDS);
            assertSame(authentication,actual.get());
        } finally { SecurityContextHolder.clearContext(); }
        KnowFlowExecution.runAsync(() -> actual.set(SecurityContextHolder.getContext().getAuthentication()))
                .get(5, TimeUnit.SECONDS);
        assertNull(actual.get());
    }
    @Test void noImplicitKnowledgeOrErpDatabaseFallback() {
        var config = new KnowFlowModuleConfiguration();
        assertThrows(IllegalStateException.class, () -> config.knowledgeDataSource("","",""));
        var erp = new com.yupi.yuaiagent.knowflow.erp.product.config.ErpMybatisPlusConfig();
        assertThrows(IllegalStateException.class, () -> erp.erpDataSource(null,""));
        var existing = new org.springframework.jdbc.datasource.DriverManagerDataSource();
        var routing = new org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource() {
            @Override protected Object determineCurrentLookupKey() { return "KNOWFLOW"; }
        };
        routing.setTargetDataSources(java.util.Map.of("KNOWFLOW", existing));
        routing.afterPropertiesSet();
        assertSame(existing, erp.erpDataSource(routing, "KNOWFLOW"));
        assertThrows(IllegalStateException.class, () -> erp.erpDataSource(routing, "UNKNOWN"));
    }
}
