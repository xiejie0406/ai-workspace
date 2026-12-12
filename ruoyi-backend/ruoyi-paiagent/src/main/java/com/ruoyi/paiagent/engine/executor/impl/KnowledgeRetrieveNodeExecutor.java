package com.ruoyi.paiagent.engine.executor.impl;

import com.ruoyi.paiagent.engine.model.WorkflowNode;
import com.ruoyi.paiagent.service.AgentPlanConfigResolver;
import com.ruoyi.paiagent.service.KnowledgeBaseService;
import com.ruoyi.paiagent.service.ResolvedAgentPlanConfig;
import com.ruoyi.paiagent.service.VolcengineAgentPlanClient;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component("paiagentKnowledgeRetrieveNodeExecutor")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="paiagent", name="enabled", havingValue="true")
public class KnowledgeRetrieveNodeExecutor extends AbstractAgentPlanNodeExecutor {

    private final AgentPlanConfigResolver configResolver;
    private final VolcengineAgentPlanClient agentPlanClient;
    private final KnowledgeBaseService knowledgeBaseService;

    public KnowledgeRetrieveNodeExecutor(AgentPlanConfigResolver configResolver,
                                         VolcengineAgentPlanClient agentPlanClient,
                                         KnowledgeBaseService knowledgeBaseService) {
        this.configResolver = configResolver;
        this.agentPlanClient = agentPlanClient;
        this.knowledgeBaseService = knowledgeBaseService;
    }

    @Override
    public Map<String, Object> execute(WorkflowNode node, Map<String, Object> input) throws Exception {
        // 服务代理先核验若依知识权限，拒绝时不得先发起向量模型请求。
        knowledgeBaseService.requireRuntimeReadAccess();
        String query = textValue(node, input, "query", "input");
        if (query == null) {
            throw new IllegalArgumentException("检索知识库节点缺少 query");
        }

        ResolvedAgentPlanConfig config = configResolver.resolve(node, "knowledge");
        List<Double> embedding = List.of();
        if (config.apiUrl() != null && config.apiKey() != null && config.model() != null) {
            embedding = agentPlanClient.createEmbedding(config, query);
        }

        Map<String, Object> output = knowledgeBaseService.retrieve(
                stringData(node, "knowledgeBaseId", "default"),
                query,
                embedding,
                intData(node, "topK", 5),
                doubleData(node, "scoreThreshold", 0.2)
        );
        output.put("output", output.get("context"));
        return output;
    }

    @Override
    public String getSupportedNodeType() {
        return "knowledge_retrieve";
    }
}
