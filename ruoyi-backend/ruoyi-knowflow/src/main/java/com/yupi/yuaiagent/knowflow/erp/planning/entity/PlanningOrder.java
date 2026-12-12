package com.yupi.yuaiagent.knowflow.erp.planning.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("erp_planning_order")
public class PlanningOrder {
    private Long id;
    private String orderNo;
    private String customer;
    private String productCode;
    private String productName;
    private String qty;
    private String dueDate;
    private String priority;
    private String workshop;
    private String readiness;
    private String risk;
    private String risksJson;
    private String status;
    private String sourceType;
    private Long sourceId;
    private Long sourceLineId;
    private String sourceNo;
}
