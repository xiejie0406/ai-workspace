package com.ruoyi.paiagent.service;

import com.alibaba.fastjson2.JSON;
import com.ruoyi.paiagent.entity.NodeDefinition;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 节点发现协议不能继续要求用户提供流程内明文密钥。 */
class NodeDefinitionManagedConfigTest {
    @Test
    void generatedModelSchemasSelectManagedConfiguration() {
        NodeDefinitionService service = new NodeDefinitionService();
        for (String type : List.of("llm", "react_agent")) {
            var properties = JSON.parseObject(service.getByNodeType(type).getConfigSchema()).getJSONObject("properties");
            assertTrue(properties.containsKey("configId"));
            assertTrue(properties.containsKey("prompt"));
            assertFalse(properties.containsKey("apiKey"));
        }
    }

    @Test
    void discoveryNormalizesPersistedLegacySchemasWithoutLosingNodeFields() {
        NodeDefinition tts = new NodeDefinition();
        tts.setNodeType("tts");
        tts.setCategory("TOOL");
        tts.setConfigSchema("""
                {"type":"object","properties":{"apiKey":{"type":"string"},"voice":{"type":"string"}},
                 "required":["apiKey","voice"]}
                """);
        NodeDefinitionService service = spy(new NodeDefinitionService());
        doReturn(List.of(tts)).when(service).list();

        var result = service.listAllNodeDefinitions().stream()
                .filter(node -> "tts".equals(node.getNodeType())).findFirst().orElseThrow();
        var schema = JSON.parseObject(result.getConfigSchema());
        assertFalse(schema.getJSONObject("properties").containsKey("apiKey"));
        assertTrue(schema.getJSONObject("properties").containsKey("configId"));
        assertTrue(schema.getJSONObject("properties").containsKey("voice"));
        assertEquals(List.of("voice"), schema.getList("required", String.class));
    }
}
