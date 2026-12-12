package com.yupi.yuaiagent.rag;



import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.document.Document;

import cn.knowflow.vendor.springai.transformer.splitter.TokenTextSplitter;

import org.springframework.stereotype.Component;



import java.util.List;



/**

 * 自定义 Token 文本切分器 - RAG 文档预处理组件

 *

 * 【功能说明】

 * 1. 将长文档切分为适合向量化的小块（chunks）

 * 2. 基于 Token 数量进行切分，而非简单的字符数切分

 * 3. 提供默认切分和自定义参数切分两种方式

 *

 * 【为什么需要文档切分？】

 * - Embedding 模型限制: 大多数模型有最大输入长度限制（如 8192 tokens）

 * - 检索精度: 小块文档能更精确匹配用户查询

 * - 上下文窗口: LLM 的上下文有限，需要精选最相关的内容

 * - 成本控制: 减少每次检索返回的无关内容，降低 Token 消耗

 *

 * 【Token vs 字符切分】

 * Token 切分的优势:

 * - Embedding 模型按 Token 计费和处理，Token 切分更准确

 * - 不同语言的 Token 长度不同（中文约 1-2 字符/Token，英文约 4 字符/Token）

 * - 避免在单词/词语中间切断

 *

 * 示例:

 * "Spring Boot 是一个优秀的框架" ≈ 10 tokens

 * 同样长度的英文可能是 5-6 tokens

 *

 * 【切分参数调优指南】

 * - chunkSize: 小值 - 精确检索，可能丢失上下文; 大值 - 保留上下文，可能引入噪音; 建议值 200-500

 * - overlap: 小值 - 切分边界可能丢失信息; 大值 - 重复内容多，存储成本高; 建议值 50-100

 * - minChunkSize: 小值 - 可能产生过小的块; 大值 - 小文档不被切分; 建议值 50-100

 *

 * 【优化建议（TODO）】

 * 1. 【参数配置化】将切分参数提取到 application.yml

 * 2. 【智能切分】按语义边界（句子、段落）切分，避免切断完整语义

 * 3. 【中文优化】对于中文内容，考虑使用专门的中文分词器

 * 4. 【切分统计】记录切分后的块数、平均大小等统计信息

 * 5. 【元数据保留】切分后的块应继承原文档元数据，并添加位置信息

 *

 * @author yupi

 * @see TokenTextSplitter Spring AI 提供的 Token 切分器

 */

@Component

@Slf4j

class MyTokenTextSplitter {



    /**

     * 使用默认参数进行文档切分

     *

     * 【默认参数说明（TokenTextSplitter 默认值）】

     * - defaultChunkSize: 800 tokens - 每个块的目标大小

     * - minChunkSizeChars: 350 字符 - 最小块大小，避免过小的块

     * - minChunkLengthToSplit: 5 字符 - 小于此长度的文档不切分

     * - maxNumChunks: 10000 - 单个文档最大块数限制

     * - keepSeparator: true - 保留原文中的分隔符

     *

     * 【适用场景】

     * 通用场景，文档长度适中（1000-5000 字符）

     *

     * @param documents 待切分的文档列表

     * @return 切分后的文档块列表

     */

    public List<Document> splitDocuments(List<Document> documents) {

        TokenTextSplitter splitter = new TokenTextSplitter();

        List<Document> result = splitter.apply(documents);



        log.debug("文档切分完成: {} 个文档 → {} 个块", documents.size(), result.size());

        return result;

    }



