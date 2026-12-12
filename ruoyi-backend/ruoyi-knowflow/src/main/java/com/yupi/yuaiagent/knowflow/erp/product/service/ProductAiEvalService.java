package com.yupi.yuaiagent.knowflow.erp.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAiEvalCase;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAiEvalResult;
import com.yupi.yuaiagent.knowflow.erp.product.entity.ProductAiEvalRun;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductAiEvalCaseMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductAiEvalResultMapper;
import com.yupi.yuaiagent.knowflow.erp.product.mapper.ProductAiEvalRunMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class ProductAiEvalService {

    private final ProductAiEvalCaseMapper caseMapper;
    private final ProductAiEvalRunMapper runMapper;
    private final ProductAiEvalResultMapper resultMapper;
    private final ObjectMapper objectMapper;

    public ProductAiEvalService(ProductAiEvalCaseMapper caseMapper,
                                ProductAiEvalRunMapper runMapper,
                                ProductAiEvalResultMapper resultMapper,
                                ObjectMapper objectMapper) {
        this.caseMapper = caseMapper;
        this.runMapper = runMapper;
        this.resultMapper = resultMapper;
        this.objectMapper = objectMapper;
    }

    public List<ProductAiEvalCase> listCases(String caseType) {
        ensureDefaultCases();
        LambdaQueryWrapper<ProductAiEvalCase> wrapper = new LambdaQueryWrapper<ProductAiEvalCase>()
                .eq(ProductAiEvalCase::getEnabled, true)
                .orderByAsc(ProductAiEvalCase::getCaseType)
                .orderByAsc(ProductAiEvalCase::getId);
        if (StringUtils.hasText(caseType)) {
            wrapper.eq(ProductAiEvalCase::getCaseType, caseType);
        }
        return caseMapper.selectList(wrapper);
    }

    @Transactional(transactionManager = "erpTransactionManager")
    public Map<String, Object> runEval(Map<String, Object> body) {
        ensureDefaultCases();
        String caseType = text(body.get("caseType"), "mapping");
        List<ProductAiEvalCase> cases = listCases(caseType);
        ProductAiEvalRun run = new ProductAiEvalRun();
        run.setRunNo("PE" + IdWorker.getIdStr());
        run.setModelName(text(body.get("modelName"), "deterministic-baseline"));
        run.setPromptVersion(text(body.get("promptVersion"), "product-eval-v1"));
        run.setCaseType(caseType);
        run.setTotalCount(cases.size());
        run.setPassedCount(0);
        run.setFailedCount(0);
        run.setScore(BigDecimal.ZERO);
        run.setStatus("running");
        run.setStartedAt(LocalDateTime.now());
        runMapper.insert(run);

        int passed = 0;
        for (ProductAiEvalCase evalCase : cases) {
            EvalOutcome outcome = evaluate(evalCase);
            ProductAiEvalResult result = new ProductAiEvalResult();
            result.setRunId(run.getId());
            result.setCaseId(evalCase.getId());
            result.setActualJson(toJson(outcome.actual()));
            result.setPassed(outcome.passed());
            result.setErrorMessage(outcome.passed() ? null : outcome.message());
            result.setMetricsJson(toJson(outcome.metrics()));
            resultMapper.insert(result);
            if (outcome.passed()) {
                passed++;
            }
        }

        run.setPassedCount(passed);
        run.setFailedCount(cases.size() - passed);
        run.setScore(cases.isEmpty() ? BigDecimal.ZERO :
                BigDecimal.valueOf(passed * 100.0 / cases.size()).setScale(4, java.math.RoundingMode.HALF_UP));
        run.setStatus("completed");
        run.setFinishedAt(LocalDateTime.now());
        runMapper.updateById(run);
        return runDetail(run.getId());
    }

    public Map<String, Object> runDetail(Long runId) {
        ProductAiEvalRun run = runMapper.selectById(runId);
        if (run == null) {
            throw new IllegalArgumentException("评估运行不存在");
        }
        List<ProductAiEvalResult> results = resultMapper.selectList(new LambdaQueryWrapper<ProductAiEvalResult>()
                .eq(ProductAiEvalResult::getRunId, runId)
                .orderByAsc(ProductAiEvalResult::getId));
        return Map.of("run", run, "results", results);
    }

    public Map<String, Object> metrics() {
        ensureDefaultCases();
        List<ProductAiEvalRun> runs = runMapper.selectList(new LambdaQueryWrapper<ProductAiEvalRun>()
                .orderByDesc(ProductAiEvalRun::getStartedAt)
                .last("limit 20"));
        Map<String, Object> latestByType = new LinkedHashMap<>();
        for (ProductAiEvalRun run : runs) {
            latestByType.putIfAbsent(run.getCaseType(), run);
        }
        return Map.of(
                "caseCount", caseMapper.selectCount(new LambdaQueryWrapper<ProductAiEvalCase>().eq(ProductAiEvalCase::getEnabled, true)),
                "latestRuns", latestByType,
                "recentRuns", runs
        );
    }

    private EvalOutcome evaluate(ProductAiEvalCase evalCase) {
        Map<String, Object> input = readMap(evalCase.getInputJson());
        Map<String, Object> expected = readMap(evalCase.getExpectedJson());
        Map<String, Object> actual = switch (evalCase.getCaseType()) {
            case "mapping" -> evaluateMapping(input);
            case "fix" -> evaluateFix(input);
            case "dedup" -> evaluateDedup(input);
            case "parse" -> evaluateParse(input);
            default -> Map.of("unsupported", evalCase.getCaseType());
        };
        boolean passed = expected.entrySet().stream()
                .allMatch(entry -> Objects.equals(String.valueOf(actual.get(entry.getKey())), String.valueOf(entry.getValue())));
        return new EvalOutcome(passed, actual, Map.of("expectedKeys", expected.size()), passed ? "" : "实际输出未命中标准答案");
    }

    private Map<String, Object> evaluateMapping(Map<String, Object> input) {
        String column = text(input.get("sourceColumn"), "").toLowerCase();
        String target = "ignore";
        if (column.contains("货号") || column.contains("编码") || column.contains("sku") || column.contains("item")) {
            target = "productCode";
        } else if (column.contains("名称") || column.contains("品名") || column.contains("name")) {
            target = "productName";
        } else if (column.contains("单位") || column.contains("unit")) {
            target = "unit";
        }
        return Map.of("targetField", target);
    }

    private Map<String, Object> evaluateFix(Map<String, Object> input) {
        String field = text(input.get("field"), "");
        if ("unit".equals(field) && !StringUtils.hasText(text(input.get("value"), ""))) {
            return Map.of("fixActionType", "fill_default", "field", "unit", "newValue", "PCS");
        }
        return Map.of("fixActionType", "manual_review");
    }

    private Map<String, Object> evaluateDedup(Map<String, Object> input) {
        String leftCode = text(input.get("leftProductCode"), "");
        String rightCode = text(input.get("rightProductCode"), "");
        boolean duplicate = StringUtils.hasText(leftCode) && leftCode.equalsIgnoreCase(rightCode);
        return Map.of("duplicate", duplicate, "riskLevel", duplicate ? "blocker" : "low");
    }

    private Map<String, Object> evaluateParse(Map<String, Object> input) {
        String text = text(input.get("text"), "");
        long rows = text.lines().filter(StringUtils::hasText).count();
        return Map.of("minRows", rows > 0 ? 1 : 0);
    }

    private void ensureDefaultCases() {
        Long count = caseMapper.selectCount(new LambdaQueryWrapper<ProductAiEvalCase>());
        if (count != null && count > 0) {
            return;
        }
        insertCase("mapping", "货号映射为商品编码", Map.of("sourceColumn", "货号"), Map.of("targetField", "productCode"));
        insertCase("mapping", "品名映射为商品名称", Map.of("sourceColumn", "品名"), Map.of("targetField", "productName"));
        insertCase("fix", "单位为空补 PCS", Map.of("field", "unit", "value", ""), Map.of("fixActionType", "fill_default"));
        insertCase("dedup", "相同编码阻断", Map.of("leftProductCode", "P1001", "rightProductCode", "P1001"), Map.of("duplicate", true));
        insertCase("parse", "文本至少抽一行", Map.of("text", "P1001,黑色胶件,PCS"), Map.of("minRows", 1));
    }

    private void insertCase(String type, String name, Map<String, Object> input, Map<String, Object> expected) {
        ProductAiEvalCase evalCase = new ProductAiEvalCase();
        evalCase.setCaseType(type);
        evalCase.setCaseName(name);
        evalCase.setInputJson(toJson(input));
        evalCase.setExpectedJson(toJson(expected));
        evalCase.setDifficulty("normal");
        evalCase.setEnabled(true);
        caseMapper.insert(evalCase);
    }

    private Map<String, Object> readMap(String json) {
        if (!StringUtils.hasText(json)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }

    private static String text(Object value, String defaultValue) {
        String text = value == null ? null : value.toString().trim();
        return StringUtils.hasText(text) ? text : defaultValue;
    }

    private record EvalOutcome(boolean passed, Map<String, Object> actual, Map<String, Object> metrics, String message) {
    }
}
