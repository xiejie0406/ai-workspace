package com.yupi.yuaiagent.knowflow.erp.masterdata.controller;

import com.yupi.yuaiagent.knowflow.erp.masterdata.service.MasterDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/erp/master-data")
@Tag(name = "ERP 基础资料", description = "生产、采购、仓储、销售基础资料 CRUD")
public class MasterDataController {

    @Resource
    private MasterDataService masterDataService;

    @Operation(summary = "基础资料总览")
    @GetMapping("/overview")
    public Map<String, List<Map<String, Object>>> overview() {
        return masterDataService.overview();
    }

    @Operation(summary = "基础资料列表")
    @GetMapping("/{domain}/{resource}")
    public List<Map<String, Object>> list(
            @PathVariable String domain,
            @PathVariable String resource,
            @RequestParam(required = false) String keyword) {
        return masterDataService.list(domain, resource, keyword);
    }

    @Operation(summary = "新增基础资料")
    @PostMapping("/{domain}/{resource}")
    public Map<String, Object> create(
            @PathVariable String domain,
            @PathVariable String resource,
            @RequestBody Map<String, Object> body) {
        return masterDataService.create(domain, resource, body);
    }

    @Operation(summary = "修改基础资料")
    @PutMapping("/{domain}/{resource}/{id}")
    public Map<String, Object> update(
            @PathVariable String domain,
            @PathVariable String resource,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        return masterDataService.update(domain, resource, id, body);
    }

    @Operation(summary = "删除基础资料")
    @DeleteMapping("/{domain}/{resource}/{id}")
    public void delete(
            @PathVariable String domain,
            @PathVariable String resource,
            @PathVariable Long id) {
        masterDataService.delete(domain, resource, id);
    }
}
