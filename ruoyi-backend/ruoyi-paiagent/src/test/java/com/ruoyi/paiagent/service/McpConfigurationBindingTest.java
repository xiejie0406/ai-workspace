package com.ruoyi.paiagent.service;

import com.ruoyi.paiagent.config.PaiAgentMcpProperties;
import com.ruoyi.paiagent.entity.McpToolConfig;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ByteArrayResource;

import static org.junit.jupiter.api.Assertions.*;

/** 使用真实 YAML 列表绑定验证启用路径；拒绝路径在启动外部进程之前完成。 */
class McpConfigurationBindingTest {
    @Test
    void yamlListBindsApprovedCommandsAndEnableSwitch() throws Exception {
        String yaml = """
                paiagent:
                  mcp:
                    enabled: true
                    allowed-commands:
                      - uvx
                      - 'D:\\tools\\uvx.exe'
                """;
        StandardEnvironment environment = new StandardEnvironment();
        var resource = new ByteArrayResource(yaml.getBytes(StandardCharsets.UTF_8));
        for (var source : new YamlPropertySourceLoader().load("mcp-offline", resource))
            environment.getPropertySources().addFirst(source);
        PaiAgentMcpProperties properties = Binder.get(environment)
                .bind("paiagent.mcp", PaiAgentMcpProperties.class).get();
        assertTrue(properties.isEnabled());
        assertEquals(List.of("uvx", "D:\\tools\\uvx.exe"), properties.getAllowedCommands());

        McpToolConfig unapproved = new McpToolConfig();
        unapproved.setCommand("unapproved-command");
        assertThrows(IllegalArgumentException.class, () ->
                new SearchInfinityMcpClient(properties).webSearch(unapproved, "offline", 1, null, null, "web"));
    }

    @Test
    void missingConfigurationKeepsMcpDisabled() {
        PaiAgentMcpProperties properties = new PaiAgentMcpProperties();
        McpToolConfig config = new McpToolConfig();
        config.setCommand("uvx");
        assertFalse(properties.isEnabled());
        assertTrue(properties.getAllowedCommands().isEmpty());
        assertThrows(IllegalArgumentException.class, () ->
                new SearchInfinityMcpClient(properties).webSearch(config, "offline", 1, null, null, "web"));
    }
}
