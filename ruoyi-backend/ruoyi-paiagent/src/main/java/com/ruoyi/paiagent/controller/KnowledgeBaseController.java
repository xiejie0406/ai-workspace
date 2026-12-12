package com.ruoyi.paiagent.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;

import com.ruoyi.paiagent.common.Result;
import com.ruoyi.paiagent.dto.KnowledgeBaseRequest;
import com.ruoyi.paiagent.dto.KnowledgePreviewRequest;
import com.ruoyi.paiagent.dto.KnowledgeSearchRequest;
import com.ruoyi.paiagent.dto.KnowledgeTextImportRequest;
import com.ruoyi.paiagent.service.KnowledgeBaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@Tag(name = "知识库管理接口")
@RestController("paiagentKnowledgeBaseController")
@RequestMapping("/paiagent/knowledge-bases")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="paiagent", name="enabled", havingValue="true")
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;

    public KnowledgeBaseController(KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    @Operation(summary = "查询知识库列表")
    @GetMapping
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:knowledge:list')")
    public Result<List<Map<String, Object>>> listKnowledgeBases() {
        return Result.success(knowledgeBaseService.listKnowledgeBases());
    }

    @Operation(summary = "创建知识库")
    @Log(title="PaiAgent知识库", businessType=BusinessType.INSERT, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:knowledge:edit')")
    public Result<Map<String, Object>> createKnowledgeBase(@Valid @RequestBody KnowledgeBaseRequest request) {
        return Result.success(knowledgeBaseService.createKnowledgeBase(request));
    }

    @Operation(summary = "获取知识库详情")
    @GetMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:knowledge:query')")
    public Result<Map<String, Object>> getKnowledgeBase(@PathVariable Long id) {
        return Result.success(knowledgeBaseService.getKnowledgeBase(id));
    }

    @Operation(summary = "删除知识库")
    @Log(title="PaiAgent知识库", businessType=BusinessType.DELETE, isSaveRequestData=false, isSaveResponseData=false)
    @DeleteMapping("/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:knowledge:edit')")
    public Result<Void> deleteKnowledgeBase(@PathVariable Long id) {
        knowledgeBaseService.deleteKnowledgeBase(id);
        return Result.success();
    }

    @Operation(summary = "导入粘贴文本")
    @Log(title="PaiAgent知识库", businessType=BusinessType.IMPORT, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping("/{id}/documents/text")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:knowledge:edit')")
    public Result<Map<String, Object>> importText(@PathVariable Long id,
                                                  @Valid @RequestBody KnowledgeTextImportRequest request) {
        return Result.success(knowledgeBaseService.importText(id, request));
    }

    @Operation(summary = "上传文本文件")
    @Log(title="PaiAgent知识库", businessType=BusinessType.IMPORT, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping("/{id}/documents/upload")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:knowledge:edit')")
    public Result<Map<String, Object>> uploadText(@PathVariable Long id,
                                                  @RequestParam("file") MultipartFile file) throws Exception {
        return Result.success(knowledgeBaseService.uploadTextFile(id, file));
    }

    @Operation(summary = "查询知识库文档")
    @GetMapping("/{id}/documents")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:knowledge:list')")
    public Result<List<Map<String, Object>>> listDocuments(@PathVariable Long id) {
        return Result.success(knowledgeBaseService.listDocuments(id));
    }

    @Operation(summary = "预览文档分片")
    @Log(title="PaiAgent知识库", businessType=BusinessType.OTHER, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping("/{id}/documents/{documentId}/preview-chunks")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:knowledge:edit')")
    public Result<List<Map<String, Object>>> previewChunks(@PathVariable Long id,
                                                           @PathVariable Long documentId,
                                                           @RequestBody(required = false) KnowledgePreviewRequest request) {
        return Result.success(knowledgeBaseService.previewChunks(id, documentId, request));
    }

    @Operation(summary = "建立文档索引")
    @Log(title="PaiAgent知识库", businessType=BusinessType.INSERT, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping("/{id}/documents/{documentId}/index")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:knowledge:edit')")
    public Result<Map<String, Object>> indexDocument(@PathVariable Long id,
                                                     @PathVariable Long documentId) {
        return Result.success(knowledgeBaseService.indexDocument(id, documentId));
    }

    @Operation(summary = "检索测试")
    @Log(title="PaiAgent知识库", businessType=BusinessType.OTHER, isSaveRequestData=false, isSaveResponseData=false)
    @PostMapping("/{id}/search")
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:knowledge:edit')")
    public Result<Map<String, Object>> search(@PathVariable Long id,
                                              @Valid @RequestBody KnowledgeSearchRequest request) {
        return Result.success(knowledgeBaseService.search(id, request));
    }
}
