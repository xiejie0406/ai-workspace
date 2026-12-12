package com.yupi.yuaiagent.knowflow.erp.planning.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("erp_planning_calendar")
public class PlanningCalendar {
    private Long id;
    private String lineCode;
    private String lineName;
    private String status;
    private String loadText;
    private String impact;
    private String slotsJson;
}
