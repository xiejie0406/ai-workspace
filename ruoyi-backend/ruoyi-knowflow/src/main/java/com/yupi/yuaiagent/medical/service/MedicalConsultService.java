package com.yupi.yuaiagent.medical.service;

import com.yupi.yuaiagent.medical.dto.ConsultRequest;
import com.yupi.yuaiagent.medical.dto.ConsultResponse;
import com.yupi.yuaiagent.medical.entity.ConsultationRecord;
import com.yupi.yuaiagent.rag.QueryRewriter;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import cn.knowflow.vendor.springai.chat.client.ChatClient;
import cn.knowflow.vendor.springai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import cn.knowflow.vendor.springai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import cn.knowflow.vendor.springai.document.Document;
import cn.knowflow.vendor.springai.vectorstore.SearchRequest;
import cn.knowflow.vendor.springai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 医疗咨询服务
 * 
 * 核心功能:
 * 1. 基于 RAG 的医疗问答
 * 2. 查询重写优化
 * 3. 专科和文档类型过滤
 * 4. 咨询历史记录
 * 
 * @author yupi
 */
@Service
@Slf4j
public class MedicalConsultService {
    
    @Autowired(required = false)
    @org.springframework.beans.factory.annotation.Qualifier("medicalVectorStore")
    private VectorStore medicalVectorStore;
    
    @Resource
    private ChatModel dashscopeChatModel;

    @Autowired(required = false)
    private QueryRewriter queryRewriter;
    
    private final ChatClient chatClient;
    
    /** 医疗专用系统提示词 */
    private static final String MEDICAL_SYSTEM_PROMPT = """
        你是一位专业的医疗知识助手，为医生提供基于权威医学文献的诊疗参考建议。
        
        **核心原则**：
        1. 所有回答必须基于权威医学文献和诊疗指南
        2. 明确标注信息来源（文献名称、年份、权威机构）
        3. 使用规范的医学术语
        4. 对于不确定的信息，明确说明"当前检索的文献中未找到明确依据"
        5. 在回答末尾必须注明免责声明
        
        **回答格式**：
        1. **简要总结**: 一句话概括核心建议
        2. **详细方案**: 分点说明，包含用法用量
        3. **注意事项**: 禁忌症、不良反应、特殊人群
        4. **参考文献**: 列出主要依据的文献
        5. **免责声明**: ⚠️ 本建议仅供医生参考，最终诊疗方案请结合患者实际情况判断。
        
        **示例**：
        ### 简要总结
        2型糖尿病首选二甲双胍，血糖控制不佳时联合DPP-4抑制剂或SGLT-2抑制剂。
        
        ### 详细方案
        #### 一线用药
        - 二甲双胍 500-2000mg/日，分2-3次服用
        
        #### 二线用药（血糖控制不佳时）
        - DPP-4抑制剂（西格列汀）100mg qd
        - SGLT-2抑制剂（达格列净）10mg qd
        
        ### 注意事项
        - 二甲双胍禁用于eGFR<30的患者
        - 定期监测肾功能
        
        ### 参考文献
        1. 中华医学会糖尿病学分会. 中国2型糖尿病防治指南(2024年版)
        
        ⚠️ 本建议仅供医生参考，最终诊疗方案请结合患者实际情况判断。
        """;
    
    public MedicalConsultService(ChatModel dashscopeChatModel) {
        this.chatClient = ChatClient.builder(dashscopeChatModel)
            .defaultSystem(MEDICAL_SYSTEM_PROMPT)
            .build();
    }
    
    /**
     * 医疗咨询 - 流式响应
     * 
     * @param request 咨询请求
     * @return 流式响应
     */
    public Flux<String> consultStream(ConsultRequest request) {
        requireVectorStore();
        log.info("医疗咨询请求 - 问题: {}, 专科: {}", 
            truncate(request.getQuestion()), 
            request.getSpecialty());
        
        // 1. 查询重写（可选）
        String query = request.getQuestion();
        if (queryRewriter != null) {
            try {
                query = queryRewriter.doQueryRewriteWithFallback(query);
                log.debug("查询重写: {} -> {}", request.getQuestion(), query);
            } catch (Exception e) {
                log.warn("查询重写失败，使用原始查询", e);
            }
        }
        
        // 2. 构建检索请求
        SearchRequest searchRequest = buildMedicalSearchRequest(request, query);
        
        // 3. 构建用户提示词
        String userPrompt = buildUserPrompt(request);
        
        // 4. RAG 检索 + 生成
        return chatClient.prompt()
            .user(userPrompt)
            .advisors(QuestionAnswerAdvisor.builder(medicalVectorStore).searchRequest(searchRequest).build())
            .stream()
            .content()
            .doOnComplete(() -> 
                log.info("医疗咨询完成 - 问题: {}", truncate(request.getQuestion()))
            )
            .doOnError(error -> 
                log.error("医疗咨询失败 - 问题: {}", request.getQuestion(), error)
            );
    }
    
