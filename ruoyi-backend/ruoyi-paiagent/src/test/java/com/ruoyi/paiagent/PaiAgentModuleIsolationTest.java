package com.ruoyi.paiagent;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

/** 验证业务模块在现有平台依赖下的启停装配；不替代 Admin 全依赖检查。 */
class PaiAgentModuleIsolationTest {
    @Test
    void disabledOrUnconfiguredModuleDoesNotActivateBusinessComponents() {
        assertInactive(Map.of());
        assertInactive(Map.of("paiagent.enabled", "false"));
    }

    @Test
    void enabledModuleWiresAllExecutorsWithPlatformDependenciesWithoutExternalServices() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("paiagent-wiring",
                    Map.of("paiagent.enabled", "true", "paiagent.mcp.enabled", "false",
                            "paiagent.minio.endpoint", "http://127.0.0.1:9000",
                            "paiagent.minio.access-key", "offline-access-key",
                            "paiagent.minio.secret-key", "offline-secret-key",
                            "paiagent.minio.bucket-name", "offline-paiagent")));
            context.registerBean("dynamicDataSource", javax.sql.DataSource.class,
                    () -> mock(javax.sql.DataSource.class));
            context.registerBean(com.ruoyi.system.secret.ManagedSecretService.class,
                    () -> mock(com.ruoyi.system.secret.ManagedSecretService.class));
            // 模拟现有 PaiFlow 的默认 Bean 名，接入模块不能覆盖它们。
            context.registerBean("workflowService", Object.class, Object::new);
            context.registerBean("workflowMapper", Object.class, Object::new);
            context.setAllowBeanDefinitionOverriding(false);
            org.springframework.boot.context.properties.ConfigurationPropertiesBindingPostProcessor.register(context);
            context.scan("com.ruoyi.paiagent");
            context.refresh();
            assertEquals(21, context.getBeansOfType(com.ruoyi.paiagent.engine.executor.NodeExecutor.class).size());
            assertNotNull(context.getBean(com.ruoyi.paiagent.engine.WorkflowEngine.class));
            assertNotNull(context.getBean(com.ruoyi.paiagent.engine.langgraph.LangGraphWorkflowEngine.class));
            assertNotNull(context.getBean(com.ruoyi.paiagent.controller.ExecutionController.class));
        }
    }

    private void assertInactive(Map<String, Object> properties) {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources()
                    .addFirst(new MapPropertySource("paiagent-isolation", properties));
            context.scan("com.ruoyi.paiagent");
            context.refresh();
            long businessBeans = java.util.Arrays.stream(context.getBeanDefinitionNames())
                    .map(context::getType)
                    .filter(type -> type != null && type.getName().startsWith("com.ruoyi.paiagent."))
                    .count();
            assertEquals(0, businessBeans,
                    "未开启 PaiAgent 时不能激活控制器、数据源、执行器或后台任务");
        }
    }
}
