package com.ruoyi.paiagent.engine.executor.impl;

import com.ruoyi.paiagent.engine.llm.ChatClientFactory;
import com.ruoyi.paiagent.engine.llm.PromptTemplateService;
import com.ruoyi.paiagent.engine.model.WorkflowNode;
import com.ruoyi.paiagent.entity.LLMGlobalConfig;
import com.ruoyi.paiagent.service.AgentPlanConfigResolver;
import com.ruoyi.paiagent.service.KnowledgeBaseService;
import com.ruoyi.paiagent.service.LLMGlobalConfigService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** 若依新增资源鉴权不能被原模型上下文的容错逻辑吞掉，拒绝后不得消费模型。 */
class LlmResourceAuthorizationTest {
    @Test
    void deniedKnowledgeReadStopsBeforeModelRequest() {
        var factory = mock(ChatClientFactory.class);
        var knowledge = mock(KnowledgeBaseService.class);
        when(knowledge.searchRuntime(eq("kb-1"), anyString(), anyInt(), anyDouble()))
                .thenThrow(new AccessDeniedException("知识库不可用"));
        var executor = executor(factory);
        ReflectionTestUtils.setField(executor, "knowledgeBaseService", knowledge);
        var node = node(Map.of("configId", 1L, "prompt", "回答问题", "knowledgeBaseId", "kb-1"));

        assertThrows(AccessDeniedException.class, () -> executor.execute(node, Map.of("input", "查询")));
        verifyNoInteractions(factory);
    }

    @Test
    void missingIdentityInMemoryRecallStopsBeforeModelRequest() {
        var factory = mock(ChatClientFactory.class);
        var resolver = mock(AgentPlanConfigResolver.class);
        when(resolver.resolve(any(), eq("memory")))
                .thenThrow(new AuthenticationCredentialsNotFoundException("需要若依身份"));
        var executor = executor(factory);
        ReflectionTestUtils.setField(executor, "agentPlanConfigResolver", resolver);
        var node = node(Map.of("configId", 1L, "prompt", "回答问题", "memoryEnabled", true));

        assertThrows(AuthenticationCredentialsNotFoundException.class,
                () -> executor.execute(node, Map.of("input", "查询")));
        verifyNoInteractions(factory);
    }

    private OpenAINodeExecutor executor(ChatClientFactory factory) {
        var config = new LLMGlobalConfig();
        config.setProvider("openai");
        config.setApiUrl("https://example.invalid");
        config.setApiKey("offline-test-key");
        config.setModel("offline-test-model");
        var configs = mock(LLMGlobalConfigService.class);
        when(configs.getById(1L)).thenReturn(config);
        var executor = new OpenAINodeExecutor();
        ReflectionTestUtils.setField(executor, "llmGlobalConfigService", configs);
        ReflectionTestUtils.setField(executor, "promptTemplateService", new PromptTemplateService());
        ReflectionTestUtils.setField(executor, "chatClientFactory", factory);
        return executor;
    }

    private WorkflowNode node(Map<String, Object> data) {
        var node = new WorkflowNode();
        node.setId("model-1");
        node.setType("openai");
        node.setData(data);
        return node;
    }
}
