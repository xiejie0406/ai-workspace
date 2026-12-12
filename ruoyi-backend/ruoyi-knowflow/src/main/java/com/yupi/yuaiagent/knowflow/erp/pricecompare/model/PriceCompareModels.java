package com.yupi.yuaiagent.knowflow.erp.pricecompare.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class PriceCompareModels {

    private PriceCompareModels() {
    }

    public record PriceCompareRequest(
            String keyword,
            Integer limit
    ) {
    }

    public record ProductItem(
            String site,
            String title,
            BigDecimal price,
            String shop,
            String url,
            String image,
            Integer rank
    ) {
    }

    public record PriceMatch(
            ProductItem ali1688,
            ProductItem taobao,
            BigDecimal similarity,
            BigDecimal priceGap,
            BigDecimal markupRate
    ) {
    }

    public record SourceResult(
            String site,
            String url,
            List<ProductItem> items
    ) {
    }

    public record PriceCompareResponse(
            Boolean ok,
            String keyword,
            Instant capturedAt,
            Map<String, SourceResult> sources,
            List<PriceMatch> matches,
            String message
    ) {
    }

    public record DesktopAgentHealth(
            Boolean ok,
            String app,
            Integer controlPort,
            Integer cdpPort,
            String browser,
            Boolean browserRunning
    ) {
    }
}
