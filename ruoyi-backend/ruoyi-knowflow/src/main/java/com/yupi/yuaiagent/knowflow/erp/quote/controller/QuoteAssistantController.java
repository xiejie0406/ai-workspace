package com.yupi.yuaiagent.knowflow.erp.quote.controller;

import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomer;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpCustomerQuoteProfile;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuote;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteStrategy;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteTemplate;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.CustomerOverview;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.QuoteAiChatResult;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.QuoteOverview;
import com.yupi.yuaiagent.knowflow.erp.quote.model.QuoteAssistantModels.SalesOrderOverview;
import com.yupi.yuaiagent.knowflow.erp.quote.service.QuoteAssistantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow/erp-ai/quote")
@Tag(name = "ERP AI Quote Assistant", description = "RFQ upload, customer/product confirmation, pricing confirmation, approval and output")
public class QuoteAssistantController {

    @Resource
    private QuoteAssistantService quoteAssistantService;

    @Operation(summary = "Customer list")
    @GetMapping("/customers")
    public List<ErpCustomer> listCustomers(@RequestParam(required = false) String keyword) {
        return quoteAssistantService.listCustomers(keyword);
    }

    @Operation(summary = "Create customer")
    @PostMapping("/customers")
    public CustomerOverview createCustomer(@RequestBody Map<String, Object> body) {
        return quoteAssistantService.createCustomer(body);
    }

    @Operation(summary = "Customer quote profile")
    @GetMapping("/customers/{customerId}")
    public CustomerOverview getCustomer(@PathVariable Long customerId) {
        return quoteAssistantService.getCustomerOverview(customerId);
    }

    @Operation(summary = "Update customer quote profile")
    @PutMapping("/customers/{customerId}/quote-profile")
    public ErpCustomerQuoteProfile updateQuoteProfile(@PathVariable Long customerId, @RequestBody Map<String, Object> body) {
        return quoteAssistantService.updateQuoteProfile(customerId, body);
    }

    @Operation(summary = "Pricing strategies")
    @GetMapping("/strategies")
    public List<ErpQuoteStrategy> listStrategies() {
        return quoteAssistantService.listStrategies();
    }

    @Operation(summary = "Output templates")
    @GetMapping("/templates")
    public List<ErpQuoteTemplate> listTemplates(@RequestParam(required = false) String type) {
        return quoteAssistantService.listTemplates(type);
    }

    @Operation(summary = "Quote list")
    @GetMapping("/quotes")
    public List<ErpQuote> listQuotes(@RequestParam(required = false) String keyword,
                                     @RequestParam(required = false) String status,
                                     @RequestParam(required = false) Long customerId) {
        return quoteAssistantService.listQuotes(keyword, status, customerId);
    }

    @Operation(summary = "Create quote")
    @PostMapping("/quotes")
    public QuoteOverview createQuote(@RequestBody Map<String, Object> body) {
        return quoteAssistantService.createQuote(body);
    }

    @Operation(summary = "Quote detail")
    @GetMapping("/quotes/{quoteId}")
    public QuoteOverview getQuote(@PathVariable Long quoteId) {
        return quoteAssistantService.getQuoteOverview(quoteId);
    }

    @Operation(summary = "Add quote line")
    @PostMapping("/quotes/{quoteId}/lines")
    public QuoteOverview addLine(@PathVariable Long quoteId, @RequestBody Map<String, Object> body) {
        return quoteAssistantService.addLine(quoteId, body);
    }

    @Operation(summary = "Update quote line")
    @PutMapping("/quotes/{quoteId}/lines/{lineId}")
    public QuoteOverview updateLine(@PathVariable Long quoteId, @PathVariable Long lineId, @RequestBody Map<String, Object> body) {
        return quoteAssistantService.updateLine(quoteId, lineId, body);
    }

    @Operation(summary = "Delete quote line")
    @DeleteMapping("/quotes/{quoteId}/lines/{lineId}")
    public QuoteOverview deleteLine(@PathVariable Long quoteId, @PathVariable Long lineId) {
        return quoteAssistantService.deleteLine(quoteId, lineId);
    }

    @Operation(summary = "Upload and parse RFQ")
    @PostMapping(value = "/quotes/{quoteId}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public QuoteOverview uploadRfq(@PathVariable Long quoteId, @RequestPart("file") MultipartFile file) {
        return quoteAssistantService.uploadAndParseRfq(quoteId, file);
    }

    @Operation(summary = "Paste and parse RFQ text")
    @PostMapping("/quotes/{quoteId}/paste-rfq")
    public QuoteOverview pasteRfq(@PathVariable Long quoteId, @RequestBody Map<String, Object> body) {
        return quoteAssistantService.pasteRfq(quoteId, body);
    }

