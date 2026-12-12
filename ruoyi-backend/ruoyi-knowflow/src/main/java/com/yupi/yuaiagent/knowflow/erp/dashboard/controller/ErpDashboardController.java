package com.yupi.yuaiagent.knowflow.erp.dashboard.controller;

import com.yupi.yuaiagent.knowflow.erp.dashboard.model.ErpDashboardModels.ErpDashboardOverview;
import com.yupi.yuaiagent.knowflow.erp.dashboard.service.ErpDashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/erp/dashboard")
@Tag(name = "ERP 工作台首页", description = "ERP MVP 首页聚合指标与待处理事项")
public class ErpDashboardController {

    @Resource
    private ErpDashboardService erpDashboardService;

    @Operation(summary = "ERP 工作台首页概览")
    @GetMapping("/overview")
    public ErpDashboardOverview overview() {
        return erpDashboardService.overview();
    }
}
