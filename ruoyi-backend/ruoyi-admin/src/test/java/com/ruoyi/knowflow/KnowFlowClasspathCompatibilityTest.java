package com.ruoyi.knowflow;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import com.yupi.yuaiagent.config.KnowFlowAiConfiguration;

/** 使用admin的真实依赖图，只构造本地对象；不启动若依、不访问数据库或模型。 */
class KnowFlowClasspathCompatibilityTest {
    @Test void bothSpringAiVersionsKeepDistinctTypeIdentity() throws Exception {
        Class<?> paiAgent = Class.forName("org.springframework.ai.chat.model.ChatModel");
        Class<?> knowFlow = Class.forName("cn.knowflow.vendor.springai.chat.model.ChatModel");
        assertNotEquals(paiAgent, knowFlow);
        assertFalse(paiAgent.isAssignableFrom(knowFlow));
        assertFalse(knowFlow.isAssignableFrom(paiAgent));
        assertFalse(Class.forName("cn.knowflow.vendor.alibabaai.dashscope.chat.DashScopeChatModel")
                .getName().startsWith("com.ruoyi"));
    }

    @Test void disabledModuleDoesNotRegisterBusinessConnectionsOrModels() {
        new ApplicationContextRunner().withUserConfiguration(KnowFlowModuleConfiguration.class)
                .withPropertyValues("knowflow.enabled=false")
                .run(context -> {
                    assertNull(context.getStartupFailure());
                    assertFalse(context.containsBean("erpDataSource"));
                    assertFalse(context.containsBean("knowflowKnowledgeDataSource"));
                    assertFalse(context.containsBean("dashscopeChatModel"));
                    assertFalse(context.containsBean("toolCallbackProvider"));
                });
    }

    @Test void explicitPrivateModelsConstructWithoutCallingProvider() {
        new ApplicationContextRunner().withUserConfiguration(KnowFlowAiConfiguration.class)
                .withPropertyValues("knowflow.ai.api-key=offline-test-not-a-real-credential", "knowflow.mcp.enabled=false")
                .run(context -> {
                    assertNull(context.getStartupFailure());
                    Object model = context.getBean("dashscopeChatModel");
                    assertInstanceOf(cn.knowflow.vendor.springai.chat.model.ChatModel.class, model);
                    assertFalse(org.springframework.ai.chat.model.ChatModel.class.isInstance(model));
                    assertNotNull(context.getBean("dashscopeEmbeddingModel"));
                    assertNotNull(new KnowFlowAiConfiguration().ollamaChatModel("http://127.0.0.1:9", "offline-model"));
                    assertEquals(0, context.getBean("toolCallbackProvider", cn.knowflow.vendor.springai.tool.ToolCallbackProvider.class)
                            .getToolCallbacks().length);
                    // 基础应用构造包含ChatClient/记忆/提示模板，检验重定位后的资源与普通依赖闭合。
                    assertNotNull(new com.yupi.yuaiagent.app.LoveApp((cn.knowflow.vendor.springai.chat.model.ChatModel) model));
                });
    }
}
