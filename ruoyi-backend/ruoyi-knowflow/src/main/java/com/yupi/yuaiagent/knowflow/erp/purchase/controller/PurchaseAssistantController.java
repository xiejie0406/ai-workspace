package com.yupi.yuaiagent.knowflow.erp.purchase.controller;

import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.PurchaseActionResult;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.PurchaseChatResult;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.PurchaseOverview;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.RpaContactTask;
import com.yupi.yuaiagent.knowflow.erp.purchase.service.PurchaseAssistantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/erp-ai/purchase")
@Tag(name = "ERP AI Purchase Assistant", description = "采购需求解析、商品匹配、供应商询价、平台比价和采购单草稿")
public class PurchaseAssistantController {

    @Resource
    private PurchaseAssistantService purchaseAssistantService;

    @Operation(summary = "采购助手演示任务")
    @GetMapping("/tasks/demo")
    public PurchaseOverview demo() {
        return purchaseAssistantService.getDemoOverview();
    }

    @Operation(summary = "采购助手任务详情")
    @GetMapping("/tasks/{taskId}")
    public PurchaseOverview getTask(@PathVariable String taskId) {
        return purchaseAssistantService.overview(taskId);
    }

    @Operation(summary = "解析自然语言采购需求")
    @PostMapping("/parse")
    public PurchaseOverview parse(@RequestBody Map<String, Object> body) {
        return purchaseAssistantService.parse(body);
    }

    @Operation(summary = "上传采购清单")
    @PostMapping(value = "/tasks/{taskId}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PurchaseActionResult upload(@PathVariable String taskId, @RequestPart("file") MultipartFile file) {
        return purchaseAssistantService.upload(taskId, file);
    }

    @Operation(summary = "确认商品匹配")
    @PostMapping("/tasks/{taskId}/lines/{lineId}/match")
    public PurchaseActionResult confirmMatch(@PathVariable String taskId, @PathVariable Long lineId) {
        return purchaseAssistantService.confirmMatch(taskId, lineId);
    }

    @Operation(summary = "生成询价文本")
    @PostMapping("/tasks/{taskId}/lines/{lineId}/inquiry")
    public PurchaseActionResult sendInquiry(@PathVariable String taskId, @PathVariable Long lineId) {
        return purchaseAssistantService.sendInquiry(taskId, lineId);
    }

    @Operation(summary = "选择供应商报价")
    @PostMapping("/tasks/{taskId}/offers/{offerId}/select")
    public PurchaseActionResult selectSupplierOffer(@PathVariable String taskId, @PathVariable String offerId) {
        return purchaseAssistantService.selectSupplierOffer(taskId, offerId);
    }

    @Operation(summary = "触发淘宝 / 1688 比价")
    @PostMapping("/tasks/{taskId}/compare")
    public PurchaseActionResult compare(@PathVariable String taskId) {
        return purchaseAssistantService.runPlatformCompare(taskId);
    }

    @Operation(summary = "采用平台参考价")
    @PostMapping("/tasks/{taskId}/platform-offers/{offerId}/select")
    public PurchaseActionResult selectPlatformOffer(@PathVariable String taskId, @PathVariable String offerId) {
        return purchaseAssistantService.selectPlatformOffer(taskId, offerId);
    }

    @Operation(summary = "平台采集 Worker 回写淘宝 / 1688 结果")
    @PostMapping("/tasks/{taskId}/platform-offers")
    public PurchaseActionResult appendPlatformOffers(@PathVariable String taskId, @RequestBody Map<String, Object> body) {
        return purchaseAssistantService.appendPlatformOffers(taskId, body);
    }

    @Operation(summary = "保存采购单草稿")
    @PostMapping("/tasks/{taskId}/draft")
    public PurchaseActionResult saveDraft(@PathVariable String taskId) {
        return purchaseAssistantService.saveDraft(taskId);
    }

    @Operation(summary = "采购任务校验")
    @PostMapping("/tasks/{taskId}/validate")
    public PurchaseActionResult validate(@PathVariable String taskId) {
        return purchaseAssistantService.validate(taskId);
    }

    @Operation(summary = "采购助手对话")
    @PostMapping("/tasks/{taskId}/chat")
    public PurchaseChatResult chat(@PathVariable String taskId, @RequestBody Map<String, Object> body) {
        return purchaseAssistantService.chat(taskId, body);
    }

    @Operation(summary = "RPA Worker 领取待发送联系任务")
    @GetMapping("/rpa/contact-tasks")
    public List<RpaContactTask> listRpaContactTasks(@org.springframework.web.bind.annotation.RequestParam(required = false) String status) {
        return purchaseAssistantService.listRpaContactTasks(status);
    }

    @Operation(summary = "RPA Worker 回写 QQ / 微信 / 邮箱联系结果")
    @PostMapping("/rpa/contact-tasks/{logId}/complete")
    public PurchaseActionResult completeRpaContactTask(@PathVariable Long logId, @RequestBody Map<String, Object> body) {
        return purchaseAssistantService.completeRpaContactTask(logId, body);
    }
}
