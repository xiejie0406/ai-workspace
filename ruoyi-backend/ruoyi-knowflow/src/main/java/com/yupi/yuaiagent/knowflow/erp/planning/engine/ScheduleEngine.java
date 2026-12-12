package com.yupi.yuaiagent.knowflow.erp.planning.engine;

import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.ScheduleTaskRow;

import java.util.List;

public interface ScheduleEngine {

    List<ScheduleTaskRow> generate(ScheduleContext context);
}
