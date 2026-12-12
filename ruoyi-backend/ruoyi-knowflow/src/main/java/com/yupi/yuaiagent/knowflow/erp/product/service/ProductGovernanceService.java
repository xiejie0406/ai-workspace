package com.yupi.yuaiagent.knowflow.erp.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ErpAiFile;
import com.yupi.yuaiagent.knowflow.erp.product.entity.Product;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAiFeedbackSample;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductChangeRequest;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductMergeTask;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductParserJob;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductQualityIssue;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductQualityRule;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductVersion;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ErpAiFileMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductAiFeedbackSampleMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductChangeRequestMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductMergeTaskMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductParserJobMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductQualityIssueMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductQualityRuleMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductVersionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
public class ProductGovernanceService {

    private static final Set<String> HIGH_RISK_FIELDS = Set.of(
            "productCode", "productName", "specModel", "unit", "categoryId", "status", "taxRate"
    );

    private final ProductMapper productMapper;
    private final ProductQualityIssueMapper qualityIssueMapper;
    private final ProductChangeRequestMapper changeRequestMapper;
    private final ProductVersionMapper versionMapper;
    private final ProductMergeTaskMapper mergeTaskMapper;
    private final ProductQualityRuleMapper qualityRuleMapper;
    private final ProductAiFeedbackSampleMapper feedbackSampleMapper;
    private final ProductParserJobMapper parserJobMapper;
    private final ErpAiFileMapper fileMapper;
    private final ObjectMapper objectMapper;

