package com.ruoyi.mixun.verification;

import java.util.Arrays;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 在没有数据库、Redis或原线上配置的环境中验证默认隔离，禁止靠外部服务使测试通过。 */
class MixunDisabledIsolationTest {
    @Test
    void missingSwitchDoesNotRegisterBusinessOrInfrastructure() {
        verifyDisabled(Map.of());
    }

    @Test
    void explicitFalseDoesNotRegisterBusinessOrInfrastructure() {
        verifyDisabled(Map.of("mixun.enabled", "false"));
    }

    private void verifyDisabled(Map<String, Object> properties) {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources()
                    .addFirst(new MapPropertySource("isolatedMixunTest", properties));
            context.scan("com.ruoyi.mixun");
            context.refresh();
            var leaked = Arrays.stream(context.getBeanDefinitionNames())
                    .filter(name -> !name.startsWith("org.springframework."))
                    .toList();
            assertTrue(leaked.isEmpty(), () -> "关闭密询后仍装配业务对象：" + leaked);
            assertEquals(0, context.getBeansOfType(DataSource.class).size(),
                    "关闭模块不能创建或回退到另一套数据源");
        }
    }
}
