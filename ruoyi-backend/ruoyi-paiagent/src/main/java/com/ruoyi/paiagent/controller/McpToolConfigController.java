package com.ruoyi.paiagent.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;

import com.ruoyi.paiagent.common.Result;
import com.ruoyi.paiagent.dto.AgentPlanWebSearchMcpRequest;
import com.ruoyi.paiagent.dto.McpToolConfigRequest;
import com.ruoyi.paiagent.dto.McpToolTestRequest;
import com.ruoyi.paiagent.service.McpToolConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "MCP 工具管理接口")
@RestController("paiagentMcpToolConfigController")
@RequestMapping("/paiagent/mcp-tools")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="paiagent", name="enabled", havingValue="true")
public class McpToolConfigController {

    private final McpToolConfigService mcpToolConfigService;

    public McpToolConfigController(McpToolConfigService mcpToolConfigService) {
        this.mcpToolConfigService = mcpToolConfigService;
    }

    @Operation(summary = "查询 MCP 工具列表")
    @GetMapping
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:mcp:list')")
    public Result<List<Map<String, Object>>> list() {
        return Result.success(mcpToolConfigService.listConfigs());
    }

    @Operation(summary = "新增 MCP 工具")
    @Log(title="PaiAgent MCP工具", businessType=BusinessType.INSERT, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:mcp:edit')")
    public Result<Map<String, Object>> create(@Valid @RequestBody McpToolConfigRequest request) {
        return Result.success(mcpToolConfigService.createConfig(request));
    }

    @Operation(summary = "新增 Agent Plan 联网搜索 MCP 工具")
    @Log(title="PaiAgent MCP工具", businessType=BusinessType.INSERT, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping("/agent-plan-web-search")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:mcp:edit')")
    public Result<Map<String, Object>> createAgentPlanWebSearch(@Valid @RequestBody AgentPlanWebSearchMcpRequest request) {
        return Result.success(mcpToolConfigService.createAgentPlanWebSearch(request));
    }

    @Operation(summary = "更新 MCP 工具")
    @Log(title="PaiAgent MCP工具", businessType=BusinessType.UPDATE, isSaveRequestData=false, isSaveResponseData=false)
    @PutMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:mcp:edit')")
    public Result<Map<String, Object>> update(@PathVariable Long id,
                                              @Valid @RequestBody McpToolConfigRequest request) {
        return Result.success(mcpToolConfigService.updateConfig(id, request));
    }

    @Operation(summary = "删除 MCP 工具")
    @Log(title="PaiAgent MCP工具", businessType=BusinessType.DELETE, isSaveRequestData=false, isSaveResponseData=false)
    @DeleteMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:mcp:edit')")
    public Result<Void> delete(@PathVariable Long id) {
        mcpToolConfigService.deleteConfig(id);
        return Result.success();
    }

    @Operation(summary = "测试 MCP 工具")
    @Log(title="PaiAgent MCP工具", businessType=BusinessType.OTHER, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping("/{id}/test")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:mcp:test')")
    public Result<Map<String, Object>> test(@PathVariable Long id,
                                            @RequestBody(required = false) McpToolTestRequest request) throws Exception {
        return Result.success(mcpToolConfigService.testConfig(id, request == null ? null : request.getQuery()));
    }
}
