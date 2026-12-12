package com.ruoyi.knowflow.mcp;

import cn.knowflow.vendor.mcp.client.McpClient;
import cn.knowflow.vendor.mcp.client.McpSyncClient;
import cn.knowflow.vendor.mcp.client.transport.HttpClientSseClientTransport;
import cn.knowflow.vendor.mcp.client.transport.ServerParameters;
import cn.knowflow.vendor.mcp.client.transport.StdioClientTransport;
import cn.knowflow.vendor.springai.chat.model.ToolContext;
import cn.knowflow.vendor.springai.mcp.SyncMcpToolCallbackProvider;
import cn.knowflow.vendor.springai.tool.ToolCallback;
import cn.knowflow.vendor.springai.tool.ToolCallbackProvider;
import cn.knowflow.vendor.springai.tool.definition.ToolDefinition;
import cn.knowflow.vendor.springai.tool.metadata.ToolMetadata;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.knowflow.KnowFlowToolGuard;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/** 默认不连接；显式授权后才保留来源中的stdio和HTTP/SSE两种MCP能力。 */
public final class KnowFlowMcpProvider implements ToolCallbackProvider, AutoCloseable {
    private static final Pattern ENV_REFERENCE = Pattern.compile("\\$\\{([A-Z][A-Z0-9_]*)}");
    private final boolean enabled;
    private final String sseUrl;
    private final String stdioConfig;
    private final Set<String> allowedCommands;
    private final List<McpSyncClient> clients = new ArrayList<>();
    private ToolCallback[] callbacks;

    public KnowFlowMcpProvider(boolean enabled, String sseUrl, String stdioConfig, String allowedCommands) {
        this.enabled = enabled;
        this.sseUrl = sseUrl == null ? "" : sseUrl.trim();
        this.stdioConfig = stdioConfig == null ? "" : stdioConfig.trim();
        this.allowedCommands = new HashSet<>();
        if (allowedCommands != null) Arrays.stream(allowedCommands.split(","))
                .map(String::trim).filter(value -> !value.isEmpty()).forEach(this.allowedCommands::add);
    }

    @Override
    public synchronized ToolCallback[] getToolCallbacks() {
        if (!enabled) return new ToolCallback[0];
        KnowFlowToolGuard.requireEnabled();
        if (callbacks != null) return callbacks.clone();
        try {
            List<ServerParameters> stdio = stdioConfig.isEmpty() ? List.of()
                    : parseStdio(Path.of(stdioConfig), allowedCommands, System::getenv);
            if (sseUrl.isEmpty() && stdio.isEmpty()) throw new IllegalStateException("MCP未配置明确的SSE或stdio服务");
            if (!sseUrl.isEmpty()) {
                var uri = java.net.URI.create(sseUrl);
                if (!("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                        || uri.getHost() == null || uri.getUserInfo() != null) {
                    throw new IllegalArgumentException("MCP地址须为不含凭据的HTTP/SSE地址");
                }
                var client = McpClient.sync(HttpClientSseClientTransport.builder(sseUrl).build())
                        .requestTimeout(Duration.ofSeconds(30)).build();
                clients.add(client);
                client.initialize();
            }
            for (ServerParameters parameters : stdio) {
                var transport = new StdioClientTransport(parameters) {
                    @Override protected ProcessBuilder getProcessBuilder() {
                        return isolatedProcessBuilder();
                    }
                };
                // 不回显外部程序stderr，避免第三方进程把环境凭据写入平台日志。
                transport.setStdErrorHandler(ignored -> { });
                var client = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(30)).build();
                clients.add(client);
                client.initialize();
            }
            ToolCallback[] tools = new SyncMcpToolCallbackProvider(clients).getToolCallbacks();
            var names = new HashSet<String>();
            var guarded = new ArrayList<ToolCallback>();
            for (ToolCallback tool : tools) {
                if (!names.add(tool.getToolDefinition().name())) throw new IllegalStateException("MCP服务返回重名工具，须先明确配置");
                guarded.add(new GuardedCallback(tool));
            }
            callbacks = guarded.toArray(ToolCallback[]::new);
            return callbacks.clone();
        } catch (IOException error) {
            close();
            throw new IllegalStateException("MCP配置文件不可读取或格式错误", error);
        } catch (RuntimeException error) {
            close();
            throw error;
        }
    }

