package com.yupi.yuaiagent.knowflow.erp.pricecompare.controller;

import com.yupi.yuaiagent.knowflow.erp.pricecompare.model.PriceCompareModels.DesktopAgentHealth;
import com.yupi.yuaiagent.knowflow.erp.pricecompare.model.PriceCompareModels.PriceCompareRequest;
import com.yupi.yuaiagent.knowflow.erp.pricecompare.model.PriceCompareModels.PriceCompareResponse;
import com.yupi.yuaiagent.knowflow.erp.pricecompare.service.PriceCompareAgent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/erp/price-compare")
public class PriceCompareAgentController {

    private final PriceCompareAgent priceCompareAgent;

    public PriceCompareAgentController(PriceCompareAgent priceCompareAgent) {
        this.priceCompareAgent = priceCompareAgent;
    }

    @GetMapping("/health")
    public DesktopAgentHealth health() {
        return priceCompareAgent.health();
    }

    @PostMapping("/compare")
    public PriceCompareResponse compare(@RequestBody PriceCompareRequest request) {
        return priceCompareAgent.compare(request);
    }
}
