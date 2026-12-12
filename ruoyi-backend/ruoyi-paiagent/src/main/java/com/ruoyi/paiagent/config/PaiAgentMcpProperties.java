package com.ruoyi.paiagent.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** MCP 启动开关和命令白名单；通过结构化绑定支持 YAML 列表。 */
@ConfigurationProperties(prefix = "paiagent.mcp")
public class PaiAgentMcpProperties {
    private boolean enabled;
    private List<String> allowedCommands = new ArrayList<>();

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public List<String> getAllowedCommands() { return allowedCommands; }
    public void setAllowedCommands(List<String> allowedCommands) {
        this.allowedCommands = allowedCommands == null ? new ArrayList<>() : new ArrayList<>(allowedCommands);
    }
}
