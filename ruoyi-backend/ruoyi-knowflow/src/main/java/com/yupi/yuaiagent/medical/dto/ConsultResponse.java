package com.yupi.yuaiagent.medical.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 医疗咨询响应 DTO
 * 
 * @author yupi
 */
@Data
@Builder
@Schema(description = "医疗咨询响应")
public class ConsultResponse {
    
    @Schema(description = "咨询记录ID")
    private Long consultId;
    
    @Schema(description = "AI回答")
    private String answer;
    
    @Schema(description = "参考文献列表")
    private List<ReferenceDocument> references;
    
    @Schema(description = "参考文献")
    @Data
    @Builder
    public static class ReferenceDocument {
        
        @Schema(description = "文档标题")
        private String title;
        
        @Schema(description = "文档类型")
        private String docType;
        
        @Schema(description = "专科")
        private String specialty;
        
        @Schema(description = "发布年份")
        private Integer year;
        
        @Schema(description = "权威机构")
        private String authority;
        
        @Schema(description = "相关内容摘录")
        private String content;
        
        @Schema(description = "相似度分数")
        private Double similarityScore;
    }
}
