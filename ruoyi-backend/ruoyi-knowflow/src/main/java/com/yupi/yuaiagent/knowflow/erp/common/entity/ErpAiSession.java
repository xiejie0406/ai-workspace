package com.yupi.yuaiagent.knowflow.erp.common.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 会话实体（通用，所有助手共用）
 */
@Data
@TableName("erp_ai_session")
public class ErpAiSession {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String assistantType;

    private String title;

    private String status;

    private Long createdBy;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Boolean deleted;
}
