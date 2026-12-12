package com.ruoyi.paiagent.engine.llm;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.function.FunctionCallback;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * ChatClient动态工厂
 * 根据节点配置在运行时创建不同类型的ChatClient实例
 */
@Slf4j
@Component("paiagentChatClientFactory")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="paiagent", name="enabled", havingValue="true")
public class ChatClientFactory {

    private static final String CHAT_COMPLETIONS_SUFFIX = "/v1/chat/completions";

    private static final String V1_SUFFIX = "/v1";

    /**
     * 根据提供商和配置创建ChatClient
     *
     * @param provider    提供商标识 (openai/deepseek/qwen/step/zhipu/ai_ping/apifree)
     * @param apiUrl      API端点URL
     * @param apiKey      API密钥
     * @param model       模型名称
     * @param temperature 温度参数
     * @return ChatClient实例
     */
    public ChatClient createClient(String provider, String apiUrl, String apiKey,
                                   String model, Double temperature) {
        return createClientWithFunctions(provider, apiUrl, apiKey, model, temperature, List.of());
    }

    /**
     * 创建带 Function Calling 支持的 ChatClient
     *
     * @param provider    提供商标识 (openai/deepseek/qwen/step/zhipu/ai_ping/apifree)
     * @param apiUrl      API端点URL
     * @param apiKey      API密钥
     * @param model       模型名称
     * @param temperature 温度参数
     * @param functions   函数回调列表
     * @return ChatClient实例
     */
    public ChatClient createClientWithFunctions(String provider, String apiUrl, String apiKey,
                                                 String model, Double temperature,
                                                 List<FunctionCallback> functions) {
        String normalizedProvider = normalizeProvider(provider);
        String normalizedModel = normalizeModel(normalizedProvider, model);
        if (!normalizedModel.equals(model)) {
            log.warn("检测到 {} 模型别名，已自动归一化: {} -> {}", normalizedProvider, model, normalizedModel);
        }
        log.info("创建ChatClient - 类型: {}, URL: {}, 模型: {}, 温度: {}, 函数数量: {}",
                normalizedProvider, apiUrl, normalizedModel, temperature, functions.size());

        if (!List.of("openai","deepseek","qwen","step","zhipu","ai_ping","agnes","apifree","volcengine_agent_plan").contains(normalizedProvider))
            throw new IllegalArgumentException("不支持的提供商类型: " + provider);
        String endpoint = "volcengine_agent_plan".equals(normalizedProvider)
            ? normalizeAgentPlanBaseUrl(apiUrl) + "/api/plan/v3/chat/completions"
            : normalizeBaseUrl(apiUrl) + "/v1/chat/completions";
        return ChatClient.builder(new Boot4CompatibleChatModel(endpoint,apiKey,normalizedModel,temperature,functions)).build();
    }

    /**
     * Spring AI 的 OpenAiApi 会自行拼接 /v1/chat/completions，
     * 这里统一将用户输入的 URL 归一化为服务根地址，兼容误填完整接口地址的情况。
     */
    private String normalizeBaseUrl(String apiUrl) {
        String normalized = stripTrailingSlash(apiUrl == null ? "" : apiUrl.trim());
        normalized = stripSuffixIgnoreCase(normalized, CHAT_COMPLETIONS_SUFFIX);
        normalized = stripSuffixIgnoreCase(normalized, V1_SUFFIX);
        return stripTrailingSlash(normalized);
    }

    private String normalizeAgentPlanBaseUrl(String apiUrl) {
        String normalized = stripTrailingSlash(apiUrl == null ? "" : apiUrl.trim());
        normalized = stripSuffixIgnoreCase(normalized, "/api/plan/v3/chat/completions");
        normalized = stripSuffixIgnoreCase(normalized, "/api/plan/v3");
        return stripTrailingSlash(normalized);
    }

    private String stripSuffixIgnoreCase(String value, String suffix) {
        String lowerValue = value.toLowerCase(Locale.ROOT);
        if (!lowerValue.endsWith(suffix)) {
            return value;
        }
        return value.substring(0, value.length() - suffix.length());
    }

    private String stripTrailingSlash(String value) {
        int end = value.length();
        while (end > 0 && value.charAt(end - 1) == '/') {
            end--;
        }
        return value.substring(0, end);
    }

    private String normalizeProvider(String provider) {
        if (provider == null) {
            return "";
        }

        String normalized = provider.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "open ai" -> "openai";
            case "deep seek" -> "deepseek";
            case "通义千问" -> "qwen";
            case "stepfun", "阶跃星辰" -> "step";
            case "智谱" -> "zhipu";
            case "ai ping" -> "ai_ping";
            case "agnes ai" -> "agnes";
            case "api free", "apifree.ai", "skyclaw", "skyclaw-v1", "skyclaw-v1.0",
                 "skyclaw-v1-lite", "skyclaw-v1.0-lite", "skywork-ai/skyclaw-v1",
                 "skywork-ai/skyclaw-v1-lite" -> "apifree";
            case "volcengine", "ark", "agent_plan", "agent plan", "火山方舟" -> "volcengine_agent_plan";
            default -> normalized;
        };
    }

    private String normalizeModel(String provider, String model) {
        if (model == null) {
            return "";
        }

        if (!"apifree".equals(provider)) {
            return model;
        }

        String normalized = model.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "skyclaw", "skyclaw-v1", "skyclaw-v1.0" -> "skywork-ai/skyclaw-v1";
            case "skyclaw-lite", "skyclaw-v1-lite", "skyclaw-v1.0-lite" -> "skywork-ai/skyclaw-v1-lite";
            default -> model.trim();
        };
    }
}