    /**
     * 医疗咨询 - 同步响应（带参考文献）
     */
    public ConsultResponse consult(ConsultRequest request) {
        requireVectorStore();
        // 先执行检索获取相关文档
        String query = request.getQuestion();
        if (queryRewriter != null) {
            query = queryRewriter.doQueryRewriteWithFallback(query);
        }
        
        SearchRequest searchRequest = buildMedicalSearchRequest(request, query);
        List<Document> retrievedDocs = medicalVectorStore.similaritySearch(searchRequest);
        
        // 执行 RAG 生成
        String userPrompt = buildUserPrompt(request);
        String answer = chatClient.prompt()
            .user(userPrompt)
            .advisors(QuestionAnswerAdvisor.builder(medicalVectorStore).searchRequest(searchRequest).build())
            .call()
            .content();
        
        // 构建参考文献
        List<ConsultResponse.ReferenceDocument> references = retrievedDocs.stream()
            .map(this::buildReference)
            .collect(Collectors.toList());
        
        return ConsultResponse.builder()
            .answer(answer)
            .references(references)
            .build();
    }
    
    /**
     * 构建医学检索请求
     */
    private SearchRequest buildMedicalSearchRequest(ConsultRequest request, String query) {
        List<String> filters = new ArrayList<>();
        
        // 1. 年份过滤（优先最新文献）
        int yearFrom = request.getYearFrom() != null ? request.getYearFrom() : 2020;
        filters.add("year >= " + yearFrom);
        
        // 2. 专科过滤
        if (request.getSpecialty() != null && !request.getSpecialty().isEmpty()) {
            filters.add("specialty == '" + request.getSpecialty() + "'");
        }
        
        // 3. 文档类型过滤
        if (request.getDocTypes() != null && !request.getDocTypes().isEmpty()) {
            String docTypeFilter = request.getDocTypes().stream()
                .map(type -> "'" + type + "'")
                .collect(Collectors.joining(","));
            filters.add("doc_type in [" + docTypeFilter + "]");
        }
        
        // 组合过滤表达式
        String filterExpression = String.join(" && ", filters);
        
        log.debug("检索过滤条件: {}", filterExpression);
        
        return SearchRequest.builder()
            .query(query)
            .topK(8)                        // 医学场景需要更多上下文
            .similarityThreshold(0.75)      // 较高的准确率要求
            .filterExpression(filterExpression)
            .build();
    }
    
    /**
     * 构建用户提示词
     */
    private String buildUserPrompt(ConsultRequest request) {
        StringBuilder prompt = new StringBuilder();
        
        prompt.append("**咨询问题**: ").append(request.getQuestion()).append("\n\n");
        
        if (request.getPatientInfo() != null && !request.getPatientInfo().isEmpty()) {
            prompt.append("**患者情况**: ").append(request.getPatientInfo()).append("\n\n");
        }
        
        if (request.getSpecialty() != null && !request.getSpecialty().isEmpty()) {
            prompt.append("**相关专科**: ").append(request.getSpecialty()).append("\n\n");
        }
        
        prompt.append("请基于权威诊疗指南给出专业建议。");
        
        return prompt.toString();
    }
    
    /**
     * 构建参考文献信息
     */
    private ConsultResponse.ReferenceDocument buildReference(Document doc) {
        Map<String, Object> metadata = doc.getMetadata();
        
        return ConsultResponse.ReferenceDocument.builder()
            .title((String) metadata.getOrDefault("filename", "未知文档"))
            .docType((String) metadata.get("doc_type"))
            .specialty((String) metadata.get("specialty"))
            .year((Integer) metadata.get("year"))
            .authority((String) metadata.get("authority"))
            .content(truncate(doc.getText(), 200))
            .similarityScore((Double) metadata.get("distance"))
            .build();
    }
    
    /**
     * 截断文本
     */
    private String truncate(String text) {
        return truncate(text, 100);
    }

    private void requireVectorStore() {
        if (medicalVectorStore == null) {
            throw new IllegalStateException("医疗向量库未显式配置，不能执行医疗RAG咨询");
        }
    }
    
    private String truncate(String text, int maxLength) {
        if (text == null) return "";
        return text.length() > maxLength ? text.substring(0, maxLength) + "..." : text;
    }
    
    /**
     * 获取咨询历史（模拟实现，实际应查询数据库）
     */
    public List<ConsultationRecord> getHistory(Long doctorId, int limit) {
        // TODO: 从数据库查询咨询历史
        log.info("查询咨询历史 - 医生ID: {}, 限制: {}", doctorId, limit);
        return new ArrayList<>();
    }
    
    /**
     * 评价咨询结果
     */
    public void rateConsultation(Long consultId, Integer rating, String feedback) {
        // TODO: 保存评价到数据库
        log.info("咨询评价 - ID: {}, 评分: {}, 反馈: {}", consultId, rating, feedback);
    }
}
