package com.yupi.yuaiagent.rag;



import cn.knowflow.vendor.springai.chat.client.advisor.api.Advisor;

import cn.knowflow.vendor.springai.rag.advisor.RetrievalAugmentationAdvisor;

import cn.knowflow.vendor.springai.rag.retrieval.search.DocumentRetriever;

import cn.knowflow.vendor.springai.rag.retrieval.search.VectorStoreDocumentRetriever;

import cn.knowflow.vendor.springai.vectorstore.VectorStore;

import cn.knowflow.vendor.springai.vectorstore.filter.Filter;

import cn.knowflow.vendor.springai.vectorstore.filter.FilterExpressionBuilder;



/**

 * 自定义 RAG 检索增强顾问工厂

 *

 * 【功能说明】

 * 1. 创建可定制的 RAG Advisor，支持按用户状态过滤检索结果

 * 2. 整合文档检索器和上下文增强器，构建完整的 RAG 流程

 * 3. 提供细粒度的检索参数控制（相似度阈值、返回数量等）

 *

 * 【核心组件】

 * - DocumentRetriever：从向量存储中检索相关文档

 * - QueryAugmenter：将检索结果整合到查询上下文中

 * - FilterExpression：实现元数据过滤，精准匹配用户状态

 *

 * 【设计思路】

 * - 使用工厂模式，支持灵活创建不同配置的 Advisor

 * - 通过 status 参数实现个性化检索（单身/恋爱/已婚）

 * - 分离检索和生成逻辑，便于独立优化

 *

 * 【优化建议】

 * 1. 【参数配置化】将 similarityThreshold、topK 提取为方法参数或配置项

 * 2. 【多条件过滤】支持组合多个过滤条件（如 status + keywords）

 * 3. 【动态阈值】根据查询类型动态调整相似度阈值

 * 4. 【结果重排】添加 Reranker 对初步检索结果进行重排序

 * 5. 【检索策略】支持混合检索（向量 + 关键词）

 * 6. 【Builder 模式】改用 Builder 模式提供更灵活的配置方式

 * 7. 【日志追踪】添加检索过程的日志记录，便于调试

 *

 * @author yupi

 */

public class LoveAppRagCustomAdvisorFactory {



    /**

     * 默认相似度阈值

     * 取值范围 0-1，越高表示匹配要求越严格

     * 优化建议：根据实际检索效果调整，建议范围 0.3-0.7

     */

    private static final double DEFAULT_SIMILARITY_THRESHOLD = 0.5;



    /**

     * 默认返回文档数量

     * 返回 Top-K 最相似的文档

     * 优化建议：根据上下文窗口大小和文档长度调整

     */

    private static final int DEFAULT_TOP_K = 3;



    /**

     * 创建自定义的 RAG 检索增强顾问

     *

     * 【处理流程】

     * 1. 构建元数据过滤表达式（按用户状态过滤）

     * 2. 创建向量存储文档检索器（配置过滤、阈值、数量）

     * 3. 组装 RetrievalAugmentationAdvisor（整合检索器和增强器）

     *

     * 【使用示例】

     * Advisor advisor = LoveAppRagCustomAdvisorFactory

     *     .createLoveAppRagCustomAdvisor(vectorStore, "单身");

     *

     * chatClient.prompt()

     *     .user("如何认识新朋友？")

     *     .advisors(advisor)

     *     .call();

     *

     * @param vectorStore 向量存储实例，包含已索引的知识库文档

     * @param status      用户状态（单身/恋爱/已婚），用于过滤相关文档

     * @return 配置完成的 RAG Advisor，可直接应用于 ChatClient

     */

    public static Advisor createLoveAppRagCustomAdvisor(VectorStore vectorStore, String status) {

        // 步骤1：构建元数据过滤表达式

        // 通过 FilterExpressionBuilder 创建过滤条件

        // eq("status", status) 表示只检索 metadata.status == status 的文档

        // 支持的操作符：eq, ne, gt, gte, lt, lte, in, nin, and, or

        Filter.Expression expression = new FilterExpressionBuilder()

                .eq("status", status)

                .build();



        // 步骤2：创建向量存储文档检索器

        // VectorStoreDocumentRetriever 负责从向量存储中检索相关文档

        DocumentRetriever documentRetriever = VectorStoreDocumentRetriever.builder()

                // 指定向量存储

                .vectorStore(vectorStore)

                // 设置过滤条件，只返回特定状态的文档

                // 优化建议：支持动态组合多个过滤条件

                .filterExpression(expression)

                // 相似度阈值：低于此值的文档不返回

                // 0.5 表示中等匹配度要求，可根据实际效果调整

                .similarityThreshold(DEFAULT_SIMILARITY_THRESHOLD)

                // Top-K：返回最相似的 K 个文档

                // 3 适合中等长度的上下文窗口

                .topK(DEFAULT_TOP_K)

                .build();



        // 步骤3：组装 RAG Advisor

        // RetrievalAugmentationAdvisor 整合检索和生成流程

        return RetrievalAugmentationAdvisor.builder()

                // 配置文档检索器

                .documentRetriever(documentRetriever)

                // 配置查询增强器（处理空结果等情况）

                .queryAugmenter(LoveAppContextualQueryAugmenterFactory.createInstance())

                // 优化建议：添加文档后处理器

                // .documentPostProcessor(docs -> rerank(docs))

                .build();

    }



    /**

     * 【优化建议】使用 Builder 模式提供更灵活的配置

     *

     * 示例实现：

     * public static Builder builder(VectorStore vectorStore) {

     *     return new Builder(vectorStore);

     * }

     *

     * public static class Builder {

     *     private VectorStore vectorStore;

     *     private String status;

     *     private double similarityThreshold = 0.5;

     *     private int topK = 3;

     *

     *     public Builder status(String status) { ... }

     *     public Builder similarityThreshold(double threshold) { ... }

     *     public Builder topK(int k) { ... }

     *     public Advisor build() { ... }

     * }

     *

     * // 使用示例：

     * Advisor advisor = LoveAppRagCustomAdvisorFactory.builder(vectorStore)

     *     .status("单身")

     *     .similarityThreshold(0.6)

     *     .topK(5)

     *     .build();

     */

}

