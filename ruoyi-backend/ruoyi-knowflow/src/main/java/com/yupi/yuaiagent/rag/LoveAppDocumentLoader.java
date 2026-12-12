package com.yupi.yuaiagent.rag;



import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.document.Document;

import cn.knowflow.vendor.springai.reader.markdown.MarkdownDocumentReader;

import cn.knowflow.vendor.springai.reader.markdown.config.MarkdownDocumentReaderConfig;

import org.springframework.core.io.Resource;

import org.springframework.core.io.support.ResourcePatternResolver;

import org.springframework.stereotype.Component;



import java.io.IOException;

import java.util.ArrayList;

import java.util.List;



/**

 * 恋爱大师应用文档加载器

 * <p>

 * 功能说明：

 * 1. 从 classpath:document/ 目录下加载所有 Markdown 格式的知识库文档

 * 2. 使用 Spring AI 的 MarkdownDocumentReader 解析 Markdown 文件

 * 3. 自动提取文件名中的状态标签（单身/恋爱/已婚）作为元数据，用于后续过滤检索

 * 4. 支持按水平分割线自动拆分文档，便于向量化存储

 * 优化建议：

 * 4. 【支持更多格式】可扩展支持 PDF、TXT、Word 等格式的文档加载器

 *

 * @author yupi

 */

@Component

@Slf4j

public class LoveAppDocumentLoader {



    /**

     * Spring 资源解析器，用于通过通配符模式匹配和加载资源文件

     */

    private final ResourcePatternResolver resourcePatternResolver;



    /**

     * 文档资源路径模式，匹配 classpath 下 document 目录中的所有 .md 文件

     */

    private static final String DOCUMENT_PATTERN = "classpath:document/*.md";



    /**

     * 构造函数，通过依赖注入获取资源解析器

     *

     * @param resourcePatternResolver Spring 提供的资源模式解析器

     */

    public LoveAppDocumentLoader(ResourcePatternResolver resourcePatternResolver) {

        this.resourcePatternResolver = resourcePatternResolver;

    }



    /**

     * 加载多篇 Markdown 文档

     * <p>

     * 处理流程：

     * 1. 使用通配符模式匹配所有 .md 文件

     * 2. 遍历每个文件，提取文件名中的状态标签

     * 3. 配置 Markdown 解析器（按水平线分割、排除代码块和引用块）

     * 4. 将解析后的文档添加到结果列表

     * <p>

     * 元数据说明：

     * - filename: 原始文件名，用于追踪文档来源

     * - status: 状态标签（单身/恋爱/已婚），用于过滤检索

     *

     * @return 解析后的文档列表，每个 Document 包含文本内容和元数据

     */

    public List<Document> loadMarkdowns() {

        List<Document> allDocuments = new ArrayList<>();

        try {

            // 步骤1：通过通配符模式获取所有匹配的资源文件

            Resource[] resources = resourcePatternResolver.getResources(DOCUMENT_PATTERN);

            log.info("发现 {} 个 Markdown 文档待加载", resources.length);



            // 步骤2：遍历处理每个资源文件

            for (Resource resource : resources) {

                String filename = resource.getFilename();

                if (filename == null || filename.length() < 6) {

                    log.warn("文件名格式不正确，跳过: {}", resource);

                    continue;

                }



                // 步骤3：提取状态标签

                // 文件命名规范：恋爱常见问题和回答 - 单身篇.md

                // 从倒数第6个字符到倒数第4个字符提取状态（如：单身、恋爱、已婚）

                String status = filename.substring(filename.length() - 6, filename.length() - 4);



                // 步骤4：配置 Markdown 文档解析器

                MarkdownDocumentReaderConfig config = MarkdownDocumentReaderConfig.builder()

                        // 遇到水平分割线（---）时创建新文档，实现文档自动分块

                        .withHorizontalRuleCreateDocument(true)

                        // 不包含代码块内容（与恋爱咨询无关）

                        .withIncludeCodeBlock(false)

                        // 不包含引用块内容

                        .withIncludeBlockquote(false)

                        // 添加文件名元数据，便于追踪文档来源

                        .withAdditionalMetadata("filename", filename)

                        // 添加状态元数据，支持按用户状态过滤检索

                        .withAdditionalMetadata("status", status)

                        .build();



                // 步骤5：解析文档并添加到结果列表

                MarkdownDocumentReader markdownDocumentReader = new MarkdownDocumentReader(resource, config);

                List<Document> documents = markdownDocumentReader.get();

                allDocuments.addAll(documents);

                log.debug("成功加载文档: {}，解析出 {} 个文档块", filename, documents.size());

            }



            log.info("文档加载完成，共计 {} 个文档块", allDocuments.size());

        } catch (IOException e) {

            // 优化建议：考虑抛出自定义的 DocumentLoadException，让调用方决定如何处理

            log.error("Markdown 文档加载失败", e);

        }

        return allDocuments;

    }

}

