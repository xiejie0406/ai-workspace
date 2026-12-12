package com.yupi.yuaiagent.rag;



import cn.knowflow.vendor.alibabaai.dashscope.api.DashScopeApi;

import cn.knowflow.vendor.alibabaai.dashscope.rag.DashScopeDocumentRetriever;

import cn.knowflow.vendor.alibabaai.dashscope.rag.DashScopeDocumentRetrieverOptions;

import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.chat.client.advisor.api.Advisor;

import cn.knowflow.vendor.springai.rag.advisor.RetrievalAugmentationAdvisor;

import cn.knowflow.vendor.springai.rag.retrieval.search.DocumentRetriever;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.context.annotation.Bean;

import org.springframework.context.annotation.Configuration;



/**

 * 阿里云百炼知识库 RAG Advisor 配置类

 *

 * 【功能说明】

 * 集成阿里云 DashScope 百炼平台的知识库服务，实现云端 RAG（检索增强生成）能力。

 * 这是本地向量存储（SimpleVectorStore/PgVector）的云端替代方案。

 *

 * 【架构位置】

 * 用户查询 → ChatClient

 *              ├── MessageChatMemoryAdvisor (对话记忆)

 *              ├── MyLoggerAdvisor (日志记录)

 *              └── loveAppRagCloudAdvisor (本类创建) ← 云端知识库检索

 *                      │

 *                      ▼

 *              DashScope 百炼平台 API

 *                      │

 *                      ▼

 *              云端知识库索引 "恋爱大师"

 *

 * 【与本地向量存储对比】

 * - 运维成本: 云知识库（本类）低（免运维），本地向量存储高（需维护数据库）

 * - 数据安全: 云知识库（本类）存储在阿里云，本地向量存储本地存储可控

 * - 扩展性: 云知识库（本类）自动扩缩容，本地向量存储需手动扩容

 * - 成本模式: 云知识库（本类）按 API 调用计费，本地向量存储按资源（服务器/数据库）计费

 * - 自定义能力: 云知识库（本类）较弱，本地向量存储完全可控

 * - 离线使用: 云知识库（本类）不支持，本地向量存储支持

 *

 * 【使用前提】

 * 1. 开通阿里云 DashScope 服务: https://dashscope.console.aliyun.com

 * 2. 在百炼平台创建知识库: https://bailian.console.aliyun.com

 * 3. 上传知识库文档（支持 PDF、Word、Markdown、TXT 等格式）

 * 4. 配置 API Key: spring.ai.dashscope.api-key=sk-xxx

 *

 * 【百炼平台知识库创建步骤】

 * 1. 登录百炼平台控制台

 * 2. 进入「知识库管理」→「新建知识库」

 * 3. 填写知识库名称（如 "恋爱大师"，需与代码中 KNOWLEDGE_INDEX 一致）

 * 4. 上传文档，等待索引构建完成

 * 5. 在「知识库详情」中获取索引 ID

 *

 * 【优化建议（TODO）】

 * 1. 【索引名配置化】将 KNOWLEDGE_INDEX 提取到配置文件

 * 2. 【多知识库支持】根据用户问题类型路由到不同知识库

 * 3. 【检索参数配置】支持配置 topK、相似度阈值等参数

 * 4. 【异常处理】添加 API 调用失败时的降级处理（如切换到本地向量库）

 * 5. 【健康检查】定期检查知识库服务可用性

 * 6. 【成本监控】记录 API 调用次数和费用

 * 7. 【缓存机制】对热门查询结果进行本地缓存

 *

 * @author yupi

 * @see LoveAppVectorStoreConfig 本地向量存储配置（开发环境推荐）

 * @see PgVectorVectorStoreConfig PgVector 向量存储配置（生产环境推荐）

 */

@org.springframework.context.annotation.Lazy
@Configuration
@Slf4j

public class LoveAppRagCloudAdvisorConfig {



    @Value("${knowflow.ai.api-key:}")

    private String dashScopeApiKey;



    /**

     * 知识库索引名称

     */

    private static final String KNOWLEDGE_INDEX = "Ai智能体";



