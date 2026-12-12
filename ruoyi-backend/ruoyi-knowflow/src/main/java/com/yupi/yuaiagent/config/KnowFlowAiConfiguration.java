package com.yupi.yuaiagent.config;

import cn.knowflow.vendor.alibabaai.dashscope.api.DashScopeApi;
import cn.knowflow.vendor.alibabaai.dashscope.chat.DashScopeChatModel;
import cn.knowflow.vendor.alibabaai.dashscope.chat.DashScopeChatOptions;
import cn.knowflow.vendor.alibabaai.dashscope.embedding.DashScopeEmbeddingModel;
import cn.knowflow.vendor.springai.chat.model.ChatModel;
import cn.knowflow.vendor.springai.embedding.EmbeddingModel;
import cn.knowflow.vendor.springai.tool.ToolCallback;
import cn.knowflow.vendor.springai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

/** 不引入Boot3自动配置，不在启动时请求模型或启动MCP进程。 */
@org.springframework.context.annotation.Lazy
@Configuration
public class KnowFlowAiConfiguration {
    @Bean @Lazy
    public DashScopeApi knowflowDashScopeApi(@Value("${knowflow.ai.api-key:}") String apiKey) {
        if (apiKey.isBlank() || apiKey.equals("REDACTED")) throw new IllegalStateException("KnowFlow模型凭据未配置");
        return DashScopeApi.builder().apiKey(apiKey).build();
    }
    @Bean(name="dashscopeChatModel") @Lazy @org.springframework.context.annotation.Primary
    public ChatModel dashscopeChatModel(DashScopeApi api, @Value("${knowflow.ai.model:qwen-plus}") String model) {
        return DashScopeChatModel.builder().dashScopeApi(api)
                .defaultOptions(DashScopeChatOptions.builder().withModel(model).build()).build();
    }
    @Bean(name="dashscopeEmbeddingModel") @Lazy
    public EmbeddingModel dashscopeEmbeddingModel(DashScopeApi api) { return new DashScopeEmbeddingModel(api); }
    /** 最新版Ollama示例的真实可选模型；禁止启动自动拉取或探测模型。 */
    @Bean(name="ollamaChatModel") @Lazy
    @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="knowflow.ai.ollama", name="enabled", havingValue="true")
    public ChatModel ollamaChatModel(@Value("${knowflow.ai.ollama.base-url:}") String endpoint,
            @Value("${knowflow.ai.ollama.model:}") String model) {
        if (endpoint.isBlank() || model.isBlank()) throw new IllegalStateException("Ollama需显式配置既有服务地址及模型");
        var api = cn.knowflow.vendor.springai.ollama.api.OllamaApi.builder().baseUrl(endpoint).build();
        return cn.knowflow.vendor.springai.ollama.OllamaChatModel.builder().ollamaApi(api)
                .defaultOptions(cn.knowflow.vendor.springai.ollama.api.OllamaOptions.builder().model(model).build())
                .modelManagementOptions(cn.knowflow.vendor.springai.ollama.management.ModelManagementOptions.builder()
                        .pullModelStrategy(cn.knowflow.vendor.springai.ollama.management.PullModelStrategy.NEVER).build())
                .build();
    }
    /** 未显式接入MCP时提供空集合；不会执行来源mcp-servers.json中的命令。 */
    @Bean(name="toolCallbackProvider") @Lazy
    public ToolCallbackProvider toolCallbackProvider(
            @Value("${knowflow.mcp.enabled:false}") boolean enabled,
            @Value("${knowflow.mcp.sse-url:}") String endpoint,
            @Value("${knowflow.mcp.stdio-config:}") String stdioConfig,
            @Value("${knowflow.mcp.allowed-commands:}") String allowedCommands) {
        return new com.ruoyi.knowflow.mcp.KnowFlowMcpProvider(enabled, endpoint, stdioConfig, allowedCommands);
    }
}
