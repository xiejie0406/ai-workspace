package com.paicli.rag;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import okhttp3.*;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import com.fasterxml.jackson.databind.node.ArrayNode;
import java.util.concurrent.TimeUnit;

/**
 * Embedding 客户端，支持 Ollama 本地模型和 OpenAI 兼容的远程 API
 */
public class EmbeddingClient {
    private static final ObjectMapper mapper = new ObjectMapper();
    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .build();

    private final String provider;
    private final String model;
    private final String baseUrl;
    private final String apiKey;
    private final int expectedDimensions;
    private final int batchSize;
    private volatile boolean ollamaBatchUnsupported;
    static final int DEFAULT_BATCH_SIZE = 32;
    public static final String CHUNKER_VERSION = "code-chunker-v1";
    public record Usage(int inputTokens, boolean present) { }
    private final ThreadLocal<Usage> lastUsage = new ThreadLocal<>();
    public Usage consumeUsage() { Usage value = lastUsage.get(); lastUsage.remove(); return value == null ? new Usage(0, false) : value; }

    public EmbeddingClient() {
        this(getEnv("EMBEDDING_PROVIDER", "ollama"), getEnv("EMBEDDING_MODEL", "nomic-embed-text:latest"),
                getEnv("EMBEDDING_BASE_URL", inferDefaultUrl(getEnv("EMBEDDING_PROVIDER", "ollama"))),
                getEnv("EMBEDDING_API_KEY", ""));
    }

    public EmbeddingClient(String provider, String model, String baseUrl, String apiKey) {
        this(provider, model, baseUrl, apiKey, 0);
    }

    public EmbeddingClient(String provider, String model, String baseUrl, String apiKey, int expectedDimensions) {
        this.provider = provider == null ? "" : provider.trim().toLowerCase(java.util.Locale.ROOT);
        if (!java.util.Set.of("ollama", "openai", "zhipu", "glm").contains(this.provider))
            throw new IllegalArgumentException("Embedding供应商不受支持");
        if (model == null || model.isBlank()) throw new IllegalArgumentException("Embedding型号不能为空");
        if (expectedDimensions < 0 || expectedDimensions > 65536) throw new IllegalArgumentException("向量维度非法");
        this.model = model.trim();
        this.baseUrl = normalizeBaseUrl(baseUrl);
        this.apiKey = apiKey;
        this.expectedDimensions = expectedDimensions;
        this.batchSize = parseBatchSize(getEnv("EMBEDDING_BATCH_SIZE", ""));
    }

    // 安全截断长度（中文密集文本 2000 字符 ≈ 4000~6000 token，适配 8192 上下文模型）
    private static final int MAX_INPUT_CHARS = 2000;

    /**
     * 获取文本的向量表示
     */
    public float[] embed(String text) throws IOException {
        lastUsage.remove();
        if (text == null || text.isEmpty()) {
            return new float[0];
        }

        // 截断过长文本，防止 API 报错
        String input = text.length() > MAX_INPUT_CHARS
                ? text.substring(0, MAX_INPUT_CHARS)
                : text;

        return switch (provider.toLowerCase()) {
            case "ollama" -> embedOllama(input);
            case "openai", "zhipu", "glm" -> embedOpenAICompatible(input);
            default -> throw new IOException("Embedding供应商不受支持");
        };
    }

    /**
     * 批量向量化，返回顺序和输入一致；索引时用它代替逐条 {@link #embed(String)}。
     * 每 {@code EMBEDDING_BATCH_SIZE} 条（默认 32）发一次请求，空文本不发请求、直接给空向量。
     */
    public List<float[]> embedAll(List<String> texts) throws IOException {
        List<float[]> result = new ArrayList<>(texts.size());
        List<String> batch = new ArrayList<>();
        List<Integer> batchSlots = new ArrayList<>();
        for (String text : texts) {
            if (text == null || text.isEmpty()) {
                result.add(new float[0]);
                continue;
            }
            result.add(null);
            batch.add(text.length() > MAX_INPUT_CHARS ? text.substring(0, MAX_INPUT_CHARS) : text);
            batchSlots.add(result.size() - 1);
            if (batch.size() == batchSize) {
                fill(result, batchSlots, embedBatch(batch));
                batch.clear();
                batchSlots.clear();
            }
        }
        if (!batch.isEmpty()) {
            fill(result, batchSlots, embedBatch(batch));
        }
        return result;
    }

    private static void fill(List<float[]> result, List<Integer> slots, List<float[]> embeddings) throws IOException {
        if (embeddings.size() != slots.size()) {
            throw new IOException("Embedding API 返回 " + embeddings.size() + " 个向量，请求了 " + slots.size() + " 条");
        }
        for (int i = 0; i < slots.size(); i++) {
            result.set(slots.get(i), embeddings.get(i));
        }
    }

    private List<float[]> embedBatch(List<String> inputs) throws IOException {
        return switch (provider.toLowerCase()) {
            case "openai", "zhipu", "glm" -> embedOpenAICompatibleBatch(inputs);
            case "ollama" -> embedOllamaBatch(inputs);
            default -> throw new IOException("Embedding供应商不受支持");
        };
    }