    public ProductGovernanceService(ProductMapper productMapper,
                                    ProductQualityIssueMapper qualityIssueMapper,
                                    ProductChangeRequestMapper changeRequestMapper,
                                    ProductVersionMapper versionMapper,
                                    ProductMergeTaskMapper mergeTaskMapper,
                                    ProductQualityRuleMapper qualityRuleMapper,
                                    ProductAiFeedbackSampleMapper feedbackSampleMapper,
                                    ProductParserJobMapper parserJobMapper,
                                    ErpAiFileMapper fileMapper,
                                    ObjectMapper objectMapper) {
        this.productMapper = productMapper;
        this.qualityIssueMapper = qualityIssueMapper;
        this.changeRequestMapper = changeRequestMapper;
        this.versionMapper = versionMapper;
        this.mergeTaskMapper = mergeTaskMapper;
        this.qualityRuleMapper = qualityRuleMapper;
        this.feedbackSampleMapper = feedbackSampleMapper;
        this.parserJobMapper = parserJobMapper;
        this.fileMapper = fileMapper;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> dashboard() {
        ensureDefaultQualityRules();
        syncParserJobsFromFiles();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("metrics", metrics());
        result.put("rules", listQualityRules());
        result.put("qualityIssues", listQualityIssues(8));
        result.put("changeRequests", listChangeRequests(Map.of("pageSize", 8)));
        result.put("mergeTasks", listMergeTasks(Map.of("pageSize", 8)));
        result.put("parserJobs", listParserJobs(Map.of("pageSize", 8)));
        result.put("aiFeedback", feedbackMetrics());
        return result;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> scanQuality() {
        ensureDefaultQualityRules();
        List<Product> products = productMapper.selectList(activeProductsQuery());
        int created = 0;
        for (Product product : products) {
            created += upsertMissingIssue(product, "productName", product.getProductName(), "商品名称不能为空");
            created += upsertMissingIssue(product, "unit", product.getUnit(), "商品单位不能为空");
            created += upsertMissingIssue(product, "specModel", product.getSpecModel(), "规格型号建议补齐");
            created += upsertMissingIssue(product, "categoryId", product.getCategoryId(), "商品分类建议补齐");
            created += upsertMissingIssue(product, "taxRate", product.getTaxRate(), "税率建议补齐，便于报价和财务联动");
        }
        int duplicateGroups = buildDuplicateGroups(products).size();
        Map<String, Object> result = dashboard();
        result.put("createdIssueCount", created);
        result.put("duplicateGroupCount", duplicateGroups);
        return result;
    }

    public List<ProductQualityRule> listQualityRules() {
        ensureDefaultQualityRules();
        return qualityRuleMapper.selectList(new LambdaQueryWrapper<ProductQualityRule>()
                .orderByDesc(ProductQualityRule::getEnabled)
                .orderByAsc(ProductQualityRule::getRuleType)
                .orderByAsc(ProductQualityRule::getId));
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductQualityRule saveQualityRule(Map<String, Object> body) {
        ProductQualityRule rule;
        Long id = toLong(body.get("id"));
        if (id != null) {
            rule = qualityRuleMapper.selectById(id);
            if (rule == null) {
                throw new IllegalArgumentException("质量规则不存在");
            }
        } else {
            rule = new ProductQualityRule();
            rule.setRuleCode(text(body.get("ruleCode"), "RULE-" + System.currentTimeMillis()));
            rule.setCreatedAt(LocalDateTime.now());
        }
        rule.setRuleName(text(body.get("ruleName"), rule.getRuleName()));
        rule.setRuleType(text(body.get("ruleType"), "required"));
        rule.setSeverity(text(body.get("severity"), "warning"));
        rule.setRuleConfigJson(toJson(body.getOrDefault("ruleConfig", Map.of())));
        rule.setEnabled(toBoolean(body.get("enabled"), true));
        rule.setUpdatedAt(LocalDateTime.now());
        if (rule.getId() == null) {
            qualityRuleMapper.insert(rule);
        } else {
            qualityRuleMapper.updateById(rule);
        }
        return rule;
    }

    public List<ProductQualityIssue> listQualityIssues(int limit) {
        return qualityIssueMapper.selectList(new LambdaQueryWrapper<ProductQualityIssue>()
                .ne(ProductQualityIssue::getStatus, "resolved")
                .orderByDesc(ProductQualityIssue::getCreatedAt)
                .last("limit " + Math.max(1, limit)));
    }

    public List<ProductChangeRequest> listChangeRequests(Map<String, Object> params) {
        LambdaQueryWrapper<ProductChangeRequest> wrapper = new LambdaQueryWrapper<>();
        Long productId = toLong(params.get("productId"));
        if (productId != null) {
            wrapper.eq(ProductChangeRequest::getProductId, productId);
        }
        String status = text(params.get("status"), null);
        if (StringUtils.hasText(status) && !"all".equals(status)) {
            wrapper.eq(ProductChangeRequest::getRequestStatus, status);
        }
        int pageSize = Math.min(Math.max(toInt(params.get("pageSize"), 20), 1), 100);
        return changeRequestMapper.selectList(wrapper
                .orderByDesc(ProductChangeRequest::getCreatedAt)
                .last("limit " + pageSize));
    }

    public Map<String, Object> getChangeRequest(Long id) {
        ProductChangeRequest request = requireChangeRequest(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("changeRequest", request);
        result.put("product", productMapper.selectById(request.getProductId()));
        result.put("before", fromJsonMap(request.getBeforeJson()));
        result.put("after", fromJsonMap(request.getAfterJson()));
        result.put("changedFields", fromJsonList(request.getChangedFieldsJson()));
        return result;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductChangeRequest createChangeRequest(Long productId, Map<String, Object> body) {
        Product product = requireProduct(productId);
        Map<String, Object> before = productMap(product);
        Map<String, Object> patch = requestPatch(body);
        if (patch.isEmpty()) {
            throw new IllegalArgumentException("变更内容不能为空");
        }
        Map<String, Object> after = new LinkedHashMap<>(before);
        patch.forEach((key, value) -> {
            if (!"id".equals(key)) {
                after.put(key, value);
            }
        });
        List<Map<String, Object>> changedFields = diff(before, after, patch.keySet());
        if (changedFields.isEmpty()) {
            throw new IllegalArgumentException("没有检测到字段变化");
        }
        ProductChangeRequest request = new ProductChangeRequest();
        request.setProductId(productId);
        request.setRequestType(text(body.get("requestType"), "update"));
        request.setRequestStatus(toBoolean(body.get("autoSubmit"), true) ? "pending_approval" : "draft");
        request.setRiskLevel(riskLevel(changedFields));
        request.setBeforeJson(toJson(before));
        request.setAfterJson(toJson(after));
        request.setChangedFieldsJson(toJson(changedFields));
        request.setAiImpactSummary(buildImpactSummary(changedFields, product));
        request.setSubmitterId(toLong(body.get("submitterId")));
        request.setSubmitterName(text(body.get("submitterName"), "商品专员"));
        changeRequestMapper.insert(request);
        return request;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductChangeRequest submitChangeRequest(Long id, Map<String, Object> body) {
        ProductChangeRequest request = requireChangeRequest(id);
        if ("published".equals(request.getRequestStatus())) {
            throw new IllegalArgumentException("已发布的变更单不能重复提交");
        }
        request.setRequestStatus("pending_approval");
        request.setSubmitterId(toLong(body.get("submitterId")) == null ? request.getSubmitterId() : toLong(body.get("submitterId")));
        request.setSubmitterName(text(body.get("submitterName"), request.getSubmitterName()));
        changeRequestMapper.updateById(request);
        return request;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductChangeRequest approveChangeRequest(Long id, Map<String, Object> body) {
        ProductChangeRequest request = requireChangeRequest(id);
        if (!Set.of("pending_approval", "draft").contains(request.getRequestStatus())) {
            throw new IllegalArgumentException("当前状态不能审批通过");
        }
        request.setRequestStatus("approved");
        request.setApproverId(toLong(body.get("approverId")));
        request.setApproverName(text(body.get("approverName"), "商品主管"));
        request.setApprovedAt(LocalDateTime.now());
        changeRequestMapper.updateById(request);
        return request;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductChangeRequest rejectChangeRequest(Long id, Map<String, Object> body) {
        ProductChangeRequest request = requireChangeRequest(id);
        if ("published".equals(request.getRequestStatus())) {
            throw new IllegalArgumentException("已发布的变更单不能驳回");
        }
        request.setRequestStatus("rejected");
        request.setApproverId(toLong(body.get("approverId")));
        request.setApproverName(text(body.get("approverName"), "商品主管"));
        request.setApprovedAt(LocalDateTime.now());
        String reason = text(body.get("reason"), null);
        if (StringUtils.hasText(reason)) {
            request.setAiImpactSummary(request.getAiImpactSummary() + "；驳回原因：" + reason);
        }
        changeRequestMapper.updateById(request);
        return request;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> publishChangeRequest(Long id, Map<String, Object> body) {
        ProductChangeRequest request = requireChangeRequest(id);
        if (!"approved".equals(request.getRequestStatus())) {
            throw new IllegalArgumentException("变更单必须审批通过后才能发布");
        }
        Product product = requireProduct(request.getProductId());
        applyProductPatch(product, fromJsonMap(request.getAfterJson()));
        product.setUpdatedBy(toLong(body.get("publisherId")));
        productMapper.updateById(product);
        ProductVersion version = createProductVersion(product, request.getId(), request.getChangedFieldsJson(),
                toLong(body.get("publisherId")), text(body.get("publisherName"), request.getApproverName()));
        request.setRequestStatus("published");
        request.setPublishedAt(LocalDateTime.now());
        changeRequestMapper.updateById(request);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("changeRequest", request);
        result.put("product", product);
        result.put("version", version);
        return result;
    }

    public List<ProductVersion> listVersions(Long productId) {
        requireProduct(productId);
        return versionMapper.selectList(new LambdaQueryWrapper<ProductVersion>()
                .eq(ProductVersion::getProductId, productId)
                .orderByDesc(ProductVersion::getVersionNo));
    }

    public ProductVersion getVersion(Long productId, Integer versionNo) {
        ProductVersion version = versionMapper.selectOne(new LambdaQueryWrapper<ProductVersion>()
                .eq(ProductVersion::getProductId, productId)
                .eq(ProductVersion::getVersionNo, versionNo)
                .last("limit 1"));
        if (version == null) {
            throw new IllegalArgumentException("商品版本不存在");
        }
        return version;
    }

    public Map<String, Object> compareVersions(Long productId, Integer leftVersionNo, Integer rightVersionNo) {
        ProductVersion left = getVersion(productId, leftVersionNo);
        ProductVersion right = getVersion(productId, rightVersionNo);
        Map<String, Object> leftMap = fromJsonMap(left.getSnapshotJson());
        Map<String, Object> rightMap = fromJsonMap(right.getSnapshotJson());
        Set<String> keys = new TreeSet<>();
        keys.addAll(leftMap.keySet());
        keys.addAll(rightMap.keySet());
        List<Map<String, Object>> changes = diff(leftMap, rightMap, keys);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("left", left);
        result.put("right", right);
        result.put("changes", changes);
        return result;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> scanMergeTasks(Map<String, Object> body) {
        List<Product> products = productMapper.selectList(activeProductsQuery());
        List<List<Product>> duplicateGroups = buildDuplicateGroups(products);
        int created = 0;
        for (List<Product> group : duplicateGroups) {
            Product master = group.get(0);
            if (openMergeTaskExists(master.getId())) {
                continue;
            }
            List<Long> duplicateIds = group.stream().skip(1).map(Product::getId).toList();
            ProductMergeTask task = new ProductMergeTask();
            task.setTaskName("重复商品治理：" + safeName(master));
            task.setMasterProductId(master.getId());
            task.setDuplicateProductIdsJson(toJson(duplicateIds));
            task.setMergeStatus("pending");
            task.setRiskLevel(group.size() > 2 ? "blocker" : "high");
            task.setImpactSummaryJson(toJson(buildMergeImpact(master, duplicateIds)));
            task.setAiReason(buildMergeReason(group));
            task.setOperatorId(toLong(body.get("operatorId")));
            task.setOperatorName(text(body.get("operatorName"), "数据治理专员"));
            mergeTaskMapper.insert(task);
            created++;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("createdCount", created);
        result.put("groupCount", duplicateGroups.size());
        result.put("mergeTasks", listMergeTasks(Map.of("pageSize", 20)));
        return result;
    }

    public List<ProductMergeTask> listMergeTasks(Map<String, Object> params) {
        LambdaQueryWrapper<ProductMergeTask> wrapper = new LambdaQueryWrapper<>();
        String status = text(params.get("status"), null);
        if (StringUtils.hasText(status) && !"all".equals(status)) {
            wrapper.eq(ProductMergeTask::getMergeStatus, status);
        }
        int pageSize = Math.min(Math.max(toInt(params.get("pageSize"), 20), 1), 100);
        return mergeTaskMapper.selectList(wrapper
                .orderByDesc(ProductMergeTask::getCreatedAt)
                .last("limit " + pageSize));
    }

    public Map<String, Object> getMergeTask(Long id) {
        ProductMergeTask task = requireMergeTask(id);
        List<Long> duplicateIds = longListFromJson(task.getDuplicateProductIdsJson());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("mergeTask", task);
        result.put("masterProduct", productMapper.selectById(task.getMasterProductId()));
        result.put("duplicateProducts", duplicateIds.isEmpty() ? List.of() : productMapper.selectBatchIds(duplicateIds));
        result.put("impactSummary", fromJsonMap(task.getImpactSummaryJson()));
        return result;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductMergeTask approveMergeTask(Long id, Map<String, Object> body) {
        ProductMergeTask task = requireMergeTask(id);
        if (!"pending".equals(task.getMergeStatus())) {
            throw new IllegalArgumentException("只有待处理合并任务可以审批");
        }
        task.setMergeStatus("approved");
        task.setApproverId(toLong(body.get("approverId")));
        task.setApproverName(text(body.get("approverName"), "商品主管"));
        mergeTaskMapper.updateById(task);
        return task;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductMergeTask executeMergeTask(Long id, Map<String, Object> body) {
        ProductMergeTask task = requireMergeTask(id);
        if (!"approved".equals(task.getMergeStatus())) {
            throw new IllegalArgumentException("合并任务必须审批通过后才能执行");
        }
        Product master = requireProduct(task.getMasterProductId());
        List<Long> duplicateIds = longListFromJson(task.getDuplicateProductIdsJson());
        for (Long duplicateId : duplicateIds) {
            Product duplicate = productMapper.selectById(duplicateId);
            if (duplicate == null || Boolean.TRUE.equals(duplicate.getDeleted())) {
                continue;
            }
            duplicate.setStatus("merged");
            duplicate.setUpdatedBy(toLong(body.get("operatorId")));
            productMapper.updateById(duplicate);
            createProductVersion(duplicate, null, toJson(List.of(Map.of(
                    "field", "status",
                    "before", "active",
                    "after", "merged",
                    "reason", "duplicate_merge"
            ))), toLong(body.get("operatorId")), text(body.get("operatorName"), task.getApproverName()));
        }
        createProductVersion(master, null, toJson(List.of(Map.of(
                "field", "mergeTask",
                "before", "",
                "after", task.getId(),
                "reason", "master_product_kept"
        ))), toLong(body.get("operatorId")), text(body.get("operatorName"), task.getApproverName()));
        task.setMergeStatus("merged");
        task.setMergedAt(LocalDateTime.now());
        mergeTaskMapper.updateById(task);
        return task;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductMergeTask ignoreMergeTask(Long id, Map<String, Object> body) {
        ProductMergeTask task = requireMergeTask(id);
        if ("merged".equals(task.getMergeStatus())) {
            throw new IllegalArgumentException("已合并任务不能忽略");
        }
        task.setMergeStatus("ignored");
        String reason = text(body.get("reason"), null);
        if (StringUtils.hasText(reason)) {
            task.setAiReason(task.getAiReason() + "；人工忽略原因：" + reason);
        }
        mergeTaskMapper.updateById(task);
        return task;
    }

    public List<ProductAiFeedbackSample> listFeedbackSamples(Map<String, Object> params) {
        LambdaQueryWrapper<ProductAiFeedbackSample> wrapper = new LambdaQueryWrapper<>();
        String sampleType = text(params.get("sampleType"), null);
        if (StringUtils.hasText(sampleType)) {
            wrapper.eq(ProductAiFeedbackSample::getSampleType, sampleType);
        }
        Boolean golden = toNullableBoolean(params.get("golden"));
        if (golden != null) {
            wrapper.eq(ProductAiFeedbackSample::getIsGolden, golden);
        }
        int pageSize = Math.min(Math.max(toInt(params.get("pageSize"), 30), 1), 100);
        return feedbackSampleMapper.selectList(wrapper
                .orderByDesc(ProductAiFeedbackSample::getCreatedAt)
                .last("limit " + pageSize));
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductAiFeedbackSample createFeedbackSample(Map<String, Object> body) {
        ProductAiFeedbackSample sample = new ProductAiFeedbackSample();
        sample.setSampleType(text(body.get("sampleType"), "dedup"));
        sample.setSourceType(text(body.get("sourceType"), null));
        sample.setSourceId(toLong(body.get("sourceId")));
        sample.setInputJson(toJson(body.getOrDefault("input", Map.of())));
        sample.setAiOutputJson(toJson(body.getOrDefault("aiOutput", Map.of())));
        sample.setHumanDecisionJson(toJson(body.getOrDefault("humanDecision", Map.of())));
        sample.setExpectedOutputJson(toJson(body.getOrDefault("expectedOutput", Map.of())));
        sample.setIsGolden(toBoolean(body.get("isGolden"), false));
        sample.setModelVersion(text(body.get("modelVersion"), null));
        sample.setPromptVersion(text(body.get("promptVersion"), null));
        feedbackSampleMapper.insert(sample);
        return sample;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductAiFeedbackSample markFeedbackGolden(Long id, Map<String, Object> body) {
        ProductAiFeedbackSample sample = feedbackSampleMapper.selectById(id);
        if (sample == null) {
            throw new IllegalArgumentException("反馈样本不存在");
        }
        sample.setIsGolden(toBoolean(body.get("isGolden"), true));
        if (body.containsKey("expectedOutput")) {
            sample.setExpectedOutputJson(toJson(body.get("expectedOutput")));
        }
        feedbackSampleMapper.updateById(sample);
        return sample;
    }

    public Map<String, Object> feedbackMetrics() {
        long total = feedbackSampleMapper.selectCount(new LambdaQueryWrapper<>());
        long golden = feedbackSampleMapper.selectCount(new LambdaQueryWrapper<ProductAiFeedbackSample>()
                .eq(ProductAiFeedbackSample::getIsGolden, true));
        List<ProductAiFeedbackSample> samples = feedbackSampleMapper.selectList(new LambdaQueryWrapper<ProductAiFeedbackSample>()
                .orderByDesc(ProductAiFeedbackSample::getCreatedAt)
                .last("limit 200"));
        Map<String, Long> byType = samples.stream()
                .collect(Collectors.groupingBy(ProductAiFeedbackSample::getSampleType, LinkedHashMap::new, Collectors.counting()));
        long accepted = samples.stream()
                .filter(sample -> StringUtils.hasText(sample.getHumanDecisionJson())
                        && sample.getHumanDecisionJson().toLowerCase().contains("accept"))
                .count();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", total);
        result.put("golden", golden);
        result.put("recentByType", byType);
        result.put("recentAdoptionRate", samples.isEmpty() ? 0 : Math.round(accepted * 100.0 / samples.size()));
        return result;
    }

    public List<ProductParserJob> listParserJobs(Map<String, Object> params) {
        syncParserJobsFromFiles();
        LambdaQueryWrapper<ProductParserJob> wrapper = new LambdaQueryWrapper<>();
        String status = text(params.get("status"), null);
        if (StringUtils.hasText(status) && !"all".equals(status)) {
            wrapper.eq(ProductParserJob::getJobStatus, status);
        }
        Long taskId = toLong(params.get("taskId"));
        if (taskId != null) {
            wrapper.eq(ProductParserJob::getTaskId, taskId);
        }
        int pageSize = Math.min(Math.max(toInt(params.get("pageSize"), 30), 1), 100);
        return parserJobMapper.selectList(wrapper
                .orderByDesc(ProductParserJob::getCreatedAt)
                .last("limit " + pageSize));
    }

    public Map<String, Object> getParserJob(Long id) {
        ProductParserJob job = requireParserJob(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("parserJob", job);
        result.put("file", fileMapper.selectById(job.getFileId()));
        return result;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductParserJob retryParserJob(Long id, Map<String, Object> body) {
        ProductParserJob job = requireParserJob(id);
        job.setJobStatus("queued");
        job.setParserVersion(text(body.get("parserVersion"), job.getParserVersion()));
        job.setFailureCode(null);
        job.setFailureMessage(null);
        job.setWarningCount(0);
        job.setErrorCount(0);
        job.setStartedAt(null);
        job.setFinishedAt(null);
        parserJobMapper.updateById(job);
        return job;
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public ProductParserJob switchParser(Long id, Map<String, Object> body) {
        ProductParserJob job = requireParserJob(id);
        job.setParserType(text(body.get("parserType"), job.getParserType()));
        job.setParserVersion(text(body.get("parserVersion"), "v2"));
        job.setJobStatus("queued");
        job.setFailureCode(null);
        job.setFailureMessage(null);
        job.setWarningCount(0);
        job.setErrorCount(0);
        job.setStartedAt(null);
        job.setFinishedAt(null);
        parserJobMapper.updateById(job);
        return job;
    }

    private Map<String, Object> metrics() {
        List<Product> products = productMapper.selectList(activeProductsQuery());
        long productCount = products.size();
        long activeCount = products.stream().filter(product -> !"disabled".equals(product.getStatus())
                && !"merged".equals(product.getStatus())).count();
        long completeCount = products.stream().filter(this::isCompleteProduct).count();
        long openIssueCount = qualityIssueMapper.selectCount(new LambdaQueryWrapper<ProductQualityIssue>()
                .ne(ProductQualityIssue::getStatus, "resolved"));
        long pendingChangeCount = changeRequestMapper.selectCount(new LambdaQueryWrapper<ProductChangeRequest>()
                .in(ProductChangeRequest::getRequestStatus, List.of("draft", "pending_approval", "approved")));
        long pendingMergeCount = mergeTaskMapper.selectCount(new LambdaQueryWrapper<ProductMergeTask>()
                .in(ProductMergeTask::getMergeStatus, List.of("pending", "approved")));
        long duplicateRiskCount = buildDuplicateGroups(products).size();
        long parserCount = parserJobMapper.selectCount(new LambdaQueryWrapper<>());
        long parserFailed = parserJobMapper.selectCount(new LambdaQueryWrapper<ProductParserJob>()
                .in(ProductParserJob::getJobStatus, List.of("failed", "manual_review")));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("productCount", productCount);
        result.put("activeProductCount", activeCount);
        result.put("completeRate", productCount == 0 ? 100 : Math.round(completeCount * 100.0 / productCount));
        result.put("openQualityIssueCount", openIssueCount);
        result.put("pendingChangeCount", pendingChangeCount);
        result.put("pendingMergeCount", pendingMergeCount);
        result.put("duplicateRiskCount", duplicateRiskCount);
        result.put("parserFailureRate", parserCount == 0 ? 0 : Math.round(parserFailed * 100.0 / parserCount));
        result.put("qualityScore", Math.max(0, 100 - Math.min((int) openIssueCount * 2 + (int) duplicateRiskCount * 5, 80)));
        return result;
    }

    private Product requireProduct(Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null || Boolean.TRUE.equals(product.getDeleted())) {
            throw new IllegalArgumentException("商品不存在");
        }
        return product;
    }

    private ProductChangeRequest requireChangeRequest(Long id) {
        ProductChangeRequest request = changeRequestMapper.selectById(id);
        if (request == null) {
            throw new IllegalArgumentException("变更单不存在");
        }
        return request;
    }

    private ProductMergeTask requireMergeTask(Long id) {
        ProductMergeTask task = mergeTaskMapper.selectById(id);
        if (task == null) {
            throw new IllegalArgumentException("合并任务不存在");
        }
        return task;
    }

    private ProductParserJob requireParserJob(Long id) {
        ProductParserJob job = parserJobMapper.selectById(id);
        if (job == null) {
            throw new IllegalArgumentException("解析任务不存在");
        }
        return job;
    }

    private ProductVersion createProductVersion(Product product, Long changeRequestId, String changedFieldsJson,
                                                Long publishedBy, String publishedByName) {
        Integer maxVersion = versionMapper.selectList(new LambdaQueryWrapper<ProductVersion>()
                        .eq(ProductVersion::getProductId, product.getId()))
                .stream()
                .map(ProductVersion::getVersionNo)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0);
        ProductVersion version = new ProductVersion();
        version.setProductId(product.getId());
        version.setVersionNo(maxVersion + 1);
        version.setChangeRequestId(changeRequestId);
        version.setSnapshotJson(toJson(productMap(product)));
        version.setChangedFieldsJson(changedFieldsJson);
        version.setPublishedBy(publishedBy);
        version.setPublishedByName(text(publishedByName, "系统"));
        version.setPublishedAt(LocalDateTime.now());
        versionMapper.insert(version);
        return version;
    }

    private void ensureDefaultQualityRules() {
        if (qualityRuleMapper.selectCount(new LambdaQueryWrapper<>()) > 0) {
            return;
        }
        List<ProductQualityRule> rules = List.of(
                defaultRule("REQ_NAME", "商品名称必填", "required", "error", Map.of("field", "productName")),
                defaultRule("REQ_UNIT", "商品单位必填", "required", "error", Map.of("field", "unit")),
                defaultRule("REQ_SPEC", "规格型号建议补齐", "required", "warning", Map.of("field", "specModel")),
                defaultRule("REQ_CATEGORY", "商品分类建议补齐", "required", "warning", Map.of("field", "categoryId")),
                defaultRule("REQ_TAX_RATE", "税率建议补齐", "required", "warning", Map.of("field", "taxRate")),
                defaultRule("DUP_CODE", "商品编码重复风险", "duplicate", "error", Map.of("field", "productCode"))
        );
        for (ProductQualityRule rule : rules) {
            qualityRuleMapper.insert(rule);
        }
    }

    private ProductQualityRule defaultRule(String code, String name, String type, String severity, Map<String, Object> config) {
        ProductQualityRule rule = new ProductQualityRule();
        rule.setRuleCode(code);
        rule.setRuleName(name);
        rule.setRuleType(type);
        rule.setSeverity(severity);
        rule.setRuleConfigJson(toJson(config));
        rule.setEnabled(true);
        rule.setCreatedAt(LocalDateTime.now());
        rule.setUpdatedAt(LocalDateTime.now());
        return rule;
    }

    private void syncParserJobsFromFiles() {
        List<ErpAiFile> files = fileMapper.selectList(new LambdaQueryWrapper<ErpAiFile>()
                .orderByDesc(ErpAiFile::getCreatedAt)
                .last("limit 200"));
        for (ErpAiFile file : files) {
            Long count = parserJobMapper.selectCount(new LambdaQueryWrapper<ProductParserJob>()
                    .eq(ProductParserJob::getFileId, file.getId()));
            if (count > 0) {
                continue;
            }
            ProductParserJob job = new ProductParserJob();
            job.setFileId(file.getId());
            job.setTaskId(file.getTaskId());
            job.setParserType(parserType(file.getFileType()));
            job.setParserVersion("v1");
            job.setJobStatus(parserStatus(file.getParseStatus()));
            job.setSourceHash(String.valueOf(Objects.hash(file.getOriginalName(), file.getFileSize(), file.getStoragePath())));
            job.setExtractedCount("parsed".equals(file.getParseStatus()) ? 1 : 0);
            job.setWarningCount("needs_manual_review".equals(file.getParseStatus()) ? 1 : 0);
            job.setErrorCount("parse_failed".equals(file.getParseStatus()) ? 1 : 0);
            job.setConfidenceAvg("parsed".equals(file.getParseStatus()) ? BigDecimal.valueOf(92) : BigDecimal.valueOf(60));
            job.setFailureCode("parse_failed".equals(file.getParseStatus()) ? "PARSE_FAILED" : null);
            job.setFailureMessage("parse_failed".equals(file.getParseStatus()) ? "历史解析失败，可在第四阶段解析任务中重试" : null);
            job.setCreatedAt(file.getCreatedAt() == null ? LocalDateTime.now() : file.getCreatedAt());
            parserJobMapper.insert(job);
        }
    }

    private int upsertMissingIssue(Product product, String fieldName, Object value, String message) {
        boolean missing = value == null || !StringUtils.hasText(Objects.toString(value, ""));
        if (!missing) {
            return 0;
        }
        Long count = qualityIssueMapper.selectCount(new LambdaQueryWrapper<ProductQualityIssue>()
                .eq(ProductQualityIssue::getProductId, product.getId())
                .eq(ProductQualityIssue::getFieldName, fieldName)
                .ne(ProductQualityIssue::getStatus, "resolved"));
        if (count > 0) {
            return 0;
        }
        ProductQualityIssue issue = new ProductQualityIssue();
        issue.setProductId(product.getId());
        issue.setIssueType("data_quality");
        issue.setIssueLevel(HIGH_RISK_FIELDS.contains(fieldName) ? "error" : "warning");
        issue.setFieldName(fieldName);
        issue.setIssueMessage(message);
        issue.setSuggestion("请在商品资料详情或变更单中补齐该字段");
        issue.setStatus("open");
        issue.setCreatedAt(LocalDateTime.now());
        issue.setUpdatedAt(LocalDateTime.now());
        qualityIssueMapper.insert(issue);
        return 1;
    }

    private List<List<Product>> buildDuplicateGroups(List<Product> products) {
        Map<String, List<Product>> groups = new LinkedHashMap<>();
        for (Product product : products) {
            for (String key : duplicateKeys(product)) {
                groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(product);
            }
        }
        Set<Long> used = new HashSet<>();
        List<List<Product>> result = new ArrayList<>();
        for (List<Product> group : groups.values()) {
            List<Product> normalized = group.stream()
                    .filter(product -> !used.contains(product.getId()))
                    .sorted(Comparator.comparing(Product::getId))
                    .toList();
            if (normalized.size() > 1) {
                normalized.forEach(product -> used.add(product.getId()));
                result.add(normalized);
            }
        }
        return result;
    }

    private List<String> duplicateKeys(Product product) {
        List<String> keys = new ArrayList<>();
        if (StringUtils.hasText(product.getProductCode())) {
            keys.add("code:" + normalize(product.getProductCode()));
        }
        if (StringUtils.hasText(product.getBarcode())) {
            keys.add("barcode:" + normalize(product.getBarcode()));
        }
        String nameSpec = normalize(product.getProductName()) + "|" + normalize(product.getSpecModel()) + "|" + normalize(product.getUnit());
        if (StringUtils.hasText(nameSpec.replace("|", ""))) {
            keys.add("nameSpec:" + nameSpec);
        }
        return keys;
    }

    private boolean openMergeTaskExists(Long masterProductId) {
        return mergeTaskMapper.selectCount(new LambdaQueryWrapper<ProductMergeTask>()
                .eq(ProductMergeTask::getMasterProductId, masterProductId)
                .in(ProductMergeTask::getMergeStatus, List.of("pending", "approved"))) > 0;
    }

    private Map<String, Object> buildMergeImpact(Product master, List<Long> duplicateIds) {
        Map<String, Object> impact = new LinkedHashMap<>();
        impact.put("masterProductId", master.getId());
        impact.put("duplicateCount", duplicateIds.size());
        impact.put("quoteImpact", "需要报价助手确认未完成报价是否引用重复商品");
        impact.put("inventoryImpact", "库存引用默认不自动迁移，执行前需人工确认");
        impact.put("bomImpact", "BOM/工艺引用进入人工复核");
        return impact;
    }

    private String buildMergeReason(List<Product> group) {
        Product master = group.get(0);
        return "检测到 " + group.size() + " 个商品在编码、条码或名称规格上高度一致，建议保留 "
                + safeName(master) + " 作为主商品，其余商品审批后合并或停用。";
    }

    private boolean isCompleteProduct(Product product) {
        return StringUtils.hasText(product.getProductName())
                && StringUtils.hasText(product.getUnit())
                && StringUtils.hasText(product.getSpecModel())
                && product.getCategoryId() != null
                && product.getTaxRate() != null;
    }

    private LambdaQueryWrapper<Product> activeProductsQuery() {
        return new LambdaQueryWrapper<Product>().eq(Product::getDeleted, false);
    }

    private Map<String, Object> requestPatch(Map<String, Object> body) {
        Object after = body.get("after");
        if (after instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, value) -> result.put(Objects.toString(key, ""), value));
            return result;
        }
        Set<String> reserved = Set.of("id", "productId", "requestType", "autoSubmit", "submitterId", "submitterName",
                "approverId", "approverName", "publisherId", "publisherName");
        Map<String, Object> result = new LinkedHashMap<>();
        body.forEach((key, value) -> {
            if (!reserved.contains(key)) {
                result.put(key, value);
            }
        });
        return result;
    }

    private List<Map<String, Object>> diff(Map<String, Object> before, Map<String, Object> after, Iterable<String> fields) {
        List<Map<String, Object>> changes = new ArrayList<>();
        for (String field : fields) {
            Object oldValue = before.get(field);
            Object newValue = after.get(field);
            if (!Objects.equals(normalizedValue(oldValue), normalizedValue(newValue))) {
                Map<String, Object> change = new LinkedHashMap<>();
                change.put("field", field);
                change.put("before", oldValue);
                change.put("after", newValue);
                change.put("risk", HIGH_RISK_FIELDS.contains(field) ? "high" : "medium");
                changes.add(change);
            }
        }
        return changes;
    }

    private String riskLevel(List<Map<String, Object>> changedFields) {
        Set<String> fields = changedFields.stream()
                .map(change -> Objects.toString(change.get("field"), ""))
                .collect(Collectors.toSet());
        if (fields.contains("productCode")) {
            return "blocker";
        }
        if (fields.stream().anyMatch(HIGH_RISK_FIELDS::contains)) {
            return "high";
        }
        return fields.size() > 3 ? "medium" : "low";
    }

    private String buildImpactSummary(List<Map<String, Object>> changedFields, Product product) {
        List<String> fields = changedFields.stream()
                .map(change -> Objects.toString(change.get("field"), ""))
                .toList();
        List<String> impacts = new ArrayList<>();
        if (fields.contains("productCode")) impacts.add("商品编码变更会影响报价、库存、BOM 和历史引用");
        if (fields.contains("unit")) impacts.add("单位变更会影响数量换算、报价和库存");
        if (fields.contains("taxRate")) impacts.add("税率变更会影响报价和财务开票");
        if (fields.contains("status")) impacts.add("状态变更会影响报价、排产和仓库可用性");
        if (fields.contains("categoryId")) impacts.add("分类变更会影响统计口径和权限范围");
        if (impacts.isEmpty()) impacts.add("本次变更主要影响商品展示和检索质量");
        return safeName(product) + " 变更字段：" + String.join("、", fields) + "；" + String.join("；", impacts);
    }

    private void applyProductPatch(Product product, Map<String, Object> body) {
        if (body.containsKey("productCode")) product.setProductCode(text(body.get("productCode"), product.getProductCode()));
        if (body.containsKey("productName")) product.setProductName(text(body.get("productName"), product.getProductName()));
        if (body.containsKey("productType")) product.setProductType(text(body.get("productType"), product.getProductType()));
        if (body.containsKey("categoryId")) product.setCategoryId(toLong(body.get("categoryId")));
        if (body.containsKey("categoryName")) product.setCategoryName(text(body.get("categoryName"), product.getCategoryName()));
        if (body.containsKey("specModel")) product.setSpecModel(text(body.get("specModel"), product.getSpecModel()));
        if (body.containsKey("unit")) product.setUnit(text(body.get("unit"), product.getUnit()));
        if (body.containsKey("material")) product.setMaterial(text(body.get("material"), product.getMaterial()));
        if (body.containsKey("color")) product.setColor(text(body.get("color"), product.getColor()));
        if (body.containsKey("brand")) product.setBrand(text(body.get("brand"), product.getBrand()));
        if (body.containsKey("drawingNo")) product.setDrawingNo(text(body.get("drawingNo"), product.getDrawingNo()));
        if (body.containsKey("version")) product.setVersion(text(body.get("version"), product.getVersion()));
        if (body.containsKey("customerPartNo")) product.setCustomerPartNo(text(body.get("customerPartNo"), product.getCustomerPartNo()));
        if (body.containsKey("supplierPartNo")) product.setSupplierPartNo(text(body.get("supplierPartNo"), product.getSupplierPartNo()));
        if (body.containsKey("barcode")) product.setBarcode(text(body.get("barcode"), product.getBarcode()));
        if (body.containsKey("purchasePrice")) product.setPurchasePrice(toBigDecimal(body.get("purchasePrice")));
        if (body.containsKey("costPrice")) product.setCostPrice(toBigDecimal(body.get("costPrice")));
        if (body.containsKey("salePrice")) product.setSalePrice(toBigDecimal(body.get("salePrice")));
        if (body.containsKey("currency")) product.setCurrency(text(body.get("currency"), product.getCurrency()));
        if (body.containsKey("taxRate")) product.setTaxRate(toBigDecimal(body.get("taxRate")));
        if (body.containsKey("minOrderQty")) product.setMinOrderQty(toBigDecimal(body.get("minOrderQty")));
        if (body.containsKey("safetyStock")) product.setSafetyStock(toBigDecimal(body.get("safetyStock")));
        if (body.containsKey("leadTimeDays")) product.setLeadTimeDays(toInteger(body.get("leadTimeDays")));
        if (body.containsKey("status")) product.setStatus(text(body.get("status"), product.getStatus()));
    }

    private Map<String, Object> productMap(Product product) {
        return objectMapper.convertValue(product, new TypeReference<LinkedHashMap<String, Object>>() {
        });
    }

    private Object normalizedValue(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof BigDecimal decimal) {
            return decimal.stripTrailingZeros().toPlainString();
        }
        return Objects.toString(value, "").trim();
    }

    private String safeName(Product product) {
        if (product == null) {
            return "-";
        }
        return text(product.getProductCode(), "-") + " / " + text(product.getProductName(), "-");
    }

    private String normalize(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        return value.trim()
                .toLowerCase()
                .replaceAll("[\\s_\\-./()（）\\[\\]【】]", "")
                .replace("φ", "直径")
                .replace("Φ", "直径");
    }

    private String parserType(String fileType) {
        if (!StringUtils.hasText(fileType)) {
            return "unknown";
        }
        return switch (fileType.toLowerCase()) {
            case "xls", "xlsx", "excel" -> "excel";
            case "csv" -> "csv";
            case "pdf" -> "pdf";
            case "ppt", "pptx" -> "ppt";
            case "jpg", "jpeg", "png", "image" -> "ocr";
            default -> fileType.toLowerCase();
        };
    }

    private String parserStatus(String parseStatus) {
        if (!StringUtils.hasText(parseStatus)) {
            return "queued";
        }
        return switch (parseStatus) {
            case "parsed" -> "succeeded";
            case "parsed_with_warning" -> "warning";
            case "parse_failed" -> "failed";
            case "needs_manual_review" -> "manual_review";
            case "parsing" -> "running";
            default -> "queued";
        };
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalArgumentException("JSON 序列化失败：" + e.getMessage(), e);
        }
    }

    private Map<String, Object> fromJsonMap(String json) {
        if (!StringUtils.hasText(json)) {
            return new LinkedHashMap<>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<LinkedHashMap<String, Object>>() {
            });
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }

    private List<Map<String, Object>> fromJsonList(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Map<String, Object>>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<Long> longListFromJson(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<Long>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    private String text(Object value, String defaultValue) {
        String text = value == null ? null : Objects.toString(value).trim();
        return StringUtils.hasText(text) ? text : defaultValue;
    }

    private Long toLong(Object value) {
        if (value == null || !StringUtils.hasText(Objects.toString(value, ""))) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(Objects.toString(value));
    }

    private int toInt(Object value, int defaultValue) {
        if (value == null || !StringUtils.hasText(Objects.toString(value, ""))) {
            return defaultValue;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        return Integer.parseInt(Objects.toString(value));
    }

    private Integer toInteger(Object value) {
        if (value == null || !StringUtils.hasText(Objects.toString(value, ""))) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        return Integer.parseInt(Objects.toString(value));
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null || !StringUtils.hasText(Objects.toString(value, ""))) {
            return null;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        return new BigDecimal(Objects.toString(value));
    }

    private boolean toBoolean(Object value, boolean defaultValue) {
        if (value == null || !StringUtils.hasText(Objects.toString(value, ""))) {
            return defaultValue;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(Objects.toString(value));
    }

    private Boolean toNullableBoolean(Object value) {
        if (value == null || !StringUtils.hasText(Objects.toString(value, ""))) {
            return null;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(Objects.toString(value));
    }
}
