package com.yupi.yuaiagent.knowflow.erp.warehouse.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_warehouse_ai_action_log")
public class ErpWarehouseAiActionLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String actionNo;
    private String actionType;
    private String requestText;
    private String requestJson;
    private String responseSummary;
    private String responseJson;
    private String riskLevel;
    private String sourceRefsJson;
    private String operatorId;
    private String operatorName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean deleted;
}
