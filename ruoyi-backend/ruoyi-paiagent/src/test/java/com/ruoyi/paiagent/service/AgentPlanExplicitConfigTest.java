package com.ruoyi.paiagent.service;

import com.ruoyi.paiagent.engine.model.WorkflowNode;
import com.ruoyi.paiagent.entity.LLMGlobalConfig;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AgentPlanExplicitConfigTest {
    @Test
    void missingExplicitNodeConfigurationCannotChargeDefaultProvider() {
        var service = mock(LLMGlobalConfigService.class);
        var resolver = new AgentPlanConfigResolver(service);
        WorkflowNode node = node(Map.of("configId", 42));
        assertThrows(IllegalArgumentException.class, () -> resolver.resolve(node, "video"));
        assertThrows(IllegalArgumentException.class, () -> resolver.resolveImageConfig(node));
        verify(service, never()).getDefaultConfig(anyString());
    }

    @Test
    void missingExplicitAgentPlanConfigurationCannotFallBackToNodeOrDefault() {
        var service = mock(LLMGlobalConfigService.class);
        LLMGlobalConfig valid = new LLMGlobalConfig();
        valid.setId(1L);
        when(service.getById(1L)).thenReturn(valid);
        var resolver = new AgentPlanConfigResolver(service);
        assertThrows(IllegalArgumentException.class,
                () -> resolver.resolve(node(Map.of("configId", 1, "agentPlanConfigId", 42)), "embedding"));
        verify(service, never()).getDefaultConfig(anyString());
    }

    @Test
    void legacyNodeWithoutExplicitIdStillUsesItsCompatibleDefault() {
        var service = mock(LLMGlobalConfigService.class);
        var config = new LLMGlobalConfig();
        config.setId(1L);
        config.setProvider("volcengine_agent_plan");
        config.setEmbeddingModel("offline-embedding");
        when(service.getDefaultConfig("volcengine_agent_plan")).thenReturn(config);

        var result = new AgentPlanConfigResolver(service).resolve(node(Map.of()), "embedding");

        assertEquals(1L, result.configId());
        assertEquals("offline-embedding", result.model());
    }

    private WorkflowNode node(Map<String, Object> data) {
        WorkflowNode node = new WorkflowNode();
        node.setData(data);
        return node;
    }
}