    private List<float[]> embedOllamaBatch(List<String> inputs) throws IOException {
        if (!ollamaBatchUnsupported) {
            ObjectNode requestBody = mapper.createObjectNode();
            requestBody.put("model", model);
            ArrayNode input = requestBody.putArray("input");
            inputs.forEach(input::add);
            try {
                String responseBody = postJson(baseUrl + "/api/embed", requestBody.toString(), false);
                JsonNode embeddings = mapper.readTree(responseBody).path("embeddings");
                if (!embeddings.isArray()) {
                    throw new IOException("Ollama 返回的 embeddings 格式不正确: ");
                }
                List<float[]> result = new ArrayList<>(embeddings.size());
                for (JsonNode node : embeddings) result.add(toVector(node));
                return result;
            } catch (NotFoundException e) {
                // 模型不存在也是 404（body 是 {"error":"model ... not found"}），那种情况逐条调用也没用
                if (!e.getMessage().contains("page not found")) {
                    throw e;
                }
                ollamaBatchUnsupported = true;
            }
        }
        List<float[]> result = new ArrayList<>(inputs.size());
        for (String text : inputs) {
            result.add(embedOllama(text));
        }
        return result;
    }

    private List<float[]> embedOpenAICompatibleBatch(List<String> inputs) throws IOException {
        ObjectNode requestBody = mapper.createObjectNode();
        requestBody.put("model", model);
        ArrayNode input = requestBody.putArray("input");
        inputs.forEach(input::add);

        String responseBody = postJson(baseUrl + "/embeddings", requestBody.toString(), true);
        JsonNode root = mapper.readTree(responseBody);
        if (root.hasNonNull("model") && !model.equals(root.path("model").asText())) throw new IOException("Embedding响应型号与固定配置不符");
        JsonNode data = root.path("data");
        if (!data.isArray()) {
            throw new IOException("API 返回的 embedding 格式不正确: ");
        }
        // 按 index 字段放回原位，不依赖返回顺序
        float[][] ordered = new float[inputs.size()][];
        int position = 0;
        for (JsonNode item : data) {
            int index = item.has("index") ? item.path("index").asInt() : position;
            if (index < 0 || index >= ordered.length) {
                throw new IOException("API 返回的 embedding 序号越界: " + index);
            }
            if (ordered[index] != null) throw new IOException("Embedding响应序号重复");
            ordered[index] = toVector(item.path("embedding"));
            position++;
        }
        List<float[]> result = new ArrayList<>(ordered.length);
        for (float[] vector : ordered) {
            if (vector == null) {
                throw new IOException("API 返回的 embedding 数量不足，请求了 " + inputs.size() + " 条");
            }
            result.add(vector);
        }
        return result;
    }

    private float[] toVector(JsonNode node) throws IOException {
        return parseVector(node);
    }

    private static String abbreviate(String text) {
        return text.length() <= 300 ? text : text.substring(0, 300) + "...";
    }

    static int parseBatchSize(String configured) {
        if (configured == null || configured.isBlank()) {
            return DEFAULT_BATCH_SIZE;
        }
        try {
            int value = Integer.parseInt(configured.trim());
            return value > 0 ? value : DEFAULT_BATCH_SIZE;
        } catch (NumberFormatException e) {
            return DEFAULT_BATCH_SIZE;
        }
    }

    private float[] embedOllama(String text) throws IOException {
        String url = baseUrl + "/api/embeddings";

        ObjectNode requestBody = mapper.createObjectNode();
        requestBody.put("model", model);
        requestBody.put("prompt", text);

        String responseBody = postJson(url, requestBody.toString(), false);
        JsonNode root = mapper.readTree(responseBody);
        lastUsage.set(inputUsage(root.path("prompt_eval_count")));
        JsonNode embeddingNode = root.path("embedding");

        return parseVector(embeddingNode);
    }

    private float[] embedOpenAICompatible(String text) throws IOException {
        String url = baseUrl + "/embeddings";

        ObjectNode requestBody = mapper.createObjectNode();
        requestBody.put("model", model);
        requestBody.put("input", text);

        String responseBody = postJson(url, requestBody.toString(), true);
        JsonNode root = mapper.readTree(responseBody);
        JsonNode usage = root.path("usage");
        Usage prompt=inputUsage(usage.path("prompt_tokens")),total=inputUsage(usage.path("total_tokens"));
        if(usage.has("prompt_tokens")&&usage.has("total_tokens"))
            lastUsage.set(new Usage(Math.max(prompt.inputTokens(),total.inputTokens()),prompt.present()&&total.present()&&prompt.inputTokens()==total.inputTokens()));
        else lastUsage.set(usage.has("prompt_tokens")?prompt:total);
        JsonNode data = root.path("data");

        if (!data.isArray() || data.isEmpty()) {
            throw new IOException("API 返回的 embedding 格式不正确");
        }

        if (root.hasNonNull("model") && !model.equals(root.path("model").asText()))
            throw new IOException("Embedding响应型号与固定配置不符");
        return parseVector(data.get(0).path("embedding"));
    }

