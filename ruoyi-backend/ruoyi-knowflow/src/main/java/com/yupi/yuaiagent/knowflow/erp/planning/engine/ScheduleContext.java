package com.yupi.yuaiagent.knowflow.erp.planning.engine;

import com.yupi.yuaiagent.knowflow.erp.planning.entity.PlanningResource;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.OperationStep;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.OrderPoolItem;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.ReadinessResult;

import java.util.List;
import java.util.Map;

public record ScheduleContext(
        String planId,
        ScheduleStrategy strategy,
        List<OrderPoolItem> orders,
        ReadinessResult readiness,
        Map<String, List<OperationStep>> operationsByProductCode,
        Map<String, PlanningResource> resourcesByCode,
        List<ResourceMatchRule> resourceRules) {

    public List<OperationStep> operationsFor(OrderPoolItem order) {
        return operationsByProductCode.getOrDefault(order.productCode(), List.of());
    }
}
