package com.yupi.yuaiagent.knowflow.erp.product.controller;

import com.yupi.yuaiagent.knowflow.erp.product.entity.ErpAiSession;
import com.yupi.yuaiagent.knowflow.erp.product.entity.Product;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAttachment;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAttributeTemplate;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductCategory;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductDedupCandidate;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.CategoryTreeNode;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductCustomerPart;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportAuditLog;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportError;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportTask;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductParseLog;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductQualityIssue;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductSupplierPart;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductUnit;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAiAction;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAiEvalCase;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.AiChatRequest;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.AiChatResponse;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductAiSuggestion;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductDetailBundle;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductGovernanceSummary;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductImportOverview;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductListResult;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductOptions;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductActionResult;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.SimilarProduct;
import com.yupi.yuaiagent.knowflow.erp.product.service.ProductAiActionService;
import com.yupi.yuaiagent.knowflow.erp.product.service.ProductAiEvalService;
import com.yupi.yuaiagent.knowflow.erp.product.service.ProductAssistantService;
import com.yupi.yuaiagent.knowflow.erp.product.service.ProductChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.http.MediaType;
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
@RequestMapping("/knowflow/erp-ai/item")
@Tag(name = "ERP AI 商品助手", description = "商品资料导入助手后端接口")
public class ProductAssistantController {

    @Resource
    private ProductAssistantService productAssistantService;
    @Resource
    private ProductChatService productChatService;
    @Resource
    private ProductAiActionService productAiActionService;
    @Resource
    private ProductAiEvalService productAiEvalService;

    @Operation(summary = "商品助手会话列表")
    @GetMapping("/sessions")
    public List<ErpAiSession> listSessions() {
        return productAssistantService.listSessions();
    }

    @Operation(summary = "商品主数据列表")
    @GetMapping("/products")
    public ProductListResult listProducts(@RequestParam Map<String, Object> params) {
        return productAssistantService.listProducts(params);
    }

    @Operation(summary = "商品主数据筛选项")
    @GetMapping("/products/options")
    public ProductOptions productOptions() {
        return productAssistantService.productOptions();
    }

    @Operation(summary = "商品主数据治理概览")
    @GetMapping("/governance/summary")
    public ProductGovernanceSummary governanceSummary() {
        return productAssistantService.governanceSummary();
    }

    @Operation(summary = "商品分类树")
    @GetMapping("/categories")
    public List<CategoryTreeNode> listCategories() {
        return productAssistantService.listCategories();
    }

    @Operation(summary = "保存商品分类")
    @PostMapping("/categories")
    public ProductCategory saveCategory(@RequestBody Map<String, Object> body) {
        return productAssistantService.saveCategory(body);
    }

    @Operation(summary = "商品主数据详情")
    @GetMapping("/products/{productId}")
    public Product getProduct(@PathVariable Long productId) {
        return productAssistantService.getProduct(productId);
    }

    @Operation(summary = "商品资料完整详情")
    @GetMapping("/products/{productId}/bundle")
    public ProductDetailBundle getProductBundle(@PathVariable Long productId) {
        return productAssistantService.getProductDetailBundle(productId);
    }

    @Operation(summary = "修改商品主数据")
    @PutMapping("/products/{productId}")
    public Product updateProduct(@PathVariable Long productId, @RequestBody Map<String, Object> body) {
        return productAssistantService.updateProduct(productId, body);
    }

    @Operation(summary = "删除商品主数据")
    @DeleteMapping("/products/{productId}")
    public Boolean deleteProduct(@PathVariable Long productId) {
        productAssistantService.deleteProduct(productId);
        return true;
    }

    @Operation(summary = "相似商品 Top 20")
    @GetMapping("/products/{productId}/similar")
    public List<SimilarProduct> listSimilarProducts(@PathVariable Long productId) {
        return productAssistantService.listSimilarProducts(productId);
    }

    @Operation(summary = "执行商品资料页 AI Action")
    @PostMapping("/products/actions")
    public ProductActionResult executeProductMasterAction(@RequestBody Map<String, Object> body) {
        return productAssistantService.executeProductMasterAction(body);
    }

    @Operation(summary = "客户料号列表")
    @GetMapping("/products/{productId}/customer-parts")
    public List<ProductCustomerPart> listCustomerParts(@PathVariable Long productId) {
        return productAssistantService.listCustomerParts(productId);
    }

    @Operation(summary = "保存客户料号")
    @PostMapping("/products/{productId}/customer-parts")
    public ProductCustomerPart saveCustomerPart(@PathVariable Long productId, @RequestBody Map<String, Object> body) {
        return productAssistantService.saveCustomerPart(productId, body);
    }

