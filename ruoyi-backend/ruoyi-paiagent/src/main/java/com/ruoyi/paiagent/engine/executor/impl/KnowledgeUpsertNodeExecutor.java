package com.ruoyi.paiagent.engine.executor.impl;

import com.ruoyi.paiagent.engine.model.WorkflowNode;
import com.ruoyi.paiagent.service.AgentMemoryService;
import com.ruoyi.paiagent.service.AgentPlanConfigResolver;
import com.ruoyi.paiagent.service.KnowledgeBaseService;
import com.ruoyi.paiagent.service.ResolvedAgentPlanConfig;
import com.ruoyi.paiagent.service.VolcengineAgentPlanClient;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component("paiagentKnowledgeUpsertNodeExecutor")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="paiagent", name="enabled", havingValue="true")
public class KnowledgeUpsertNodeExecutor extends AbstractAgentPlanNodeExecutor {

    private final AgentPlanConfigResolver configResolver;
    private final VolcengineAgentPlanClient agentPlanClient;
    private final KnowledgeBaseService knowledgeBaseService;
    private final AgentMemoryService memoryService;

    public KnowledgeUpsertNodeExecutor(AgentPlanConfigResolver configResolver,
                                       VolcengineAgentPlanClient agentPlanClient,
                                       KnowledgeBaseService knowledgeBaseService,
                                       AgentMemoryService memoryService) {
        this.configResolver = configResolver;
        this.agentPlanClient = agentPlanClient;
        this.knowledgeBaseService = knowledgeBaseService;
        this.memoryService = memoryService;
    }

    @Override
    public Map<String, Object> execute(WorkflowNode node, Map<String, Object> input) throws Exception {
        knowledgeBaseService.requireRuntimeWriteAccess();
        String content = textValue(node, input, "content", "output");
        if (content == null) {
            throw new IllegalArgumentException("写入知识库节点缺少 content");
        }

        ResolvedAgentPlanConfig config = configResolver.resolve(node, "knowledge");
        List<Double> embedding = List.of();
        if (config.apiUrl() != null && config.apiKey() != null && config.model() != null) {
            embedding = agentPlanClient.createEmbedding(config, content);
        }

        Map<String, Object> output = knowledgeBaseService.upsert(
                stringData(node, "knowledgeBaseId", "default"),
                stringData(node, "title", null),
                content,
                stringData(node, "sourceUrl", null),
                memoryService.splitTags(stringData(node, "tags", "")),
                embedding,
                config.model()
        );
        output.put("output", output.get("contentId"));
        return output;
    }

    @Override
    public String getSupportedNodeType() {
        return "knowledge_upsert";
    }
}
