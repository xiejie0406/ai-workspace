package com.yupi.yuaiagent.knowflow.erp.aitask.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ErpAiFile;
import com.yupi.yuaiagent.knowflow.erp.product.entity.Product;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportAuditLog;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductImportTask;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ErpAiFileMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductImportAuditLogMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductImportTaskMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductMapper;
import com.yupi.yuaiagent.knowflow.erp.product.model.ProductAssistantModels.ProductImportOverview;
import com.yupi.yuaiagent.knowflow.erp.product.service.ProductAssistantService;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuote;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteAuditLog;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteFile;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteParseJob;
import com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteReviewTask;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteAuditLogMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteFileMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteLineMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteParseJobMapper;
import com.yupi.yuaiagent.knowflow.erp.quote.mapper.ErpQuoteReviewTaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public class ErpAiTaskCenterService {

    public static final String TASK_TYPE_PRODUCT_IMPORT = "product_import";
    public static final String TASK_TYPE_RFQ_PARSE = "rfq_parse";

    private final ProductImportTaskMapper productImportTaskMapper;
    private final ErpAiFileMapper erpAiFileMapper;
    private final ProductMapper productMapper;
    private final ProductImportAuditLogMapper productAuditLogMapper;
    private final ProductAssistantService productAssistantService;
    private final ErpQuoteParseJobMapper quoteParseJobMapper;
    private final ErpQuoteFileMapper quoteFileMapper;
    private final ErpQuoteMapper quoteMapper;
    private final ErpQuoteLineMapper quoteLineMapper;
    private final ErpQuoteReviewTaskMapper quoteReviewTaskMapper;
    private final ErpQuoteAuditLogMapper quoteAuditLogMapper;

    public ErpAiTaskCenterService(ProductImportTaskMapper productImportTaskMapper,
                                  ErpAiFileMapper erpAiFileMapper,
                                  ProductMapper productMapper,
                                  ProductImportAuditLogMapper productAuditLogMapper,
                                  ProductAssistantService productAssistantService,
                                  ErpQuoteParseJobMapper quoteParseJobMapper,
                                  ErpQuoteFileMapper quoteFileMapper,
                                  ErpQuoteMapper quoteMapper,
                                  ErpQuoteLineMapper quoteLineMapper,
                                  ErpQuoteReviewTaskMapper quoteReviewTaskMapper,
                                  ErpQuoteAuditLogMapper quoteAuditLogMapper) {
        this.productImportTaskMapper = productImportTaskMapper;
        this.erpAiFileMapper = erpAiFileMapper;
        this.productMapper = productMapper;
        this.productAuditLogMapper = productAuditLogMapper;
        this.productAssistantService = productAssistantService;
        this.quoteParseJobMapper = quoteParseJobMapper;
        this.quoteFileMapper = quoteFileMapper;
        this.quoteMapper = quoteMapper;
        this.quoteLineMapper = quoteLineMapper;
        this.quoteReviewTaskMapper = quoteReviewTaskMapper;
        this.quoteAuditLogMapper = quoteAuditLogMapper;
    }

    public AiTaskListResponse listTasks(String taskType, String status, boolean failedOnly) {
        List<AiTaskView> tasks = new ArrayList<>();
        if (!StringUtils.hasText(taskType) || TASK_TYPE_PRODUCT_IMPORT.equals(taskType)) {
            tasks.addAll(listProductImportTasks());
        }
        if (!StringUtils.hasText(taskType) || TASK_TYPE_RFQ_PARSE.equals(taskType)) {
            tasks.addAll(listQuoteParseTasks());
        }
        List<AiTaskView> filtered = tasks.stream()
                .filter(task -> !StringUtils.hasText(status) || Objects.equals(task.status(), status))
                .filter(task -> !failedOnly || isFailedStatus(task.status()) || positive(task.failedCount()) || positive(task.errorCount()))
                .sorted(Comparator.comparing(AiTaskView::updatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        return new AiTaskListResponse(filtered, buildSummary(filtered));
    }

    public AiTaskDetail getTaskDetail(String taskType, Long taskId) {
        if (TASK_TYPE_PRODUCT_IMPORT.equals(taskType)) {
            ProductImportTask task = requireProductTask(taskId);
            List<AiTaskFileView> files = productFiles(taskId).stream().map(this::toProductFileView).toList();
            List<AiTaskAuditLogView> auditLogs = listProductAuditLogs(taskId).stream()
                    .map(log -> toProductAuditView(log, taskId))
                    .toList();
            List<String> errors = new ArrayList<>();
            if (StringUtils.hasText(task.getErrorMessage())) {
                errors.add(task.getErrorMessage());
            }
            return new AiTaskDetail(toProductTaskView(task), files, auditLogs, errors);
        }
        if (TASK_TYPE_RFQ_PARSE.equals(taskType)) {
            ErpQuoteParseJob job = requireQuoteParseJob(taskId);
            List<AiTaskFileView> files = quoteFiles(job).stream().map(this::toQuoteFileView).toList();
            List<AiTaskAuditLogView> auditLogs = listQuoteAuditLogs(job.getQuoteId()).stream()
                    .map(log -> toQuoteAuditView(log, taskId))
                    .toList();
            List<String> errors = new ArrayList<>();
            if (StringUtils.hasText(job.getErrorMessage())) {
                errors.add(job.getErrorMessage());
            }
            return new AiTaskDetail(toQuoteTaskView(job), files, auditLogs, errors);
        }
        throw new IllegalArgumentException("不支持的 AI 任务类型: " + taskType);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public AiTaskRetryResult retryTask(String taskType, Long taskId) {
        if (TASK_TYPE_PRODUCT_IMPORT.equals(taskType)) {
            ErpAiFile file = productFiles(taskId).stream()
                    .filter(item -> isFailedStatus(item.getParseStatus()))
                    .findFirst()
                    .orElseGet(() -> productFiles(taskId).stream().findFirst().orElse(null));
            if (file == null) {
                throw new IllegalArgumentException("当前商品导入任务没有可重试的来源文件");
            }
            ProductImportOverview overview = productAssistantService.retryParseFile(file.getId());
            Long resolvedTaskId = overview.task() == null ? taskId : overview.task().getId();
            return new AiTaskRetryResult("success", "已重新解析商品导入文件", getTaskDetail(taskType, resolvedTaskId));
        }
        if (TASK_TYPE_RFQ_PARSE.equals(taskType)) {
            ErpQuoteParseJob job = requireQuoteParseJob(taskId);
            quoteParseJobMapper.update(null, new LambdaUpdateWrapper<ErpQuoteParseJob>()
                    .eq(ErpQuoteParseJob::getId, taskId)
                    .set(ErpQuoteParseJob::getJobStatus, "retry_pending")
                    .set(ErpQuoteParseJob::getErrorMessage, null)
                    .set(ErpQuoteParseJob::getUpdatedAt, LocalDateTime.now()));
            if (job.getFileId() != null) {
                quoteFileMapper.update(null, new LambdaUpdateWrapper<ErpQuoteFile>()
                        .eq(ErpQuoteFile::getId, job.getFileId())
                        .set(ErpQuoteFile::getParseStatus, "pending"));
            }
            return new AiTaskRetryResult("pending", "已标记为待重试，请进入 AI 报价助手重新上传或粘贴 RFQ 核对", getTaskDetail(taskType, taskId));
        }
        throw new IllegalArgumentException("不支持的 AI 任务类型: " + taskType);
    }

    public List<AiTaskAuditLogView> listAuditLogs(String taskType, Long taskId) {
        List<AiTaskAuditLogView> logs = new ArrayList<>();
        if (!StringUtils.hasText(taskType) || TASK_TYPE_PRODUCT_IMPORT.equals(taskType)) {
            LambdaQueryWrapper<ProductImportAuditLog> wrapper = new LambdaQueryWrapper<ProductImportAuditLog>()
                    .orderByDesc(ProductImportAuditLog::getCreatedAt)
                    .last("limit 50");
            if (taskId != null && TASK_TYPE_PRODUCT_IMPORT.equals(taskType)) {
                wrapper.eq(ProductImportAuditLog::getTaskId, taskId);
            }
            productAuditLogMapper.selectList(wrapper).forEach(log -> logs.add(toProductAuditView(log, log.getTaskId())));
        }
        if (!StringUtils.hasText(taskType) || TASK_TYPE_RFQ_PARSE.equals(taskType)) {
            LambdaQueryWrapper<ErpQuoteAuditLog> wrapper = new LambdaQueryWrapper<ErpQuoteAuditLog>()
                    .orderByDesc(ErpQuoteAuditLog::getCreatedAt)
                    .last("limit 50");
            if (taskId != null && TASK_TYPE_RFQ_PARSE.equals(taskType)) {
                ErpQuoteParseJob job = requireQuoteParseJob(taskId);
                wrapper.eq(ErpQuoteAuditLog::getQuoteId, job.getQuoteId());
            }
            quoteAuditLogMapper.selectList(wrapper).forEach(log -> logs.add(toQuoteAuditView(log, taskId)));
        }
        return logs.stream()
                .sorted(Comparator.comparing(AiTaskAuditLogView::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(50)
                .toList();
    }

    private List<AiTaskView> listProductImportTasks() {
        return productImportTaskMapper.selectList(new LambdaQueryWrapper<ProductImportTask>()
                        .orderByDesc(ProductImportTask::getUpdatedAt)
                        .last("limit 100"))
                .stream()
                .map(this::toProductTaskView)
                .toList();
    }

    private List<AiTaskView> listQuoteParseTasks() {
        return quoteParseJobMapper.selectList(new LambdaQueryWrapper<ErpQuoteParseJob>()
                        .orderByDesc(ErpQuoteParseJob::getUpdatedAt)
                        .orderByDesc(ErpQuoteParseJob::getCreatedAt)
                        .last("limit 100"))
                .stream()
                .map(this::toQuoteTaskView)
                .toList();
    }

    private AiTaskView toProductTaskView(ProductImportTask task) {
        ErpAiFile file = productFiles(task.getId()).stream().findFirst().orElse(null);
        long targetCount = productMapper.selectCount(new LambdaQueryWrapper<Product>().eq(Product::getSourceTaskId, task.getId()));
        String status = normalizeProductStatus(task.getStatus());
        int success = firstPositive(task.getImportedCount(), task.getValidRows(), task.getNewCount(), task.getUpdateCount());
        int failed = firstPositive(task.getFailedCount(), task.getErrorRows());
        return new AiTaskView(
                task.getId(),
                text(task.getTaskNo(), "PI" + task.getId()),
                TASK_TYPE_PRODUCT_IMPORT,
                "商品导入",
                "商品资料",
                status,
                statusLabel(status),
                file == null ? "-" : text(file.getOriginalName(), "未命名文件"),
                file == null ? null : file.getFileType(),
                file == null ? null : file.getFileSize(),
                success,
                failed,
                number(task.getWarningRows()),
                number(task.getErrorRows()),
                targetCount > 0 ? "product" : null,
                task.getId(),
                targetCount > 0 ? "商品资料" : "待写入商品资料",
                "/knowflow/erp/products?sourceTaskId=" + task.getId(),
                (int) targetCount,
                task.getErrorMessage(),
                task.getCreatedBy() == null ? "-" : String.valueOf(task.getCreatedBy()),
                task.getCreatedAt(),
                latest(task.getUpdatedAt(), task.getCreatedAt()),
                isFailedStatus(status)
        );
    }

    private AiTaskView toQuoteTaskView(ErpQuoteParseJob job) {
        ErpQuoteFile file = job.getFileId() == null ? null : quoteFileMapper.selectById(job.getFileId());
        ErpQuote quote = job.getQuoteId() == null ? null : quoteMapper.selectById(job.getQuoteId());
        long lineCount = job.getQuoteId() == null ? 0 : quoteLineMapper.selectCount(new LambdaQueryWrapper<com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteLine>()
                .eq(com.yupi.yuaiagent.knowflow.erp.quote.entity.ErpQuoteLine::getQuoteId, job.getQuoteId()));
        long failedCount = quoteFailedCount(job);
        String status = normalizeQuoteStatus(job.getJobStatus());
        Long targetId = quote == null ? job.getQuoteId() : quote.getId();
        return new AiTaskView(
                job.getId(),
                "RFQ" + job.getId(),
                TASK_TYPE_RFQ_PARSE,
                "RFQ 识别",
                "客户报价",
                status,
                statusLabel(status),
                file == null ? "RFQ 文本/来源文档" : text(file.getOriginalName(), "未命名 RFQ"),
                file == null ? job.getEngineType() : file.getFileType(),
                file == null ? null : file.getFileSize(),
                (int) lineCount,
                (int) failedCount,
                pendingReviewCount(job.getQuoteId()),
                isFailedStatus(status) ? 1 : 0,
                targetId == null ? null : "quote",
                targetId,
                quote == null ? "报价单核对" : text(quote.getQuoteNo(), "报价单核对"),
                targetId == null ? "/knowflow/erp-ai/quote" : "/knowflow/erp/quotes?quoteId=" + targetId,
                targetId == null ? 0 : 1,
                job.getErrorMessage(),
                text(job.getCreatedBy(), "-"),
                job.getCreatedAt(),
                latest(job.getUpdatedAt(), job.getFinishedAt(), job.getCreatedAt()),
                isFailedStatus(status)
        );
    }

    private AiTaskSummary buildSummary(List<AiTaskView> tasks) {
        int total = tasks.size();
        int productImport = (int) tasks.stream().filter(task -> TASK_TYPE_PRODUCT_IMPORT.equals(task.taskType())).count();
        int rfqParse = (int) tasks.stream().filter(task -> TASK_TYPE_RFQ_PARSE.equals(task.taskType())).count();
        int failed = (int) tasks.stream().filter(task -> isFailedStatus(task.status()) || positive(task.failedCount()) || positive(task.errorCount())).count();
        int success = (int) tasks.stream().filter(task -> positive(task.successCount()) && !isFailedStatus(task.status())).count();
        return new AiTaskSummary(total, productImport, rfqParse, success, failed);
    }

    private List<ErpAiFile> productFiles(Long taskId) {
        return erpAiFileMapper.selectList(new LambdaQueryWrapper<ErpAiFile>()
                .eq(ErpAiFile::getTaskId, taskId)
                .orderByDesc(ErpAiFile::getCreatedAt)
                .orderByDesc(ErpAiFile::getId));
    }

    private List<ErpQuoteFile> quoteFiles(ErpQuoteParseJob job) {
        if (job.getQuoteId() == null && job.getFileId() == null) {
            return List.of();
        }
        LambdaQueryWrapper<ErpQuoteFile> wrapper = new LambdaQueryWrapper<ErpQuoteFile>()
                .orderByDesc(ErpQuoteFile::getCreatedAt)
                .orderByDesc(ErpQuoteFile::getId);
        if (job.getFileId() != null) {
            wrapper.eq(ErpQuoteFile::getId, job.getFileId());
        } else {
            wrapper.eq(ErpQuoteFile::getQuoteId, job.getQuoteId());
        }
        return quoteFileMapper.selectList(wrapper);
    }

    private List<ProductImportAuditLog> listProductAuditLogs(Long taskId) {
        return productAuditLogMapper.selectList(new LambdaQueryWrapper<ProductImportAuditLog>()
                .eq(ProductImportAuditLog::getTaskId, taskId)
                .orderByDesc(ProductImportAuditLog::getCreatedAt)
                .orderByDesc(ProductImportAuditLog::getId)
                .last("limit 20"));
    }

    private List<ErpQuoteAuditLog> listQuoteAuditLogs(Long quoteId) {
        if (quoteId == null) {
            return List.of();
        }
        return quoteAuditLogMapper.selectList(new LambdaQueryWrapper<ErpQuoteAuditLog>()
                .eq(ErpQuoteAuditLog::getQuoteId, quoteId)
                .orderByDesc(ErpQuoteAuditLog::getCreatedAt)
                .orderByDesc(ErpQuoteAuditLog::getId)
                .last("limit 20"));
    }

    private AiTaskFileView toProductFileView(ErpAiFile file) {
        return new AiTaskFileView(file.getId(), file.getOriginalName(), file.getFileType(), file.getFileSize(),
                file.getUploadStatus(), file.getParseStatus(), file.getCreatedAt());
    }

    private AiTaskFileView toQuoteFileView(ErpQuoteFile file) {
        return new AiTaskFileView(file.getId(), file.getOriginalName(), file.getFileType(), file.getFileSize(),
                "uploaded", file.getParseStatus(), file.getCreatedAt());
    }

    private AiTaskAuditLogView toProductAuditView(ProductImportAuditLog log, Long taskId) {
        return new AiTaskAuditLogView(log.getId(), TASK_TYPE_PRODUCT_IMPORT, taskId, log.getAction(),
                log.getOperatorName(), log.getBeforeJson(), log.getAfterJson(), log.getCreatedAt());
    }

    private AiTaskAuditLogView toQuoteAuditView(ErpQuoteAuditLog log, Long parseJobId) {
        return new AiTaskAuditLogView(log.getId(), TASK_TYPE_RFQ_PARSE, parseJobId, log.getAction(),
                log.getOperatorName(), log.getBeforeText(), log.getAfterText(), log.getCreatedAt());
    }

    private long quoteFailedCount(ErpQuoteParseJob job) {
        if (isFailedStatus(job.getJobStatus())) {
            return 1;
        }
        return pendingReviewCount(job.getQuoteId());
    }

    private int pendingReviewCount(Long quoteId) {
        if (quoteId == null) {
            return 0;
        }
        return Math.toIntExact(quoteReviewTaskMapper.selectCount(new LambdaQueryWrapper<ErpQuoteReviewTask>()
                .eq(ErpQuoteReviewTask::getQuoteId, quoteId)
                .ne(ErpQuoteReviewTask::getTaskStatus, "resolved")));
    }

    private ProductImportTask requireProductTask(Long taskId) {
        ProductImportTask task = productImportTaskMapper.selectById(taskId);
        if (task == null) {
            throw new IllegalArgumentException("商品导入任务不存在");
        }
        return task;
    }

    private ErpQuoteParseJob requireQuoteParseJob(Long taskId) {
        ErpQuoteParseJob job = quoteParseJobMapper.selectById(taskId);
        if (job == null) {
            throw new IllegalArgumentException("RFQ 识别任务不存在");
        }
        return job;
    }

    private String normalizeProductStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return "draft";
        }
        return status;
    }

    private String normalizeQuoteStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return "draft";
        }
        if ("parsed".equals(status)) {
            return "imported";
        }
        if ("parse_failed".equals(status) || "failed".equals(status)) {
            return "failed";
        }
        return status;
    }

    private String statusLabel(String status) {
        return switch (text(status, "")) {
            case "draft" -> "草稿";
            case "pending", "retry_pending" -> "待处理";
            case "parsing" -> "解析中";
            case "validating" -> "校验中";
            case "validated" -> "已校验";
            case "confirmed" -> "已确认";
            case "imported" -> "已写入";
            case "failed", "parse_failed" -> "失败";
            case "ocr_required" -> "待 OCR 复核";
            default -> status;
        };
    }

    private boolean isFailedStatus(String status) {
        return StringUtils.hasText(status) && (status.contains("failed") || "error".equals(status));
    }

    private boolean positive(Integer value) {
        return value != null && value > 0;
    }

    private int firstPositive(Integer... values) {
        for (Integer value : values) {
            if (positive(value)) {
                return value;
            }
        }
        return 0;
    }

    private int number(Integer value) {
        return value == null ? 0 : value;
    }

    private String text(String value, String fallback) {
        return StringUtils.hasText(value) ? value : fallback;
    }

    private LocalDateTime latest(LocalDateTime... values) {
        LocalDateTime latest = null;
        for (LocalDateTime value : values) {
            if (value != null && (latest == null || value.isAfter(latest))) {
                latest = value;
            }
        }
        return latest;
    }

    public record AiTaskListResponse(List<AiTaskView> tasks, AiTaskSummary summary) {
    }

    public record AiTaskSummary(int total, int productImport, int rfqParse, int success, int failed) {
    }

    public record AiTaskView(Long taskId,
                             String taskNo,
                             String taskType,
                             String taskTypeLabel,
                             String businessModule,
                             String status,
                             String statusLabel,
                             String sourceFile,
                             String sourceFileType,
                             Long sourceFileSize,
                             Integer successCount,
                             Integer failedCount,
                             Integer warningCount,
                             Integer errorCount,
                             String targetType,
                             Long targetId,
                             String targetName,
                             String targetUrl,
                             Integer targetCount,
                             String errorMessage,
                             String createdBy,
                             LocalDateTime createdAt,
                             LocalDateTime updatedAt,
                             boolean retryable) {
    }

    public record AiTaskFileView(Long fileId,
                                 String originalName,
                                 String fileType,
                                 Long fileSize,
                                 String uploadStatus,
                                 String parseStatus,
                                 LocalDateTime createdAt) {
    }

    public record AiTaskAuditLogView(Long id,
                                     String taskType,
                                     Long taskId,
                                     String action,
                                     String operatorName,
                                     String beforeText,
                                     String afterText,
                                     LocalDateTime createdAt) {
    }

    public record AiTaskDetail(AiTaskView task,
                               List<AiTaskFileView> files,
                               List<AiTaskAuditLogView> auditLogs,
                               List<String> errors) {
    }

    public record AiTaskRetryResult(String status, String message, AiTaskDetail detail) {
    }
}