    @Operation(summary = "Download quote file")
    @GetMapping("/quotes/{quoteId}/files/{fileId}/download")
    public ResponseEntity<org.springframework.core.io.Resource> downloadQuoteFile(@PathVariable Long quoteId, @PathVariable Long fileId) {
        org.springframework.core.io.Resource resource = quoteAssistantService.downloadQuoteFile(quoteId, fileId);
        return ResponseEntity.ok()
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    @Operation(summary = "Match ERP products")
    @PostMapping("/quotes/{quoteId}/match-products")
    public QuoteOverview matchProducts(@PathVariable Long quoteId) {
        return quoteAssistantService.matchProducts(quoteId);
    }

    @Operation(summary = "Manual product match")
    @PutMapping("/quotes/{quoteId}/lines/{lineId}/match")
    public QuoteOverview updateLineMatch(@PathVariable Long quoteId, @PathVariable Long lineId, @RequestBody Map<String, Object> body) {
        return quoteAssistantService.updateLineMatch(quoteId, lineId, body);
    }

    @Operation(summary = "Select product match candidate")
    @PostMapping("/quotes/{quoteId}/lines/{lineId}/match-candidates/{candidateId}/select")
    public QuoteOverview selectMatchCandidate(@PathVariable Long quoteId,
                                              @PathVariable Long lineId,
                                              @PathVariable Long candidateId,
                                              @RequestBody(required = false) Map<String, Object> body) {
        return quoteAssistantService.selectMatchCandidate(quoteId, lineId, candidateId, body == null ? Map.of() : body);
    }

    @Operation(summary = "Mark temporary product")
    @PostMapping("/quotes/{quoteId}/lines/{lineId}/temporary-product")
    public QuoteOverview markTemporaryProduct(@PathVariable Long quoteId, @PathVariable Long lineId, @RequestBody Map<String, Object> body) {
        return quoteAssistantService.markTemporaryProduct(quoteId, lineId, body);
    }

    @Operation(summary = "Calculate quote price")
    @PostMapping("/quotes/{quoteId}/calculate")
    public QuoteOverview calculatePrice(@PathVariable Long quoteId, @RequestBody Map<String, Object> body) {
        return quoteAssistantService.calculatePrice(quoteId, body);
    }

    @Operation(summary = "Validate quote risks")
    @PostMapping("/quotes/{quoteId}/validate")
    public QuoteOverview validateQuote(@PathVariable Long quoteId) {
        return quoteAssistantService.validateQuote(quoteId);
    }

    @Operation(summary = "Submit approval")
    @PostMapping("/quotes/{quoteId}/submit-approval")
    public QuoteOverview submitApproval(@PathVariable Long quoteId, @RequestBody(required = false) Map<String, Object> body) {
        return quoteAssistantService.submitApproval(quoteId, body == null ? Map.of() : body);
    }

    @Operation(summary = "Approve quote")
    @PostMapping("/quotes/{quoteId}/approve")
    public QuoteOverview approveQuote(@PathVariable Long quoteId, @RequestBody Map<String, Object> body) {
        return quoteAssistantService.approveQuote(quoteId, body);
    }

    @Operation(summary = "Export quote")
    @PostMapping("/quotes/{quoteId}/export")
    public QuoteOverview exportQuote(@PathVariable Long quoteId, @RequestBody Map<String, Object> body) {
        return quoteAssistantService.exportQuote(quoteId, body);
    }

    @Operation(summary = "Accept quote and create sales order draft")
    @PostMapping("/quotes/{quoteId}/accept")
    public QuoteOverview acceptQuote(@PathVariable Long quoteId, @RequestBody(required = false) Map<String, Object> body) {
        return quoteAssistantService.acceptQuote(quoteId, body == null ? Map.of() : body);
    }

    @Operation(summary = "Create sales order draft from accepted quote")
    @PostMapping("/quotes/{quoteId}/sales-order-draft")
    public SalesOrderOverview createSalesOrderDraft(@PathVariable Long quoteId, @RequestBody(required = false) Map<String, Object> body) {
        return quoteAssistantService.createSalesOrderDraft(quoteId, body == null ? Map.of() : body);
    }

    @Operation(summary = "Quote AI chat")
    @PostMapping("/quotes/{quoteId}/chat")
    public QuoteAiChatResult chat(@PathVariable Long quoteId, @RequestBody Map<String, Object> body) {
        return quoteAssistantService.chat(quoteId, body);
    }
}
