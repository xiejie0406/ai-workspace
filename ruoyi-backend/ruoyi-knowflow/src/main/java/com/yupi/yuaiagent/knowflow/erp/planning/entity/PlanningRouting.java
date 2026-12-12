package com.yupi.yuaiagent.knowflow.erp.planning.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("erp_planning_routing")
public class PlanningRouting {
    private Long id;
    private String routingCode;
    private String productCode;
    private String productName;
    private String version;
    private String status;
    private String totalHours;
    private String operationsJson;
}
