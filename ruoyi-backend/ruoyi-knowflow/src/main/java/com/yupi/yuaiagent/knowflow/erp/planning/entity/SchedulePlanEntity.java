package com.yupi.yuaiagent.knowflow.erp.planning.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("erp_schedule_plan")
public class SchedulePlanEntity {
    private Long id;
    private String planId;
    private String planNo;
    @TableField("plan_status")
    private String status;
    private String selectedOrderIdsJson;
    private String readinessJson;
    private String ganttDaysJson;
    private String ganttRowsJson;
    private String scheduleMetricsJson;
    private String adjustedMetricsJson;
    private String impactRowsJson;
    private String publishImpactsJson;
    private String publishRowsJson;
    private String publishChecksJson;
    private String explanationJson;
    private String adjustmentsJson;
    private LocalDateTime publishedAt;
}