    static List<ServerParameters> parseStdio(Path path, Set<String> allowed, Function<String, String> environment) throws IOException {
        if (allowed.isEmpty()) throw new IllegalStateException("stdio MCP需明确命令白名单");
        if (Files.size(path) > 1024 * 1024) throw new IllegalArgumentException("MCP配置超出大小限制");
        JsonNode servers = new ObjectMapper().readTree(Files.readString(path)).path("mcpServers");
        if (!servers.isObject() || servers.size() > 8) throw new IllegalArgumentException("MCP配置需为至多8个命名服务");
        List<ServerParameters> results = new ArrayList<>();
        var entries = servers.fields();
        while (entries.hasNext()) {
            JsonNode server = entries.next().getValue();
            if (server.path("disabled").asBoolean(false)) continue;
            String command = server.path("command").asText("");
            if (!allowed.contains(command)) throw new SecurityException("stdio MCP命令未获明确批准");
            var args = new ArrayList<String>();
            JsonNode arguments = server.path("args");
            if (!arguments.isMissingNode() && !arguments.isArray()) throw new IllegalArgumentException("MCP args需为字符串数组");
            for (JsonNode argument : arguments) {
                if (!argument.isTextual()) throw new IllegalArgumentException("MCP args需为字符串数组");
                args.add(argument.asText());
            }
            Map<String, String> resolved = new HashMap<>();
            JsonNode configuredEnv = server.path("env");
            if (!configuredEnv.isMissingNode() && !configuredEnv.isObject()) throw new IllegalArgumentException("MCP env格式错误");
            var envFields = configuredEnv.fields();
            while (envFields.hasNext()) {
                var field = envFields.next();
                var match = ENV_REFERENCE.matcher(field.getValue().asText(""));
                if (!match.matches()) throw new IllegalArgumentException("MCP环境配置只接受环境变量引用，禁止明文凭据");
                String value = environment.apply(match.group(1));
                if (value == null || value.isBlank()) throw new IllegalStateException("MCP所需环境变量未配置");
                resolved.put(field.getKey(), value);
            }
            results.add(ServerParameters.builder(command).args(args).env(resolved).build());
        }
        return results;
    }

    /** SDK随后仅添加明确声明的env，避免子程序继承平台数据库/模型等全部环境秘密。 */
    static ProcessBuilder isolatedProcessBuilder() {
        Set<String> runtimeKeys = Set.of("PATH", "PATHEXT", "SYSTEMROOT", "WINDIR", "COMSPEC", "TEMP", "TMP",
                "HOME", "USERPROFILE", "APPDATA", "LOCALAPPDATA", "HOMEDRIVE", "HOMEPATH", "LANG", "LC_ALL");
        ProcessBuilder process = new ProcessBuilder();
        process.environment().keySet().removeIf(key -> !runtimeKeys.contains(key.toUpperCase(java.util.Locale.ROOT)));
        return process;
    }

    @Override @PreDestroy
    public synchronized void close() {
        for (McpSyncClient client : clients) {
            try { client.close(); } catch (RuntimeException ignored) { }
        }
        clients.clear();
        callbacks = null;
    }

    private record GuardedCallback(ToolCallback delegate) implements ToolCallback {
        public ToolDefinition getToolDefinition() { return delegate.getToolDefinition(); }
        public ToolMetadata getToolMetadata() { return delegate.getToolMetadata(); }
        public String call(String input) { KnowFlowToolGuard.requireEnabled(); return delegate.call(input); }
        public String call(String input, ToolContext context) { KnowFlowToolGuard.requireEnabled(); return delegate.call(input, context); }
    }
}
