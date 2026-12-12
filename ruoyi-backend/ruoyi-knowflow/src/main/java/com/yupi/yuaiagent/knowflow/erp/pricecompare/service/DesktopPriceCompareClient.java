package com.yupi.yuaiagent.knowflow.erp.pricecompare.service;

import com.yupi.yuaiagent.knowflow.erp.pricecompare.model.PriceCompareModels.DesktopAgentHealth;
import com.yupi.yuaiagent.knowflow.erp.pricecompare.model.PriceCompareModels.PriceCompareRequest;
import com.yupi.yuaiagent.knowflow.erp.pricecompare.model.PriceCompareModels.PriceCompareResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class DesktopPriceCompareClient {

    private final RestClient restClient;
    private final String token;
    private final boolean enabled;

    public DesktopPriceCompareClient(
            RestClient.Builder restClientBuilder,
            @Value("${price-compare.desktop.base-url:http://127.0.0.1:17388}") String baseUrl,
            @Value("${price-compare.desktop.token:}") String token,
            @Value("${price-compare.desktop.enabled:false}") boolean enabled
    ) {
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.token = token;
        this.enabled = enabled;
    }

    public DesktopAgentHealth health() {
        requireConfigured();
        return restClient.get()
                .uri("/api/health")
                .header("X-Agent-Token", token)
                .retrieve()
                .body(DesktopAgentHealth.class);
    }

    public PriceCompareResponse compare(PriceCompareRequest request) {
        requireConfigured();
        return restClient.post()
                .uri("/api/compare")
                .header("X-Agent-Token", token)
                .body(request)
                .retrieve()
                .body(PriceCompareResponse.class);
    }
    private void requireConfigured() {
        if (!enabled || token == null || token.isBlank() || token.equals("REDACTED") || token.equals("yu-price-agent-local")) {
            throw new IllegalStateException("比价桌面代理尚未显式启用并配置独立认证令牌");
        }
    }
}
