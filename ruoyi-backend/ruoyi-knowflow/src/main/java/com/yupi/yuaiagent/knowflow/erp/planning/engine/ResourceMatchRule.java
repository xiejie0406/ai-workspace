package com.yupi.yuaiagent.knowflow.erp.planning.engine;

public record ResourceMatchRule(
        Long id,
        String operationKeyword,
        String workCenterKeyword,
        String equipmentKeyword,
        String resourceCode,
        int priority) {
}
