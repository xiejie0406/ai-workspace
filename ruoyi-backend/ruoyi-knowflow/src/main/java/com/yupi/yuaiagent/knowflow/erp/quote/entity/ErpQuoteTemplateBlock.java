package com.yupi.yuaiagent.knowflow.erp.quote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_quote_template_block")
public class ErpQuoteTemplateBlock {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long templateId;
    private String blockCode;
    private String blockTitle;
    private String blockType;
    private String content;
    private Integer sortOrder;
    private Boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