    /**

     * 使用自定义参数进行文档切分（推荐用于精确检索场景）

     *

     * 【参数详解】

     *

     * defaultChunkSize = 200

     * 每个块的目标 Token 数量

     * - 较小的值（100-200）：适合精确检索，FAQ 类问答

     * - 较大的值（500-1000）：适合需要上下文的场景，如文章摘要

     *

     * minChunkSizeChars = 100

     * 最小块大小（字符数），同时作为块之间的重叠区域

     * - 重叠可以避免在切分边界丢失重要信息

     * - 例如：一个跨越切分边界的句子会同时出现在两个块中

     *

     * minChunkLengthToSplit = 10

     * 触发切分的最小文档长度

     * - 短于此长度的文档将保持原样，不进行切分

     * - 避免对已经很短的文档进行无意义的切分

     *

     * maxNumChunks = 5000

     * 单个文档切分后的最大块数

     * - 防止超长文档（如整本书）产生过多块

     * - 避免内存溢出和处理时间过长

     *

     * keepSeparator = true

     * 是否保留原文中的分隔符（如换行符、段落标记）

     * - 保留分隔符有助于维持文本的可读性和语义结构

     *

     * @param documents 待切分的文档列表

     * @return 切分后的文档块列表

     */

    public List<Document> splitCustomized(List<Document> documents) {

        // 构造参数：(defaultChunkSize, minChunkSizeChars, minChunkLengthToSplit, maxNumChunks, keepSeparator)

        TokenTextSplitter splitter = new TokenTextSplitter(

                200,    // 每块目标 200 个 Token，适合精确检索

                100,    // 最小 100 字符，同时作为块间重叠

                10,     // 10 字符以下的文档不切分

                5000,   // 单个文档最多切分 5000 块

                true    // 保留分隔符

        );



        List<Document> result = splitter.apply(documents);



        // 【优化建议】添加切分统计日志

        if (log.isDebugEnabled()) {

            double avgSize = result.stream()

                    .mapToInt(d -> d.getText().length())

                    .average()

                    .orElse(0);

            log.debug("文档切分完成: {} 个文档 → {} 个块, 平均块大小: {:.0f} 字符",

                    documents.size(), result.size(), avgSize);

        }



        return result;

    }



    /*

     * ==================== 扩展优化建议 ====================

     *

     * 1. 【参数配置化】从配置文件读取切分参数

     *

     *    @Value("${rag.splitter.chunk-size:200}")

     *    private int chunkSize;

     *

     *    @Value("${rag.splitter.overlap:100}")

     *    private int overlap;

     *

     * 2. 【切分结果统计】返回切分统计信息

     *

     *    public record SplitResult(

     *        List<Document> documents,

     *        int originalCount,

     *        int chunkCount,

     *        double avgChunkSize,

     *        int minChunkSize,

     *        int maxChunkSize

     *    ) {}

     *

     *    public SplitResult splitWithStats(List<Document> documents) {

     *        List<Document> result = splitCustomized(documents);

     *        IntSummaryStatistics stats = result.stream()

     *            .mapToInt(d -> d.getText().length())

     *            .summaryStatistics();

     *        return new SplitResult(result, documents.size(), result.size(),

     *            stats.getAverage(), stats.getMin(), stats.getMax());

     *    }

     *

     * 3. 【语义切分】按句子或段落边界切分

     *

     *    public List<Document> splitBySentence(List<Document> documents) {

     *        // 使用正则表达式识别句子边界

     *        Pattern sentencePattern = Pattern.compile("[。！？.!?]");

     *        // ... 实现语义感知的切分逻辑

     *    }

     *

     * 4. 【位置元数据】为每个块添加位置信息

     *

     *    private void addPositionMetadata(List<Document> chunks, Document original) {

     *        for (int i = 0; i < chunks.size(); i++) {

     *            Document chunk = chunks.get(i);

     *            chunk.getMetadata().put("chunk_index", i);

     *            chunk.getMetadata().put("total_chunks", chunks.size());

     *            chunk.getMetadata().put("source_doc_id", original.getId());

     *        }

     *    }

     *

     * 5. 【自适应切分】根据文档类型选择切分策略

     *

     *    public List<Document> splitAdaptive(Document document) {

     *        String contentType = document.getMetadata().get("content_type");

     *        return switch (contentType) {

     *            case "faq" -> splitSmallChunks(document);      // FAQ 用小块

     *            case "article" -> splitLargeChunks(document);  // 文章用大块

     *            case "code" -> splitByFunction(document);      // 代码按函数切分

     *            default -> splitCustomized(List.of(document));

     *        };

     *    }

     */

}

