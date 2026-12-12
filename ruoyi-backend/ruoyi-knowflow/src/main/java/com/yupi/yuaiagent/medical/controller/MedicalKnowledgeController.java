package com.yupi.yuaiagent.medical.controller;

import com.yupi.yuaiagent.medical.loader.MedicalDocumentLoader;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import cn.knowflow.vendor.springai.document.Document;
import cn.knowflow.vendor.springai.vectorstore.SearchRequest;
import cn.knowflow.vendor.springai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 医疗知识库管理控制器
 * 
 * 提供知识库的上传、检索和管理功能
 * 
 * @author yupi
 */
@Slf4j
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/medical/knowledge")
@Tag(name = "医疗知识库管理", description = "医学文档的上传和管理")

public class MedicalKnowledgeController {
    
    @Resource
    private MedicalDocumentLoader documentLoader;
    
    @Autowired(required = false)
    @Qualifier("medicalVectorStore")
    private VectorStore medicalVectorStore;
    
    /** 文档上传目录 */
    private static final String UPLOAD_DIR = "medical-docs/upload/";
    
    /**
     * 加载系统内置医学文档
     */
    @Operation(summary = "加载内置文档", description = "从 resources/medical-docs 目录加载预置的医学文档")
    @PostMapping("/load")
    public Map<String, Object> loadBuiltInDocuments() {
        Map<String, Object> result = new HashMap<>();
        
        try {
            requireVectorStore();
            long startTime = System.currentTimeMillis();
            
            // 加载文档
            log.info("开始加载医学文档...");
            List<Document> documents = documentLoader.loadMedicalDocuments();
            log.info("加载了 {} 个文档块", documents.size());
            
            // 向量化并存储
            log.info("正在向量化并存储到 PgVector...");
            medicalVectorStore.add(documents);
            
            long duration = System.currentTimeMillis() - startTime;
            
            result.put("success", true);
            result.put("message", "医学文档加载成功");
            result.put("documentCount", documents.size());
            result.put("duration", duration + "ms");
            
            log.info("医学文档加载完成，共 {} 个文档块，耗时: {}ms", documents.size(), duration);
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", e.getMessage());
            log.error("医学文档加载失败", e);
        }
        
        return result;
    }
    
    /**
     * 上传单个医学文档
     */
    @Operation(summary = "上传文档", description = "保存医学文档（PDF、Markdown）；原实现未完成上传后的自动索引")
    @PostMapping("/upload")
    public Map<String, Object> uploadDocument(
            @Parameter(description = "文档文件", required = true)
            @RequestParam("file") MultipartFile file,
            
            @Parameter(description = "文档类型", example = "guideline")
            @RequestParam String docType,
            
            @Parameter(description = "专科", example = "内分泌科")
            @RequestParam String specialty,
            
            @Parameter(description = "疾病", example = "2型糖尿病")
            @RequestParam(required = false) String disease,
            
            @Parameter(description = "发布年份", example = "2024")
            @RequestParam(required = false) Integer year) throws IOException {
        
        Map<String, Object> result = new HashMap<>();
        
        if (file.isEmpty()) {
            result.put("success", false);
            result.put("error", "文件不能为空");
            return result;
        }
        
        try {
            // 保存文件
            String filename = file.getOriginalFilename();
            Path filePath = createUploadPath(Paths.get(UPLOAD_DIR), filename);
            file.transferTo(filePath.toFile());
            
            log.info("文件上传成功: {}", filename);
            
            // 提取元数据（从参数和文件名）
            Map<String, Object> metadata = documentLoader.extractMetadata(filename);
            
            // 覆盖用户指定的元数据
            metadata.put("doc_type", docType);
            metadata.put("specialty", specialty);
            if (disease != null) metadata.put("disease", disease);
            if (year != null) metadata.put("year", year);
            
            // TODO: 解析文档并向量化
            // 由于需要 Spring Resource，这里需要扩展 documentLoader
            
            result.put("success", true);
            result.put("message", "文档上传成功");
            result.put("filename", filename);
            result.put("metadata", metadata);
            result.put("indexed", false);
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", e.getMessage());
            log.error("文档上传失败", e);
        }
        
        return result;
    }
    
    /**
     * 搜索知识库
     */
    @Operation(summary = "搜索知识库", description = "在医学知识库中检索相关文档")
    @GetMapping("/search")
    public List<Map<String, Object>> searchKnowledge(
            @Parameter(description = "搜索关键词", required = true)
            @RequestParam String query,
            
            @Parameter(description = "返回数量", example = "10")
            @RequestParam(defaultValue = "10") int topK,
            
            @Parameter(description = "专科过滤", example = "内分泌科")
            @RequestParam(required = false) String specialty,
            
            @Parameter(description = "文档类型过滤", example = "guideline")
            @RequestParam(required = false) String docType) {
        
        requireVectorStore();
        // 构建过滤条件
        StringBuilder filterExpr = new StringBuilder();
        if (specialty != null) {
            filterExpr.append("specialty == '").append(specialty).append("'");
        }
        if (docType != null) {
            if (filterExpr.length() > 0) filterExpr.append(" && ");
            filterExpr.append("doc_type == '").append(docType).append("'");
        }
        
        // 构建检索请求
        SearchRequest.Builder requestBuilder = SearchRequest.builder()
            .query(query)
            .topK(topK);
        
        if (filterExpr.length() > 0) {
            requestBuilder.filterExpression(filterExpr.toString());
        }
        
        // 执行检索
        List<Document> docs = medicalVectorStore.similaritySearch(requestBuilder.build());
        
        // 转换为响应格式
        return docs.stream()
            .map(doc -> {
                Map<String, Object> item = new HashMap<>();
                item.put("content", doc.getText());
                item.put("metadata", doc.getMetadata());
                return item;
            })
            .collect(Collectors.toList());
    }

    private void requireVectorStore() {
        if (medicalVectorStore == null) {
            throw new IllegalStateException("医疗向量库未显式配置，不能执行文档索引或检索");
        }
    }

    /** 不信任浏览器文件名；先校验再创建文件，以随机名避免覆盖其他上传。 */
    static Path createUploadPath(Path root, String filename) throws IOException {
        if (filename == null || filename.isBlank() || filename.length() > 255
                || filename.contains("/") || filename.contains("\\") || filename.contains(":")
                || filename.chars().anyMatch(character -> Character.isISOControl(character))) {
            throw new IllegalArgumentException("上传文件名无效");
        }
        String lower = filename.toLowerCase(java.util.Locale.ROOT);
        String suffix = lower.endsWith(".pdf") ? ".pdf" : lower.endsWith(".md") ? ".md"
                : lower.endsWith(".markdown") ? ".markdown" : null;
        if (suffix == null) throw new IllegalArgumentException("仅支持PDF或Markdown文档");
        Path directory = root.toAbsolutePath().normalize();
        Files.createDirectories(directory);
        directory = directory.toRealPath();
        return Files.createTempFile(directory, "medical-", suffix);
    }
}