    private float[] parseVector(JsonNode vector) throws IOException {
        if (!vector.isArray() || vector.isEmpty()) throw new IOException("Embedding响应必须包含非空向量数组");
        float[] values = new float[vector.size()];
        for (int i = 0; i < vector.size(); i++) {
            if (!vector.get(i).isNumber()) throw new IOException("Embedding向量元素必须是数值");
            values[i] = (float) vector.get(i).asDouble();
        }
        validateVector(values, expectedDimensions);
        return values;
    }
    private static Usage inputUsage(JsonNode value) {
        if(!value.isIntegralNumber()||!value.canConvertToInt()||value.asInt()<0||value.asInt()>100_000_000)
            return new Usage(0,false);
        return new Usage(value.asInt(),true);
    }

    public static void validateVector(float[] vector, int expectedDimensions) throws IOException {
        if (vector == null || vector.length == 0) throw new IOException("Embedding向量为空");
        if (expectedDimensions > 0 && vector.length != expectedDimensions)
            throw new IOException("Embedding维度不符：预期" + expectedDimensions + "，实际" + vector.length);
        boolean nonzero = false;
        for (float value : vector) {
            if (!Float.isFinite(value)) throw new IOException("Embedding向量必须为有限数值");
            nonzero |= value != 0f;
        }
        if (!nonzero) throw new IOException("Embedding向量不能全零");
    }

    public static String normalizeBaseUrl(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Embedding服务地址不能为空");
        String root = value.trim().replaceAll("/+$", "");
        java.net.URI uri;
        try { uri = java.net.URI.create(root); } catch (RuntimeException failure) { throw new IllegalArgumentException("Embedding服务地址非法"); }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(java.util.Locale.ROOT);
        if (!java.util.Set.of("http", "https").contains(scheme) || uri.getHost() == null
                || uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null)
            throw new IllegalArgumentException("Embedding服务地址非法");
        uri = uri.normalize();
        String path = uri.getRawPath().replaceAll("/+$", "");
        if (path.endsWith("/embeddings")) throw new IllegalArgumentException("请登记Embedding根地址，不能包含请求路径");
        int port = uri.getPort();
        if ((scheme.equals("https") && port == 443) || (scheme.equals("http") && port == 80)) port = -1;
        String host = uri.getHost().toLowerCase(java.util.Locale.ROOT);
        if (host.contains(":") && !host.startsWith("[")) host = "[" + host + "]";
        return scheme + "://" + host + (port < 0 ? "" : ":" + port) + path;
    }

    public int getExpectedDimensions() { return expectedDimensions; }
    public String getBaseUrl() { return baseUrl; }
    public EmbeddingIdentity getIdentity() { return new EmbeddingIdentity(provider, baseUrl, model, expectedDimensions, CHUNKER_VERSION); }

    private String postJson(String url, String jsonBody, boolean useAuth) throws IOException {
        RequestBody body = RequestBody.create(jsonBody, MediaType.parse("application/json"));
        Request.Builder builder = new Request.Builder()
                .url(url)
                .header("Content-Type", "application/json")
                .post(body);

        if (useAuth && apiKey != null && !apiKey.isEmpty()) {
            builder.header("Authorization", "Bearer " + apiKey);
        }

        int status;
        String responseText;
        try (Response response = HTTP_CLIENT.newCall(builder.build()).execute()) {
            status = response.code();
            responseText = response.body() == null ? null : response.body().string();
        } catch (IOException e) {
            if (Thread.currentThread().isInterrupted()
                    || (e instanceof InterruptedIOException && !(e instanceof SocketTimeoutException))) {
                throw e;
            }
            throw new ServiceUnavailableException("向量服务请求失败", null);
        }
        if (status < 200 || status >= 300) {
            String message = "Embedding API 请求失败 [" + status + "]";
            if (status == 429 || status >= 500) {
                throw new ServiceUnavailableException(message, null);
            }
            throw status == 404 ? new NotFoundException(message + (responseText != null && responseText.trim().equals("404 page not found") ? " page not found" : " model not found")) : new IOException(message);
        }
        if (responseText == null) {
            throw new IOException("Embedding API 返回空响应体");
        }
        return responseText;
    }

    static final class ServiceUnavailableException extends IOException {
        ServiceUnavailableException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private static final class NotFoundException extends IOException {
        NotFoundException(String message) {
            super(message);
        }
    }

    private static String inferDefaultUrl(String provider) {
        return switch (provider.toLowerCase()) {
            case "ollama" -> "http://localhost:11434";
            case "zhipu", "glm" -> "https://open.bigmodel.cn/api/paas/v4";
            default -> "http://localhost:11434";
        };
    }

    private static String getEnv(String key, String defaultValue) {
        String value = System.getenv(key);
        if (value != null && !value.isEmpty()) {
            return value;
        }
        value = System.getProperty(key);
        if (value != null && !value.isEmpty()) {
            return value;
        }
        return defaultValue;
    }

    public int getBatchSize() { return batchSize; }

    public String getProvider() {
        return provider;
    }

    public String getModel() {
        return model;
    }
}
