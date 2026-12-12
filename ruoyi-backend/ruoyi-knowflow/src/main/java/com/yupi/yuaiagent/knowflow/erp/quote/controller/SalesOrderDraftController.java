package com.yupi.yuaiagent.knowflow.erp.quote.controller;

import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpSalesOrder;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.PushToOrderPoolResult;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.SalesOrderDraftOverview;
import com.yupi.yuaiagent.knowflow.erp.quote.service.SalesOrderDraftService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/erp/sales-order-drafts")
@Tag(name = "ERP Sales Order Drafts", description = "Accepted quote to sales order draft and order pool handoff")
public class SalesOrderDraftController {

    private final SalesOrderDraftService salesOrderDraftService;

    public SalesOrderDraftController(SalesOrderDraftService salesOrderDraftService) {
        this.salesOrderDraftService = salesOrderDraftService;
    }

    @Operation(summary = "Sales order draft list")
    @GetMapping
    public List<ErpSalesOrder> listDrafts(@RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) String status,
                                          @RequestParam(required = false) Long quoteId,
                                          @RequestParam(required = false) Long customerId) {
        return salesOrderDraftService.listDrafts(keyword, status, quoteId, customerId);
    }

    @Operation(summary = "Sales order draft detail")
    @GetMapping("/{id}")
    public SalesOrderDraftOverview getDraft(@PathVariable Long id) {
        return salesOrderDraftService.getDraft(id);
    }

    @Operation(summary = "Confirm sales order draft")
    @PostMapping("/{id}/confirm")
    public SalesOrderDraftOverview confirm(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return salesOrderDraftService.confirm(id, body == null ? Map.of() : body);
    }

    @Operation(summary = "Push sales order draft to order pool")
    @PostMapping("/{id}/push-to-order-pool")
    public PushToOrderPoolResult pushToOrderPool(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return salesOrderDraftService.pushToOrderPool(id, body == null ? Map.of() : body);
    }

    @Operation(summary = "Cancel sales order draft")
    @PostMapping("/{id}/cancel")
    public SalesOrderDraftOverview cancel(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return salesOrderDraftService.cancel(id, body == null ? Map.of() : body);
    }
}
