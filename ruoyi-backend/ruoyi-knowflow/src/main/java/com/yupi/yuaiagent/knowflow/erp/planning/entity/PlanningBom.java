package com.yupi.yuaiagent.knowflow.erp.planning.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("erp_planning_bom")
public class PlanningBom {
    private Long id;
    private String bomCode;
    private String productCode;
    private String productName;
    private String version;
    private Integer materialCount;
    private String keyMaterials;
    private String lossRate;
    private String status;
    private String risk;
    private String itemsJson;
}