    @Operation(summary = "删除客户料号")
    @DeleteMapping("/products/{productId}/customer-parts/{partId}")
    public Boolean deleteCustomerPart(@PathVariable Long productId, @PathVariable Long partId) {
        productAssistantService.deleteCustomerPart(productId, partId);
        return true;
    }

    @Operation(summary = "供应商料号列表")
    @GetMapping("/products/{productId}/supplier-parts")
    public List<ProductSupplierPart> listSupplierParts(@PathVariable Long productId) {
        return productAssistantService.listSupplierParts(productId);
    }

    @Operation(summary = "保存供应商料号")
    @PostMapping("/products/{productId}/supplier-parts")
    public ProductSupplierPart saveSupplierPart(@PathVariable Long productId, @RequestBody Map<String, Object> body) {
        return productAssistantService.saveSupplierPart(productId, body);
    }

    @Operation(summary = "删除供应商料号")
    @DeleteMapping("/products/{productId}/supplier-parts/{partId}")
    public Boolean deleteSupplierPart(@PathVariable Long productId, @PathVariable Long partId) {
        productAssistantService.deleteSupplierPart(productId, partId);
        return true;
    }

    @Operation(summary = "商品附件列表")
    @GetMapping("/products/{productId}/attachments")
    public List<ProductAttachment> listAttachments(@PathVariable Long productId) {
        return productAssistantService.listAttachments(productId);
    }

    @Operation(summary = "保存商品附件元数据")
    @PostMapping("/products/{productId}/attachments")
    public ProductAttachment saveAttachment(@PathVariable Long productId, @RequestBody Map<String, Object> body) {
        return productAssistantService.saveAttachment(productId, body);
    }

    @Operation(summary = "商品导入任务列表")
    @GetMapping("/tasks")
    public List<ProductImportTask> listTasks(@RequestParam(required = false) Long sessionId) {
        return productAssistantService.listTasks(sessionId);
    }

    @Operation(summary = "创建商品导入任务")
    @PostMapping("/tasks")
    public ProductImportOverview createTask(@RequestBody Map<String, Object> body) {
        return productAssistantService.createTask(body);
    }

    @Operation(summary = "商品导入任务详情")
    @GetMapping("/tasks/{taskId}")
    public ProductImportOverview getTask(@PathVariable Long taskId) {
        return productAssistantService.getTaskOverview(taskId);
    }

    @Operation(summary = "应用 AI 错误修复建议")
    @PostMapping("/tasks/{taskId}/errors/{errorId}/apply-fix")
    public ProductImportOverview applyErrorFix(@PathVariable Long taskId, @PathVariable Long errorId) {
        return productAssistantService.applyErrorFix(taskId, errorId);
    }

    @Operation(summary = "AI 字段映射建议")
    @PostMapping("/tasks/{taskId}/ai-map")
    public List<ProductAiSuggestion> suggestFieldMapping(@PathVariable Long taskId) {
        return productAssistantService.suggestFieldMapping(taskId);
    }

    @Operation(summary = "AI 商品草稿行修正建议")
    @PostMapping("/tasks/{taskId}/ai-fix")
    public List<ProductAiSuggestion> suggestRowFix(@PathVariable Long taskId) {
        return productAssistantService.suggestRowFix(taskId);
    }

    @Operation(summary = "AI 商品语义判重")
    @PostMapping("/tasks/{taskId}/dedup-check")
    public ProductImportOverview dedupCheck(@PathVariable Long taskId) {
        return productAssistantService.dedupCheck(taskId);
    }

    @Operation(summary = "提交商品判重人工决策")
    @PostMapping("/tasks/{taskId}/dedup-decisions")
    public ProductImportOverview decideDedupCandidate(@PathVariable Long taskId, @RequestBody Map<String, Object> body) {
        return productAssistantService.decideDedupCandidate(taskId, body);
    }

    @Operation(summary = "AI 商品数据清洗")
    @PostMapping("/tasks/{taskId}/ai-cleanup")
    public ProductImportOverview aiCleanup(@PathVariable Long taskId) {
        return productAssistantService.aiCleanup(taskId);
    }

    @Operation(summary = "还原 AI 清洗结果")
    @PostMapping("/tasks/{taskId}/rows/{rowId}/cleanup/restore")
    public ProductImportOverview restoreCleanup(@PathVariable Long taskId,
                                                @PathVariable Long rowId,
                                                @RequestBody(required = false) Map<String, Object> body) {
        String fieldName = body == null ? null : (String) body.get("fieldName");
        return productAssistantService.restoreCleanup(taskId, rowId, fieldName);
    }

