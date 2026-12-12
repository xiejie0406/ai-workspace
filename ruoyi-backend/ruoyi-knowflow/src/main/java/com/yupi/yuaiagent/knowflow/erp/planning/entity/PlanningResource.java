package com.yupi.yuaiagent.knowflow.erp.planning.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("erp_planning_resource")
public class PlanningResource {
    private Long id;
    private String resourceCode;
    private String workshop;
    @TableField("resource_name")
    private String name;
    private String status;
    private Integer equipmentCount;
    private String loadText;
    private String shiftText;
    private String note;
}
