package com.ruoyi.paiagent.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;

import com.ruoyi.paiagent.common.Result;
import com.ruoyi.paiagent.entity.LLMGlobalConfig;
import com.ruoyi.paiagent.service.LLMGlobalConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 全局模型配置管理控制器。
 */
@Tag(name = "全局模型配置接口")
@RestController("paiagentLLMConfigController")
@RequestMapping("/paiagent/llm-config")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="paiagent", name="enabled", havingValue="true")
public class LLMConfigController {

    @Autowired
    private LLMGlobalConfigService llmGlobalConfigService;

    @Operation(summary = "获取指定提供商的配置列表")
    @GetMapping("/{provider}")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:model:list')")
    public Result<List<LLMGlobalConfig>> listByProvider(@PathVariable String provider) {
        List<LLMGlobalConfig> configs = llmGlobalConfigService.listByProvider(provider);
        return Result.success(configs);
    }

    @Operation(summary = "获取所有配置列表")
    @GetMapping
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:model:list')")
    public Result<List<LLMGlobalConfig>> listAll() {
        List<LLMGlobalConfig> configs = llmGlobalConfigService.list();
        return Result.success(configs);
    }

    @Operation(summary = "获取配置详情")
    @GetMapping("/detail/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:model:query')")
    public Result<LLMGlobalConfig> getById(@PathVariable Long id) {
        LLMGlobalConfig config = llmGlobalConfigService.getMetadataById(id);
        if (config == null) {
            return Result.error("配置不存在");
        }
        return Result.success(config);
    }

    @Operation(summary = "获取指定提供商的默认配置")
    @GetMapping("/default/{provider}")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:model:query')")
    public Result<LLMGlobalConfig> getDefaultConfig(@PathVariable String provider) {
        LLMGlobalConfig config = llmGlobalConfigService.getDefaultMetadataConfig(provider);
        return Result.success(config);
    }

    @Operation(summary = "保存配置（新增或更新）")
    @Log(title="PaiAgent模型配置", businessType=BusinessType.UPDATE, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:model:edit')")
    public Result<LLMGlobalConfig> saveConfig(@RequestBody LLMGlobalConfig config) {
        try {
            LLMGlobalConfig saved = llmGlobalConfigService.saveConfig(config);
            return Result.success(saved);
        } catch (IllegalArgumentException e) {
            return Result.error("保存配置失败: " + e.getMessage());
        } catch (DuplicateKeyException e) {
            return Result.error("保存配置失败: 同一供应商下的配置别名不能重复");
        } catch (Exception e) {
            return Result.error("保存配置失败，请稍后重试");
        }
    }

    @Operation(summary = "删除配置")
    @Log(title="PaiAgent模型配置", businessType=BusinessType.DELETE, isSaveRequestData=false, isSaveResponseData=false)
    @DeleteMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:model:edit')")
    public Result<Void> deleteConfig(@PathVariable Long id) {
        llmGlobalConfigService.deleteConfig(id);
        return Result.success();
    }

    @Operation(summary = "设置默认配置")
    @Log(title="PaiAgent模型配置", businessType=BusinessType.UPDATE, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping("/{id}/default")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:model:edit')")
    public Result<Void> setDefaultConfig(@PathVariable Long id) {
        try {
            llmGlobalConfigService.setDefaultConfig(id);
            return Result.success();
        } catch (Exception e) {
            return Result.error("设置默认配置失败: " + e.getMessage());
        }
    }
}