    @Operation(summary = "商品资料文件列表")
    @GetMapping("/tasks/{taskId}/files")
    public List<com.yupi.yuaiagent.knowflow.erp.product.entity.ErpAiFile> listTaskFiles(@PathVariable Long taskId) {
        return productAssistantService.listTaskFiles(taskId);
    }

    @Operation(summary = "标记商品资料文件需要人工复核")
    @PostMapping("/files/{fileId}/mark-manual-review")
    public ProductImportOverview markFileManualReview(@PathVariable Long fileId,
                                                      @RequestBody(required = false) Map<String, Object> body) {
        return productAssistantService.markFileManualReview(fileId, body == null ? Map.of() : body);
    }

    @Operation(summary = "重建单个商品语义向量")
    @PostMapping("/products/{productId}/semantic-vector/rebuild")
    public Product rebuildProductSemanticVector(@PathVariable Long productId) {
        return productAssistantService.rebuildProductSemanticVector(productId);
    }

    @Operation(summary = "重建全部商品语义向量")
    @PostMapping("/products/semantic-vector/rebuild-all")
    public Map<String, Object> rebuildAllProductSemanticVectors() {
        return productAssistantService.rebuildAllProductSemanticVectors();
    }

    @Operation(summary = "AI 评估用例列表")
    @GetMapping("/ai-eval/cases")
    public List<ProductAiEvalCase> listAiEvalCases(@RequestParam(required = false) String caseType) {
        return productAiEvalService.listCases(caseType);
    }

    @Operation(summary = "AI 质量评估运行详情")
    @GetMapping("/ai-eval/runs/{runId}")
    public Map<String, Object> getAiEvalRun(@PathVariable Long runId) {
        return productAiEvalService.runDetail(runId);
    }

    @Operation(summary = "AI 商品助手对话（意图解析 + Action 生成）")
    @PostMapping("/chat")
    public AiChatResponse chatAssist(@RequestBody AiChatRequest request) {
        return productChatService.chat(request);
    }

    @Operation(summary = "执行 AI Action")
    @PostMapping("/actions/execute")
    public ProductImportOverview executeAction(@RequestBody Map<String, Object> body) {
        String actionId = (String) body.get("actionId");
        Long userId = body.get("userId") instanceof Number n ? n.longValue() : null;
        return productAiActionService.executeAction(actionId, userId);
    }

    @Operation(summary = "取消 AI Action")
    @PostMapping("/actions/{actionId}/cancel")
    public void cancelAction(@PathVariable String actionId) {
        productAiActionService.cancelAction(actionId);
    }

    @Operation(summary = "撤销 AI Action")
    @PostMapping("/actions/{actionId}/revert")
    public ProductImportOverview revertAction(@PathVariable String actionId,
                                               @RequestBody(required = false) Map<String, Object> body) {
        Long userId = body != null && body.get("userId") instanceof Number n ? n.longValue() : null;
        return productAiActionService.revertAction(actionId, userId);
    }

    @Operation(summary = "上传并解析商品资料")
    @PostMapping(value = "/tasks/{taskId}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProductImportOverview uploadFile(
            @PathVariable Long taskId,
            @RequestPart("file") MultipartFile file) {
        return productAssistantService.uploadAndParse(taskId, file);
    }

    @Operation(summary = "修改字段映射")
    @PutMapping("/tasks/{taskId}/mappings/{mappingId}")
    public ProductImportOverview updateMapping(
            @PathVariable Long taskId,
            @PathVariable Long mappingId,
            @RequestBody Map<String, Object> body) {
        return productAssistantService.updateMapping(taskId, mappingId, body);
    }

    @Operation(summary = "修改商品草稿行")
    @PutMapping("/tasks/{taskId}/rows/{rowId}")
    public ProductImportOverview updateRow(
            @PathVariable Long taskId,
            @PathVariable Long rowId,
            @RequestBody Map<String, Object> body) {
        return productAssistantService.updateRow(taskId, rowId, body);
    }

    @Operation(summary = "校验商品导入任务")
    @PostMapping("/tasks/{taskId}/validate")
    public ProductImportOverview validate(@PathVariable Long taskId) {
        return productAssistantService.validateTask(taskId);
    }

    @Operation(summary = "人工确认商品导入")
    @PostMapping("/tasks/{taskId}/confirm")
    public ProductImportOverview confirm(@PathVariable Long taskId) {
        return productAssistantService.confirmTask(taskId);
    }

    @Operation(summary = "写入商品主表 product")
    @PostMapping("/tasks/{taskId}/import")
    public ProductImportOverview importProducts(@PathVariable Long taskId) {
        return productAssistantService.importTask(taskId);
    }
}
