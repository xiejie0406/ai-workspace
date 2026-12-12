package com.yupi.yuaiagent.knowflow.controller;

import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.ChatMessage;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.ChatSession;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.Citation;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.DashboardOverview;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.DashboardStat;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.DocumentChunk;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.DocumentItem;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.IngestionStep;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.KnowledgeChatResponse;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.KnowledgeBase;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.MissedQuestion;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.QaLog;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.QualityTask;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.RiskItem;
import com.yupi.yuaiagent.knowflow.service.KnowFlowDatabaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * KnowFlow 业务接口。
 */
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController
@RequestMapping("/knowflow")
@Tag(name = "KnowFlow 业务接口", description = "企业知识库 Agent 平台的传统业务接口")
public class KnowFlowController {

    @Resource
    private KnowFlowDatabaseService knowFlowService;

    @Operation(summary = "工作台总览")
    @GetMapping("/dashboard/overview")
    public DashboardOverview getDashboardOverview() {
        return knowFlowService.getDashboardOverview();
    }

    @Operation(summary = "工作台指标卡")
    @GetMapping("/dashboard/stats")
    public List<DashboardStat> getDashboardStats() {
        return knowFlowService.getDashboardStats();
    }

    @Operation(summary = "工作台风险队列")
    @GetMapping("/dashboard/risk-queue")
    public List<RiskItem> getRisks() {
        return knowFlowService.getRisks();
    }

    @Operation(summary = "未命中问题建议")
    @GetMapping("/dashboard/missed-questions")
    public List<MissedQuestion> getMissedQuestions() {
        return knowFlowService.getMissedQuestions();
    }

    @Operation(summary = "知识库列表")
    @GetMapping("/kb")
    public List<KnowledgeBase> listKnowledgeBases(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category) {
        return knowFlowService.listKnowledgeBases(keyword, category);
    }

    @Operation(summary = "知识库详情")
    @GetMapping("/kb/{id}")
    public ResponseEntity<KnowledgeBase> getKnowledgeBase(@PathVariable String id) {
        return knowFlowService.getKnowledgeBase(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Operation(summary = "创建知识库")
    @PostMapping("/kb")
    public KnowledgeBase createKnowledgeBase(@RequestBody Map<String, Object> body) {
        return knowFlowService.createKnowledgeBase(body);
    }

    @Operation(summary = "文档列表")
    @GetMapping("/documents")
    public List<DocumentItem> listDocuments(
            @RequestParam(required = false) String kbId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return knowFlowService.listDocuments(kbId, type, status, keyword);
    }

    @Operation(summary = "创建上传文档记录")
    @PostMapping("/documents/upload")
    public DocumentItem createUploadDocument(@RequestBody Map<String, Object> body) {
        return knowFlowService.createUploadDocument(body);
    }

    @Operation(summary = "上传并解析文档")
    @PostMapping(value = "/documents/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentItem uploadDocumentFile(
            @RequestParam String kbId,
            @RequestPart("file") MultipartFile file) {
        return knowFlowService.uploadDocumentFile(kbId, file);
    }

    @Operation(summary = "创建网页入库记录")
    @PostMapping("/documents/url")
    public DocumentItem createUrlDocument(@RequestBody Map<String, Object> body) {
        return knowFlowService.createUrlDocument(body);
    }

    @Operation(summary = "重试文档解析")
    @PostMapping("/documents/{id}/retry")
    public ResponseEntity<DocumentItem> retryDocument(@PathVariable Long id) {
        return knowFlowService.retryDocument(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Operation(summary = "重建文档索引")
    @PostMapping("/documents/{id}/reindex")
    public ResponseEntity<DocumentItem> reindexDocument(@PathVariable Long id) {
        return knowFlowService.reindexDocument(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Operation(summary = "入库任务步骤")
    @GetMapping("/documents/ingestion-steps")
    public List<IngestionStep> getIngestionSteps(
            @RequestParam(required = false) String kbId,
            @RequestParam(required = false) Long documentId) {
        return knowFlowService.getIngestionSteps(kbId, documentId);
    }

    @Operation(summary = "文档分段列表")
    @GetMapping("/chunks")
    public List<DocumentChunk> listChunks(@RequestParam(required = false) Long documentId) {
        return knowFlowService.listChunks(documentId);
    }

    @Operation(summary = "编辑文档分段")
    @PutMapping("/chunks/{id}")
    public ResponseEntity<DocumentChunk> updateChunk(@PathVariable String id, @RequestBody Map<String, Object> body) {
        return knowFlowService.updateChunk(id, body)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Operation(summary = "禁用文档分段")
    @PostMapping("/chunks/{id}/disable")
    public ResponseEntity<DocumentChunk> disableChunk(@PathVariable String id) {
        return knowFlowService.setChunkEnabled(id, false)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Operation(summary = "启用文档分段")
    @PostMapping("/chunks/{id}/enable")
    public ResponseEntity<DocumentChunk> enableChunk(@PathVariable String id) {
        return knowFlowService.setChunkEnabled(id, true)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Operation(summary = "问答会话")
    @GetMapping("/chat/sessions")
    public List<ChatSession> getChatSessions(@RequestParam(required = false) String kbId) {
        return knowFlowService.getChatSessions(kbId);
    }

    @Operation(summary = "初始问答消息")
    @GetMapping("/chat/messages")
    public List<ChatMessage> getInitialMessages(@RequestParam(required = false) Long sessionId) {
        return knowFlowService.getChatMessages(sessionId);
    }

    @Operation(summary = "KnowFlow RAG 问答")
    @PostMapping("/chat/ask")
    public KnowledgeChatResponse askKnowledgeBase(@RequestBody Map<String, Object> body) {
        return knowFlowService.askKnowledgeBase(body);
    }

    @Operation(summary = "引用来源")
    @GetMapping("/citations")
    public List<Citation> getCitations(
            @RequestParam(required = false) Long qaLogId,
            @RequestParam(required = false) Long sessionId) {
        return knowFlowService.getCitations(qaLogId, sessionId);
    }

    @Operation(summary = "问答日志列表")
    @GetMapping("/qa-logs")
    public List<QaLog> listQaLogs(
            @RequestParam(required = false) String quality,
            @RequestParam(required = false) String risk,
            @RequestParam(required = false) String keyword) {
        return knowFlowService.listQaLogs(quality, risk, keyword);
    }

    @Operation(summary = "创建问答日志")
    @PostMapping("/qa-logs")
    public QaLog createQaLog(@RequestBody Map<String, Object> body) {
        return knowFlowService.createQaLog(body);
    }

    @Operation(summary = "质量任务列表")
    @GetMapping("/quality-tasks")
    public List<QualityTask> listQualityTasks() {
        return knowFlowService.listQualityTasks();
    }

    @Operation(summary = "创建质量任务")
    @PostMapping("/quality-tasks")
    public QualityTask createQualityTask(@RequestBody Map<String, Object> body) {
        return knowFlowService.createQualityTask(body);
    }
}
