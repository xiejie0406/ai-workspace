package com.yupi.yuaiagent.demo.rag;



import com.yupi.yuaiagent.rag.LoveAppDocumentLoader;

import com.yupi.yuaiagent.rag.MyKeywordEnricher;

import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.Parameter;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import cn.knowflow.vendor.springai.document.Document;
import cn.knowflow.vendor.springai.vectorstore.SearchRequest;
import cn.knowflow.vendor.springai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.*;



import java.util.HashMap;

import java.util.List;

import java.util.Map;

import java.util.stream.Collectors;



/**

 * RAG 知识库学习示例控制器

 * RAG (Retrieval-Augmented Generation) 检索增强生成：

 * 1. 加载文档 → 分割 → 向量化 → 存储到向量库

 * 2. 用户查询 → 向量化 → 相似度检索 → 获取相关文档

 * 3. 将相关文档作为上下文，让 AI 生成回答

 *

 * @author yupi

 */

@Slf4j

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/demo/rag")
@ConditionalOnProperty(name = "app.rag.demo.enabled", havingValue = "true")
@ConditionalOnBean(VectorStore.class)
@Tag(name = "RAG 知识库示例", description = "检索增强生成功能演示")
public class RagDemoController {


    @Resource

    private LoveAppDocumentLoader loveAppDocumentLoader;



    @Resource

    private MyKeywordEnricher myKeywordEnricher;

    // 使用 PgVector 向量库（PostgreSQL + pgvector）
    @Resource
    private ObjectProvider<VectorStore> pgVectorVectorStoreProvider;


    // 内存向量库（开发调试用，当前已禁用）

    // @Resource

    // private VectorStore loveAppVectorStore;



    // ==================== 1. 文档加载 ====================



    /**

     * 加载恋爱知识库文档到 PgVector

     * 

     * 完整处理流程：

     * 1. 加载文档：从 resources/document/ 目录读取 Markdown 文件

     * 2. 关键词增强：使用 AI 提取关键词，添加到文档元数据

     * 3. 向量化存储：将处理后的文档添加到 PgVector 向量库

     * 

     * 注意：关键词增强会调用 AI API，产生费用

     */

    @Operation(summary = "加载知识库文档", description = "将 Markdown 文档处理后加载到 PgVector 向量库")

    @PostMapping("/documents/load")

    public Map<String, Object> loadDocuments() {

        Map<String, Object> result = new HashMap<>();



        try {

            long startTime = System.currentTimeMillis();

            

            // 步骤1：加载知识库文档

            log.info("开始加载知识库文档...");

            List<Document> documentList = loveAppDocumentLoader.loadMarkdowns();

            log.info("加载了 {} 个文档", documentList.size());

            

            // 步骤2：关键词增强（可选，会产生 API 费用）

            log.info("正在进行关键词增强...");

            List<Document> enrichedDocuments = myKeywordEnricher.enrichDocuments(documentList);

            log.info("关键词增强完成，处理了 {} 个文档", enrichedDocuments.size());

            

            // 步骤3：将处理后的文档添加到 PgVector 向量存储
            log.info("正在向量化并存储文档到 PgVector...");
            VectorStore pgVectorVectorStore = getPgVectorVectorStore();
            pgVectorVectorStore.add(enrichedDocuments);
            

            long duration = System.currentTimeMillis() - startTime;



            result.put("success", true);

            result.put("message", "文档加载成功");

            result.put("documentCount", enrichedDocuments.size());

            result.put("duration", duration + "ms");

            log.info("知识库文档加载成功，共 {} 个文档，耗时: {}ms", enrichedDocuments.size(), duration);

        } catch (Exception e) {

            result.put("success", false);

            result.put("error", e.getMessage());

            log.error("知识库文档加载失败", e);

        }



        return result;

    }

    





    // ==================== 2. 相似度检索 ====================



    /**

     * 功能：根据用户查询，从向量库中检索相似的文档

     */

    @Operation(summary = "相似度检索", description = "根据查询从知识库中检索相关文档")

    @GetMapping("/search")

    public Map<String, Object> searchDocuments(

            @Parameter(description = "查询内容", example = "如何追求女生")

            @RequestParam(defaultValue = "如何追求女生") String query,

            @Parameter(description = "返回结果数量", example = "5")

            @RequestParam(defaultValue = "5") int topK) {



        Map<String, Object> result = new HashMap<>();



        try {

            // 构建检索请求

            SearchRequest searchRequest = SearchRequest.builder()
                    .query(query)
                    .topK(topK)
                    .build();

            // 执行检索
            VectorStore pgVectorVectorStore = getPgVectorVectorStore();
            List<Document> documents = pgVectorVectorStore.similaritySearch(searchRequest);


            // 转换结果

            List<Map<String, Object>> docList = documents.stream()

                    .map(doc -> {

                        Map<String, Object> docMap = new HashMap<>();

                        docMap.put("content", doc.getText());

                        docMap.put("metadata", doc.getMetadata());

                        return docMap;

                    })

                    .collect(Collectors.toList());



            result.put("success", true);

            result.put("query", query);

            result.put("count", documents.size());

            result.put("documents", docList);



            log.info("相似度检索完成，查询: {}, 结果数: {}", query, documents.size());

        } catch (Exception e) {

            result.put("success", false);

            result.put("error", e.getMessage());

            log.error("相似度检索失败", e);

        }


        return result;
    }

    private VectorStore getPgVectorVectorStore() {
        VectorStore vectorStore = pgVectorVectorStoreProvider.getIfAvailable();
        if (vectorStore == null) {
            throw new IllegalStateException("PgVector VectorStore 未配置，请开启 app.rag.pgvector.enabled 或关闭 RAG Demo。");
        }
        return vectorStore;
    }

}
