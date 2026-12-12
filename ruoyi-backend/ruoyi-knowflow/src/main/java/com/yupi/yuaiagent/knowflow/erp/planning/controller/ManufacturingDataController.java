package com.yupi.yuaiagent.knowflow.erp.planning.controller;

import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.Bom;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.CalendarLine;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.ManufacturingOverview;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.ResourceLine;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.Routing;
import com.yupi.yuaiagent.knowflow.erp.planning.service.ManufacturingDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/erp/manufacturing")
@Tag(name = "ERP 生产技术资料", description = "BOM、工艺路线、车间设备和设备日历")
public class ManufacturingDataController {

    @Resource
    private ManufacturingDataService manufacturingDataService;

    @Operation(summary = "生产技术资料总览")
    @GetMapping("/overview")
    public ManufacturingOverview overview() {
        return manufacturingDataService.overview();
    }

    @Operation(summary = "BOM 清单")
    @GetMapping("/boms")
    public List<Bom> listBoms() {
        return manufacturingDataService.listBoms();
    }

    @Operation(summary = "新增 BOM")
    @PostMapping("/boms")
    public Bom createBom(@RequestBody Bom request) {
        return manufacturingDataService.createBom(request);
    }

    @Operation(summary = "编辑 BOM")
    @PutMapping("/boms/{id}")
    public Bom updateBom(@PathVariable String id, @RequestBody Bom request) {
        return manufacturingDataService.updateBom(id, request);
    }

    @Operation(summary = "发布 BOM 有效版本")
    @PostMapping("/boms/{id}/publish")
    public Bom publishBom(@PathVariable String id) {
        return manufacturingDataService.publishBom(id);
    }

    @Operation(summary = "工艺路线")
    @GetMapping("/routings")
    public List<Routing> listRoutings() {
        return manufacturingDataService.listRoutings();
    }

    @Operation(summary = "新增工艺路线")
    @PostMapping("/routings")
    public Routing createRouting(@RequestBody Routing request) {
        return manufacturingDataService.createRouting(request);
    }

    @Operation(summary = "编辑工艺路线")
    @PutMapping("/routings/{id}")
    public Routing updateRouting(@PathVariable String id, @RequestBody Routing request) {
        return manufacturingDataService.updateRouting(id, request);
    }

    @Operation(summary = "车间、产线和设备资源")
    @GetMapping("/resources")
    public List<ResourceLine> listResources() {
        return manufacturingDataService.listResources();
    }

    @Operation(summary = "新增车间、产线和设备资源")
    @PostMapping("/resources")
    public ResourceLine createResource(@RequestBody ResourceLine request) {
        return manufacturingDataService.createResource(request);
    }

    @Operation(summary = "编辑车间、产线和设备资源")
    @PutMapping("/resources/{id}")
    public ResourceLine updateResource(@PathVariable String id, @RequestBody ResourceLine request) {
        return manufacturingDataService.updateResource(id, request);
    }

    @Operation(summary = "设备日历")
    @GetMapping("/calendars")
    public List<CalendarLine> listCalendars() {
        return manufacturingDataService.listCalendars();
    }

    @Operation(summary = "新增设备日历")
    @PostMapping("/calendars")
    public CalendarLine createCalendar(@RequestBody CalendarLine request) {
        return manufacturingDataService.createCalendar(request);
    }

    @Operation(summary = "编辑设备日历")
    @PutMapping("/calendars/{id}")
    public CalendarLine updateCalendar(@PathVariable String id, @RequestBody CalendarLine request) {
        return manufacturingDataService.updateCalendar(id, request);
    }
}
