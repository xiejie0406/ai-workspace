package com.yupi.yuaiagent.knowflow.erp.pricecompare.service;

import com.yupi.yuaiagent.knowflow.erp.pricecompare.model.PriceCompareModels.DesktopAgentHealth;
import com.yupi.yuaiagent.knowflow.erp.pricecompare.model.PriceCompareModels.PriceCompareRequest;
import com.yupi.yuaiagent.knowflow.erp.pricecompare.model.PriceCompareModels.PriceCompareResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class PriceCompareAgent {

    private final DesktopPriceCompareClient desktopClient;

    public PriceCompareAgent(DesktopPriceCompareClient desktopClient) {
        this.desktopClient = desktopClient;
    }

    public DesktopAgentHealth health() {
        return desktopClient.health();
    }

    public PriceCompareResponse compare(PriceCompareRequest request) {
        if (request == null || !StringUtils.hasText(request.keyword())) {
            throw new IllegalArgumentException("商品关键词不能为空");
        }
        int limit = request.limit() == null ? 12 : Math.max(1, Math.min(30, request.limit()));
        PriceCompareRequest normalized = new PriceCompareRequest(request.keyword().trim(), limit);
        return desktopClient.compare(normalized);
    }
}
