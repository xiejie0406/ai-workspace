package com.yupi.yuaiagent.rag;



import jakarta.annotation.Resource;

import cn.knowflow.vendor.springai.chat.model.ChatModel;

import cn.knowflow.vendor.springai.document.Document;

import cn.knowflow.vendor.springai.model.transformer.KeywordMetadataEnricher;

import org.springframework.stereotype.Component;



import java.util.List;



/**

 * 基于 AI 的文档元信息增强器

 *

 * 功能说明：

 * 1. 使用大语言模型自动提取文档的关键词

 * 2. 将提取的关键词作为元数据添加到文档中

 * 3. 关键词可用于混合检索（向量检索 + 关键词匹配）

 *

 * 工作原理：

 * - KeywordMetadataEnricher 会调用 ChatModel 分析每个文档内容

 * - 通过 Prompt 引导模型提取指定数量的关键词

 * - 关键词被存储在文档的 metadata 中，key 为 "excerpt_keywords"

 *

 * 设计思路：

 * - 关键词增强可以提升检索的召回率，特别是对于专业术语

 * - 适合与向量相似度检索配合使用，实现混合检索

 *

 * 优化建议：

 * 1. 【关键词数量可配置】当前固定为5个，建议根据文档类型动态调整

 * 2. 【批量处理优化】当前逐个处理文档，对于大量文档建议批量调用 API 减少请求次数

 * 3. 【缓存机制】对于已处理过的文档，可缓存其关键词，避免重复调用 AI

 * 4. 【自定义 Prompt】可自定义关键词提取的 Prompt，针对特定领域优化

 * 5. 【成本控制】每次调用都会消耗 Token，建议添加开关控制是否启用

 * 6. 【异步处理】关键词提取可以异步执行，避免阻塞应用启动

 * 7. 【质量验证】可添加关键词质量检查，过滤无意义的关键词

 *

 * @author yupi

 */

@Component

public class MyKeywordEnricher {



    /**

     * 阿里云 DashScope 聊天模型

     * 用于调用大语言模型提取文档关键词

     */

    @Resource

    private ChatModel dashscopeChatModel;



    /**

     * 每个文档提取的关键词数量

     * 优化建议：建议提取为配置项，如 @Value("${rag.keyword.count:5}")

     */

    private static final int KEYWORD_COUNT = 5;



    /**

     * 为文档列表批量添加关键词元信息

     *

     * 处理流程：

     * 1. 创建 KeywordMetadataEnricher 实例

     * 2. 遍历每个文档，调用 AI 提取关键词

     * 3. 将关键词作为 "excerpt_keywords" 元数据添加到文档

     *

     * 注意事项：

     * - 此操作会产生 API 调用费用（每个文档一次调用）

     * - 对于大量文档，处理时间可能较长

     * - 建议在应用启动时一次性处理，或使用异步方式

     *

     * @param documents 待增强的文档列表

     * @return 添加了关键词元数据的文档列表

     */

    public List<Document> enrichDocuments(List<Document> documents) {

        // 创建关键词元数据增强器

        // 参数1：用于提取关键词的聊天模型

        // 参数2：每个文档提取的关键词数量

        KeywordMetadataEnricher keywordMetadataEnricher =

                new KeywordMetadataEnricher(dashscopeChatModel, KEYWORD_COUNT);



        // 应用增强器处理所有文档

        // 内部会遍历每个文档，调用 AI 提取关键词并添加到元数据

        return keywordMetadataEnricher.apply(documents);

    }



    /**

     * 【优化建议】添加带进度回调的增强方法

     * 适用于大量文档处理时展示进度

     *

     * 示例实现：

     * public List<Document> enrichDocumentsWithProgress(

     *         List<Document> documents,

     *         Consumer<Integer> progressCallback) {

     *     List<Document> result = new ArrayList<>();

     *     for (int i = 0; i < documents.size(); i++) {

     *         result.add(enrichSingleDocument(documents.get(i)));

     *         progressCallback.accept((i + 1) * 100 / documents.size());

     *     }

     *     return result;

     * }

     */

}

