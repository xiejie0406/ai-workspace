package com.yupi.yuaiagent.medical.loader;

import lombok.extern.slf4j.Slf4j;
import cn.knowflow.vendor.springai.document.Document;
import cn.knowflow.vendor.springai.reader.markdown.MarkdownDocumentReader;
import cn.knowflow.vendor.springai.reader.markdown.config.MarkdownDocumentReaderConfig;
import cn.knowflow.vendor.springai.reader.pdf.PagePdfDocumentReader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 医学文档加载器
 * 
 * 功能：
 * 1. 加载 PDF、Markdown 格式的医学文档
 * 2. 自动识别并提取文档元数据（专科、疾病、年份等）
 * 3. 支持批量导入和增量更新
 * 
 * 文件命名规范：
 * {疾病名}_{文档类型}_{年份}_{专科}_{机构}.{扩展名}
 * 例如: 2型糖尿病诊疗指南2024版_内分泌科_中华医学会.pdf
 * 
 * @author yupi
 */
@Component
@Slf4j
public class MedicalDocumentLoader {
    
    private final ResourcePatternResolver resourcePatternResolver;
    
    /** 医学文档存放路径 */
    private static final String MEDICAL_DOCS_PATTERN = "classpath:medical-docs/**/*";
    
    /** 年份提取正则 */
    private static final Pattern YEAR_PATTERN = Pattern.compile("20\\d{2}");
    
    public MedicalDocumentLoader(ResourcePatternResolver resourcePatternResolver) {
        this.resourcePatternResolver = resourcePatternResolver;
    }
    
    /**
     * 加载所有医学文档
     * 
     * 支持的文件格式:
     * - PDF: 医学指南、诊疗规范
     * - Markdown: 结构化医学知识
     */
    public List<Document> loadMedicalDocuments() throws IOException {
        List<Document> allDocuments = new ArrayList<>();
        
        // 加载所有资源文件
        Resource[] resources = resourcePatternResolver.getResources(MEDICAL_DOCS_PATTERN);
        log.info("发现 {} 个医学文档待加载", resources.length);
        
        for (Resource resource : resources) {
            if (resource.isReadable()) {
                String filename = resource.getFilename();
                if (filename == null) {
                    continue;
                }
                
                try {
                    // 根据文件扩展名选择合适的解析器
                    List<Document> documents = parseDocument(resource, filename);
                    
                    // 为每个文档添加医学元数据
                    Map<String, Object> metadata = extractMetadata(filename);
                    documents.forEach(doc -> {
                        doc.getMetadata().putAll(metadata);
                        log.debug("加载文档: {}, 类型: {}, 专科: {}", 
                            filename, 
                            metadata.get("doc_type"), 
                            metadata.get("specialty"));
                    });
                    
                    allDocuments.addAll(documents);
                } catch (Exception e) {
                    log.error("解析文档失败: {}", filename, e);
                }
            }
        }
        
        log.info("医学文档加载完成，共 {} 个文档块", allDocuments.size());
        return allDocuments;
    }
    
    /**
     * 解析单个文档
     */
    private List<Document> parseDocument(Resource resource, String filename) {
        String extension = getFileExtension(filename);
        
        return switch (extension.toLowerCase()) {
            case "pdf" -> parsePDF(resource);
            case "md", "markdown" -> parseMarkdown(resource);
            default -> {
                log.warn("不支持的文件格式: {}", filename);
                yield new ArrayList<>();
            }
        };
    }
    
    /**
     * 解析 PDF 文档
     */
    private List<Document> parsePDF(Resource resource) {
        PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(resource);
        return pdfReader.get();
    }
    
    /**
     * 解析 Markdown 文档
     */
    private List<Document> parseMarkdown(Resource resource) {
        MarkdownDocumentReaderConfig config = MarkdownDocumentReaderConfig.builder()
            .withHorizontalRuleCreateDocument(true)  // 按 --- 分割
            .withIncludeCodeBlock(false)             // 不包含代码块
            .withIncludeBlockquote(false)            // 不包含引用块
            .build();
        
        MarkdownDocumentReader reader = new MarkdownDocumentReader(resource, config);
        return reader.get();
    }
    
    /**
     * 从文件名提取元数据
     * 
     * 文件命名模式解析:
     * - 包含"指南"或"诊疗" -> guideline
     * - 包含"用药"或"药物" -> drug_manual
     * - 包含"病例" -> case_study
     * - 提取年份: 2020-2030
     * - 识别专科: 内分泌科、心内科等
     */
    public Map<String, Object> extractMetadata(String filename) {
        Map<String, Object> metadata = new HashMap<>();
        
        // 添加原始文件名
        metadata.put("filename", filename);
        
        // 1. 识别文档类型
        String docType = identifyDocType(filename);
        metadata.put("doc_type", docType);
        
        // 2. 提取年份
        Matcher yearMatcher = YEAR_PATTERN.matcher(filename);
        if (yearMatcher.find()) {
            int year = Integer.parseInt(yearMatcher.group());
            // 只接受合理的年份范围
            if (year >= 2000 && year <= 2030) {
                metadata.put("year", year);
            }
        }
        
        // 3. 识别专科
        String specialty = identifySpecialty(filename);
        if (specialty != null) {
            metadata.put("specialty", specialty);
        }
        
        // 4. 识别疾病
        String disease = identifyDisease(filename);
        if (disease != null) {
            metadata.put("disease", disease);
        }
        
        // 5. 识别权威机构
        String authority = identifyAuthority(filename);
        if (authority != null) {
            metadata.put("authority", authority);
        }
        
        return metadata;
    }
    
    /**
     * 识别文档类型
     */
    private String identifyDocType(String filename) {
        if (filename.contains("指南") || filename.contains("诊疗") || filename.contains("防治")) {
            return "guideline";
        } else if (filename.contains("用药") || filename.contains("药物") || filename.contains("手册")) {
            return "drug_manual";
        } else if (filename.contains("病例") || filename.contains("案例")) {
            return "case_study";
        }
        return "other";
    }
    
    /**
     * 识别专科
     */
    private String identifySpecialty(String filename) {
        // 常见专科映射
        Map<String, String> specialtyMap = Map.of(
            "内分泌", "内分泌科",
            "心内", "心内科",
            "神经", "神经内科",
            "消化", "消化内科",
            "呼吸", "呼吸内科",
            "肾内", "肾内科",
            "血液", "血液科",
            "肿瘤", "肿瘤科"
        );
        
        for (Map.Entry<String, String> entry : specialtyMap.entrySet()) {
            if (filename.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        
        return null;
    }
    
    /**
     * 识别疾病
     */
    private String identifyDisease(String filename) {
        // 常见疾病映射
        List<String> diseases = List.of(
            "糖尿病", "高血压", "冠心病", "心力衰竭", 
            "脑卒中", "阿尔茨海默", "帕金森", "慢阻肺"
        );
        
        for (String disease : diseases) {
            if (filename.contains(disease)) {
                return disease;
            }
        }
        
        return null;
    }
    
    /**
     * 识别权威机构
     */
    private String identifyAuthority(String filename) {
        List<String> authorities = List.of(
            "中华医学会", "WHO", "美国心脏协会", "欧洲心脏病学会"
        );
        
        for (String authority : authorities) {
            if (filename.contains(authority)) {
                return authority;
            }
        }
        
        return null;
    }
    
    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        return lastDot > 0 ? filename.substring(lastDot + 1) : "";
    }
}
