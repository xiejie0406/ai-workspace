package com.yupi.yuaiagent.rag;



import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.chat.client.ChatClient;

import cn.knowflow.vendor.springai.chat.model.ChatModel;

import cn.knowflow.vendor.springai.rag.Query;

import cn.knowflow.vendor.springai.rag.preretrieval.query.transformation.QueryTransformer;

import cn.knowflow.vendor.springai.rag.preretrieval.query.transformation.RewriteQueryTransformer;

import org.springframework.stereotype.Component;



import java.util.Map;

import java.util.concurrent.ConcurrentHashMap;



/**

 * 查询重写器 - RAG 预检索阶段的查询优化组件

 * 使用 LLM 对用户原始查询进行重写和优化，提高向量检索的匹配度和召回率

 *

 * TODO 根据业务领域定制重写 Prompt

 * TODO 对相同或相似的查询进行缓存优化

 * TODO 简单查询（如关键词搜索）条件跳过重写

 * TODO 记录重写前后查询，评估重写效果

 *

 * @author yupi

 * @see RewriteQueryTransformer Spring AI 提供的查询重写转换器

 */

@Component

@Slf4j

public class QueryRewriter {



    /**

     * 查询转换器，基于 RewriteQueryTransformer 实现

     */

    private final QueryTransformer queryTransformer;



    /**

     * 查询重写缓存，避免重复调用 LLM

     * TODO 可使用 Caffeine/Guava Cache 添加过期时间和容量限制

     */

    private final Map<String, String> rewriteCache = new ConcurrentHashMap<>();



    /**

     * 是否启用缓存

     * TODO 提取到配置文件: rag.query-rewrite.cache-enabled=true

     */

    private static final boolean CACHE_ENABLED = true;



    /**

     * 缓存最大容量

     * TODO 提取到配置文件: rag.query-rewrite.cache-max-size=1000

     */

    private static final int CACHE_MAX_SIZE = 1000;



    /**

     * 构造函数，初始化查询重写器

     *

     * @param dashscopeChatModel 阿里云 DashScope 聊天模型

     */

    public QueryRewriter(ChatModel dashscopeChatModel) {

        ChatClient.Builder builder = ChatClient.builder(dashscopeChatModel);



        queryTransformer = RewriteQueryTransformer.builder()

                .chatClientBuilder(builder)

                .build();



        log.info("查询重写器初始化完成");

    }



    /**

     * 执行查询重写

     * 注意：此方法会同步调用 LLM API，可能有 500ms-2s 延迟

     *

     * @param prompt 用户原始查询

     * @return 重写后的查询文本

     */

    public String doQueryRewrite(String prompt) {

        // 检查缓存

        if (CACHE_ENABLED && rewriteCache.containsKey(prompt)) {

            log.debug("查询重写命中缓存: {}", prompt);

            return rewriteCache.get(prompt);

        }



        Query query = new Query(prompt);

        Query transformedQuery = queryTransformer.transform(query);

        String rewrittenQuery = transformedQuery.text();



        log.debug("查询重写: '{}' → '{}'", prompt, rewrittenQuery);



        // 缓存重写结果

        if (CACHE_ENABLED) {

            if (rewriteCache.size() >= CACHE_MAX_SIZE) {

                log.info("查询重写缓存已满，清空缓存");

                rewriteCache.clear();

            }

            rewriteCache.put(prompt, rewrittenQuery);

        }



        return rewrittenQuery;

    }



    /**

     * 执行查询重写（带降级处理）

     * 当 LLM 调用失败时，降级返回原始查询，确保系统可用性

     *

     * @param prompt 用户原始查询

     * @return 重写后的查询，失败时返回原始查询

     */

    public String doQueryRewriteWithFallback(String prompt) {

        try {

            return doQueryRewrite(prompt);

        } catch (Exception e) {

            log.warn("查询重写失败，使用原始查询: {} - 错误: {}", prompt, e.getMessage());

            return prompt;

        }

    }



    /**

     * 清空查询重写缓存

     * 可用于知识库更新后刷新缓存

     */

    public void clearCache() {

        rewriteCache.clear();

        log.info("查询重写缓存已清空");

    }



    /**

     * 获取缓存统计信息

     *

     * @return 当前缓存大小

     */

    public int getCacheSize() {

        return rewriteCache.size();

    }

}