    /**

     * 创建阿里云知识库 RAG Advisor Bean

     *

     * 【处理流程】

     * 1. 初始化 DashScope API 客户端（使用 API Key 认证）

     * 2. 创建云端文档检索器（指定知识库索引）

     * 3. 组装 RetrievalAugmentationAdvisor

     *

     * 【工作原理】

     * 用户查询 "如何表白"

     *     │

     *     ▼

     * DashScopeDocumentRetriever.retrieve(query)

     *     │

     *     ▼

     * 百炼平台 API → 返回相关文档片段

     *     │

     *     ▼

     * RetrievalAugmentationAdvisor 将文档注入 Prompt

     *     │

     *     ▼

     * LLM 基于检索到的知识生成回答

     *

     * @return 配置完成的云端 RAG Advisor

     */

    @Bean

    public Advisor loveAppRagCloudAdvisor() {

        // 步骤1：初始化 DashScope API 客户端

        DashScopeApi dashScopeApi = DashScopeApi.builder()

                .apiKey(dashScopeApiKey)

                // 【优化建议】支持自定义 endpoint（私有化部署场景）

                // .baseUrl("https://your-private-endpoint.aliyuncs.com")

                .build();



        // 步骤2：创建云端文档检索器

        // DashScopeDocumentRetriever 封装了百炼平台的知识库检索 API

        DocumentRetriever dashScopeDocumentRetriever = new DashScopeDocumentRetriever(

                dashScopeApi,

                DashScopeDocumentRetrieverOptions.builder()

                        // 指定知识库索引名（需在百炼平台预先创建）

                        .withIndexName(KNOWLEDGE_INDEX)

                        // 【优化建议】添加检索参数配置

                        // .withTopK(5)                    // 返回 Top 5 相关文档

                        // .withSimilarityThreshold(0.5)   // 相似度阈值，过滤低质量结果

                        // .withEnableRerank(true)         // 启用重排序，提高结果质量

                        .build()

        );



        log.info("初始化阿里云知识库 RAG Advisor 成功，知识库索引: {}", KNOWLEDGE_INDEX);



        // 步骤3：组装 RAG Advisor

        // RetrievalAugmentationAdvisor 是 Spring AI 的 RAG 实现

        // 它会自动将检索到的文档注入到 Prompt 中

        return RetrievalAugmentationAdvisor.builder()

                .documentRetriever(dashScopeDocumentRetriever)

                // 【优化建议】添加自定义查询增强器

                // .queryAugmenter(LoveAppContextualQueryAugmenterFactory.createInstance())

                .build();

    }



    /*

     * ==================== 扩展优化建议 ====================

     *

     * 1. 【多知识库支持】

     *

     *    @Value("${rag.cloud.index-names:恋爱大师,心理咨询,情感专家}")

     *    private List<String> indexNames;

     *

     *    @Bean

     *    public Map<String, Advisor> multiKnowledgeBaseAdvisors() {

     *        return indexNames.stream()

     *            .collect(Collectors.toMap(

     *                name -> name,

     *                name -> createAdvisorForIndex(name)

     *            ));

     *    }

     *

     * 2. 【健康检查】

     *

     *    @Scheduled(fixedRate = 60000)

     *    public void checkKnowledgeBaseHealth() {

     *        try {

     *            var result = dashScopeDocumentRetriever.retrieve(new Query("健康检查"));

     *            log.debug("知识库服务健康检查通过，返回 {} 条结果", result.size());

     *        } catch (Exception e) {

     *            log.error("知识库服务异常: {}", e.getMessage());

     *            // 可发送告警通知

     *        }

     *    }

     *

     * 3. 【降级处理】

     *

     *    @Bean

     *    @Primary

     *    public Advisor loveAppRagAdvisorWithFallback(

     *            @Qualifier("loveAppRagCloudAdvisor") Advisor cloudAdvisor,

     *            @Qualifier("loveAppVectorStore") VectorStore localStore) {

     *        return new FallbackRagAdvisor(cloudAdvisor, localStore);

     *    }

     *

     * 4. 【缓存机制】

     *

     *    @Bean

     *    public CachingDocumentRetriever cachedRetriever(DocumentRetriever delegate) {

     *        return new CachingDocumentRetriever(delegate,

     *            CacheBuilder.newBuilder()

     *                .maximumSize(1000)

     *                .expireAfterWrite(Duration.ofMinutes(30))

     *                .build());

     *    }

     */

}

