package com.yupi.yuaiagent.knowflow.erp.planning.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yupi.yuaiagent.knowflow.erp.planning.entity.PlanningOrder;
import com.yupi.yuaiagent.knowflow.erp.planning.entity.PlanningBom;
import com.yupi.yuaiagent.knowflow.erp.planning.entity.PlanningResource;
import com.yupi.yuaiagent.knowflow.erp.planning.entity.PlanningRouting;
import com.yupi.yuaiagent.knowflow.erp.planning.entity.SchedulePlanEntity;
import com.yupi.yuaiagent.knowflow.erp.planning.engine.ResourceMatchRule;
import com.yupi.yuaiagent.knowflow.erp.planning.engine.ScheduleContext;
import com.yupi.yuaiagent.knowflow.erp.planning.engine.ScheduleEngine;
import com.yupi.yuaiagent.knowflow.erp.planning.engine.ScheduleStrategy;
import com.yupi.yuaiagent.knowflow.erp.planning.mapper.PlanningBomMapper;
import com.yupi.yuaiagent.knowflow.erp.planning.mapper.PlanningOrderMapper;
import com.yupi.yuaiagent.knowflow.erp.planning.mapper.PlanningResourceMapper;
import com.yupi.yuaiagent.knowflow.erp.planning.mapper.PlanningRoutingMapper;
import com.yupi.yuaiagent.knowflow.erp.planning.mapper.SchedulePlanMapper;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.AiExplanation;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.AdjustmentHistory;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.AiSuggestion;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.GanttRow;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.GanttTask;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.ImpactRow;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.LockRequest;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.MaterialReadinessItem;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.OperationStep;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.OrderPoolItem;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PlanMetric;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PlanVersion;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PlanningOrderQuery;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PlanningRequest;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PublishDrafts;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PublishCheck;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PublishImpact;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PublishResult;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PublishDraftRow;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.PublishRow;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.ReadinessIssue;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.ReadinessItem;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.ReadinessResult;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.RiskItem;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.SchedulePlan;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.ScheduleTaskRow;
import com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.TaskMoveRequest;
import lombok.extern.slf4j.Slf4j;
import cn.knowflow.vendor.springai.chat.client.ChatClient;
import cn.knowflow.vendor.springai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;

import javax.sql.DataSource;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PlanningService {

    private static final String READY = "可排产";
    private static final String WARNING = "有风险";
    private static final String BLOCKED = "阻塞";

    private final PlanningBomMapper bomMapper;
    private final PlanningOrderMapper orderMapper;
    private final PlanningRoutingMapper routingMapper;
    private final PlanningResourceMapper resourceMapper;
    private final SchedulePlanMapper planMapper;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<ChatModel> chatModelProvider;
    private final AtomicLong planSequence = new AtomicLong(1);
    private final JdbcTemplate jdbcTemplate;
    private final ScheduleEngine scheduleEngine;

    public PlanningService(
            PlanningBomMapper bomMapper,
            PlanningOrderMapper orderMapper,
            PlanningRoutingMapper routingMapper,
            PlanningResourceMapper resourceMapper,
            SchedulePlanMapper planMapper,
            ObjectMapper objectMapper,
            ObjectProvider<ChatModel> chatModelProvider,
            @Qualifier("erpDataSource") DataSource erpDataSource,
            ScheduleEngine scheduleEngine) {
        this.bomMapper = bomMapper;
        this.orderMapper = orderMapper;
        this.routingMapper = routingMapper;
        this.resourceMapper = resourceMapper;
        this.planMapper = planMapper;
        this.objectMapper = objectMapper;
        this.chatModelProvider = chatModelProvider;
        this.jdbcTemplate = new JdbcTemplate(erpDataSource);
        this.scheduleEngine = scheduleEngine;
    }

    public List<OrderPoolItem> listOrders(PlanningOrderQuery query) {
        LambdaQueryWrapper<PlanningOrder> wrapper = new LambdaQueryWrapper<PlanningOrder>()
                .eq(PlanningOrder::getStatus, "pending")
                .orderByAsc(PlanningOrder::getDueDate)
                .orderByAsc(PlanningOrder::getOrderNo);
        if (StringUtils.hasText(query.workshop())) {
            wrapper.eq(PlanningOrder::getWorkshop, query.workshop());
        }
        if (StringUtils.hasText(query.priority())) {
            wrapper.eq(PlanningOrder::getPriority, query.priority());
        }
        return orderMapper.selectList(wrapper)
                .stream()
                .map(this::toOrderPoolItem)
                .filter(order -> !StringUtils.hasText(query.keyword())
                        || (order.orderNo() + order.customer() + order.productCode() + order.productName())
                        .contains(query.keyword()))
                .filter(order -> !StringUtils.hasText(query.readiness()) || query.readiness().equals(order.readiness()))
                .toList();
    }

    @Transactional("erpTransactionManager")
    public List<OrderPoolItem> pushSalesDraftToOrderPool(Long draftId) {
        Map<String, Object> draft = jdbcTemplate.queryForMap("""
                select id, sales_order_no, customer_name, order_status
                from erp_sales_order
                where id = ?
                """, draftId);
        String orderStatus = Objects.toString(draft.get("order_status"), "");
        if (!"draft".equals(orderStatus) && !"sales_order_draft".equals(orderStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "仅销售订单草稿可以推入订单池，当前状态：" + orderStatus);
        }
        List<Map<String, Object>> lines = jdbcTemplate.queryForList("""
                select line_no, product_code, product_name, quantity, unit
                from erp_sales_order_line
                where sales_order_id = ?
                order by line_no
                """, draftId);
        if (lines.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "销售订单草稿没有明细行，无法推入订单池。");
        }
        String salesOrderNo = Objects.toString(draft.get("sales_order_no"), "SO-DRAFT-" + draftId);
        String customerName = Objects.toString(draft.get("customer_name"), "未填写客户");
        List<OrderPoolItem> imported = new ArrayList<>();
        for (Map<String, Object> line : lines) {
            String productCode = Objects.toString(line.get("product_code"), "");
            String productName = Objects.toString(line.get("product_name"), "");
            String orderNo = lines.size() == 1 ? salesOrderNo : salesOrderNo + "-" + line.get("line_no");
            String qty = formatDraftQty(line.get("quantity"), Objects.toString(line.get("unit"), ""));
            OrderReadinessSnapshot snapshot = evaluateOrderReadiness(orderNo, productCode, productName, qty);
            jdbcTemplate.update("""
                    insert into erp_planning_order
                    (order_no, customer, product_code, product_name, qty, due_date, priority, workshop, readiness, risk, risks_json, status)
                    values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending')
                    on duplicate key update
                        customer = values(customer),
                        product_code = values(product_code),
                        product_name = values(product_name),
                        qty = values(qty),
                        due_date = values(due_date),
                        priority = values(priority),
                        workshop = values(workshop),
                        readiness = values(readiness),
                        risk = values(risk),
                        risks_json = values(risks_json),
                        status = 'pending'
                    """, orderNo, customerName, productCode, productName, qty, "-", "普通",
                    workshopFor(productCode), snapshot.readiness(), snapshot.riskText(), writeJson(snapshot.riskKeys()));
            imported.add(loadOrder(orderNo));
        }
        jdbcTemplate.update("update erp_sales_order set order_status = 'pushed_to_planning' where id = ?", draftId);
        return imported;
    }

    public ReadinessResult checkReadiness(PlanningRequest request) {
        List<OrderPoolItem> selected = selectOrders(request.orderIds());
        if (selected.isEmpty()) {
            return new ReadinessResult("待选择", "请先选择要排产的订单。", 0, 0, 0, 0,
                    readinessChecks(Set.of(), List.of()), List.of(defaultCapacityRisk()),
                    List.of(),
                    "建议先选择本周要排产的订单，系统会检查 BOM、库存、工艺路线和设备日历。");
        }
        List<MaterialReadinessItem> materialItems = calculateMaterialReadiness(selected);
        Set<String> riskKeys = selected.stream()
                .flatMap(order -> order.risks().stream())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        riskKeys.addAll(manufacturingRiskKeys(selected));
        if (materialItems.stream().anyMatch(item -> item.shortageQty() > 0)) {
            riskKeys.add("material");
        }
        if (materialItems.stream().anyMatch(item -> item.status().contains("BOM"))) {
            riskKeys.add("bom");
        }
        int ready = (int) selected.stream().filter(order -> READY.equals(order.readiness())).count();
        int warning = (int) selected.stream().filter(order -> WARNING.equals(order.readiness())).count();
        int blocked = (int) selected.stream().filter(order -> BLOCKED.equals(order.readiness())).count();
        if (materialItems.stream().anyMatch(item -> item.shortageQty() > 0 || item.status().contains("BOM"))) {
            blocked = Math.max(blocked, 1);
        }
        if (riskKeys.contains("routing") && blocked == 0) {
            warning = Math.max(warning, 1);
        }
        String status = blocked > 0 ? BLOCKED : warning > 0 ? WARNING : READY;
        String text = blocked > 0
                ? blocked + " 张订单存在严重资料或物料缺口，不能直接发布。"
                : warning > 0 ? warning + " 张订单需要确认瓶颈、库存或工艺资料。" : "所选订单均可进入初版排程。";
        String aiText = blocked > 0
                ? "当前选择中存在阻塞订单，主要原因是 BOM 用量缺失和关键物料短缺。建议先补齐 BOM 或生成采购催料任务。"
                : warning > 0 ? "当前订单可以进入模拟排程，但需要关注高负荷资源、库存或草稿工艺。"
                : "所选订单资料齐套，可以直接生成初版甘特图方案。";
        List<RiskItem> risks = buildRiskItems(riskKeys, materialItems, selected);
        ReadinessResult result = new ReadinessResult(status, text, selected.size(), ready, warning, blocked,
                readinessChecks(riskKeys, materialItems), risks, materialItems, aiText);
        saveReadinessBatch(request, result);
        refreshOrderReadiness(selected);
        return result;
    }

    @Transactional("erpTransactionManager")
    public SchedulePlan generatePlan(PlanningRequest request) {
        ReadinessResult readiness = checkReadiness(request);
        String planId = "PLAN-" + DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now()) + "-" + planSequence.getAndIncrement();
        List<String> adjustments = request.adjustments() == null ? List.of("lock-rush", "overtime") : request.adjustments();
        ScheduleStrategy strategy = planningStrategy(request);
        ScheduleContext context = buildScheduleContext(planId, request, readiness, strategy);
        List<ScheduleTaskRow> taskRows = scheduleEngine.generate(context);
        List<GanttRow> rows = toGanttRows(taskRows);
        List<PlanMetric> metrics = calculateScheduleMetrics(taskRows, readiness);
        AiExplanation aiExplanation = explainWithAi(planId, readiness, taskRows, adjustments);
        SchedulePlan plan = new SchedulePlan(
                planId,
                "本周排产方案",
                "draft",
                request.orderIds() == null ? List.of() : request.orderIds(),
                readiness,
                ganttDays(strategy),
                rows,
                metrics,
                adjustedMetrics(adjustments),
                impactRows(taskRows),
                publishImpacts(taskRows, readiness),
                publishRows(taskRows, readiness),
                publishChecks(adjustments, readiness),
                aiExplanation,
                taskRows,
                adjustments
        );
        savePlan(plan, null);
        saveRisks(planId, readiness);
        saveVersion(planId, "generate", "计划员", "生成初版排产方案", plan);
        seedAiSuggestions(plan);
        return plan;
    }

    public SchedulePlan getPlan(String planId) {
        SchedulePlanEntity entity = findPlanEntity(planId);
        if (entity == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "排产方案不存在：" + planId);
        }
        return toSchedulePlan(entity);
    }

    @Transactional("erpTransactionManager")
    public SchedulePlan adjustPlan(String planId, PlanningRequest request) {
        SchedulePlan source = getPlan(planId);
        List<String> adjustments = request.adjustments() == null ? List.of() : request.adjustments();
        List<ScheduleTaskRow> adjustedTasks = applyAdjustmentPolicy(planId, source.taskRows(), source.readiness(), adjustments);
        AiExplanation aiExplanation = explainWithAi(planId, source.readiness(), adjustedTasks, adjustments);
        SchedulePlan adjusted = new SchedulePlan(
                source.planId(),
                source.planNo(),
                "adjusted",
                source.selectedOrderIds(),
                source.readiness(),
                source.ganttDays(),
                toGanttRows(adjustedTasks),
                calculateScheduleMetrics(adjustedTasks, source.readiness()),
                adjustedMetrics(adjustments),
                impactRows(adjustedTasks),
                publishImpacts(adjustedTasks, source.readiness()),
                publishRows(adjustedTasks, source.readiness()),
                publishChecks(adjustments, source.readiness()),
                aiExplanation,
                adjustedTasks,
                adjustments
        );
        saveVersion(planId, "policy_adjust", "计划员", "调整策略复算", source);
        savePlan(adjusted, findPlanEntity(planId));
        seedAiSuggestions(adjusted);
        return adjusted;
    }

    public AiExplanation explain(String planId) {
        return getPlan(planId).explanation();
    }

    public Flux<String> streamAiChat(String planId, String message) {
        if (!StringUtils.hasText(message)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "message cannot be empty");
        }
        SchedulePlan plan = getPlan(planId);
        String prompt = buildAiChatPrompt(plan, message);
        StringBuilder answer = new StringBuilder();
        ChatModel chatModel = chatModelProvider.getIfAvailable();
        if (chatModel == null) {
            String fallback = "当前没有可用的大模型配置。基于当前方案，建议先检查瓶颈资源、缺料订单和发布前审批项。";
            saveAiChatLog(planId, prompt, fallback, true);
            return Flux.just(fallback);
        }
        try {
            return ChatClient.builder(chatModel)
                    .defaultSystem("你是 ERP AI 排产助手。只能围绕当前排产方案、任务、风险、调整记录回答，回答要专业、克制、可执行。")
                    .build()
                    .prompt()
                    .user(prompt)
                    .stream()
                    .content()
                    .doOnNext(answer::append)
                    .doOnComplete(() -> saveAiChatLog(planId, prompt, answer.toString(), false))
                    .onErrorResume(error -> {
                        String fallback = "AI 流式解释失败：" + error.getMessage() + "。请先查看当前方案的风险项、瓶颈资源和发布检查。";
                        saveAiChatLog(planId, prompt, fallback, true);
                        return Flux.just(fallback);
                    });
        } catch (Exception e) {
            String fallback = "AI 流式解释暂不可用：" + e.getMessage();
            saveAiChatLog(planId, prompt, fallback, true);
            return Flux.just(fallback);
        }
    }

    @Transactional("erpTransactionManager")
    public SchedulePlan moveTask(String planId, String taskId, TaskMoveRequest request) {
        SchedulePlan source = getPlan(planId);
        ScheduleTaskRow before = source.taskRows().stream()
                .filter(row -> taskId.equals(row.taskId())).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "排产任务不存在：" + taskId));
        if (before.locked()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "任务已锁定，请先解锁再调整。");
        }
        if (!StringUtils.hasText(request.reason())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "拖拽调整必须填写原因。");
        }
        List<ScheduleTaskRow> rows = source.taskRows().stream()
                .map(row -> taskId.equals(row.taskId()) ? moveRow(row, request) : row)
                .toList();
        rows = markConflicts(rows);
        saveAdjustment(planId, taskId, "drag_move", before, request,
                "拖拽调整：" + request.reason() + "。系统已检测资源冲突并复算影响指标。");
        saveVersion(planId, "drag_move", request.operatorName(), request.reason(), source);
        SchedulePlan adjusted = new SchedulePlan(planId, source.planNo(), "adjusted", source.selectedOrderIds(),
                source.readiness(), source.ganttDays(), toGanttRows(rows), calculateScheduleMetrics(rows, source.readiness()),
                adjustedMetrics(source.adjustments()), impactRows(rows), publishImpacts(rows, source.readiness()), publishRows(rows, source.readiness()),
                publishChecks(source.adjustments(), source.readiness()), explainWithAi(planId, source.readiness(), rows, source.adjustments()), rows, source.adjustments());
        savePlan(adjusted, findPlanEntity(planId));
        return adjusted;
    }

    public List<AdjustmentHistory> listAdjustments(String planId) {
        return jdbcTemplate.query("""
                        select id, task_id, adjustment_type, impact_text, operator_name, created_at
                        from erp_schedule_plan_adjustment
                        where plan_id = ?
                        order by created_at desc, id desc
                        """,
                (rs, rowNum) -> new AdjustmentHistory(
                        rs.getLong("id"),
                        rs.getString("task_id"),
                        rs.getString("adjustment_type"),
                        rs.getString("impact_text"),
                        rs.getString("operator_name"),
                        String.valueOf(rs.getTimestamp("created_at"))
                ), planId);
    }

    @Transactional("erpTransactionManager")
    public SchedulePlan undoLastAdjustment(String planId) {
        SchedulePlan current = getPlan(planId);
        Map<String, Object> snapshot = jdbcTemplate.query("""
                        select snapshot_json
                        from erp_schedule_plan_version
                        where plan_id = ?
                        order by version_no desc, id desc
                        limit 1
                        """,
                rs -> rs.next() ? readJson(rs.getString("snapshot_json"), new TypeReference<Map<String, Object>>() {
                }, Map.of()) : Map.of(),
                planId);
        if (snapshot.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "暂无可撤销的调整版本。");
        }
        SchedulePlan restored = objectMapper.convertValue(snapshot, SchedulePlan.class);
        saveAdjustment(planId, null, "undo", current, restored, "撤销最近一次人工调整，恢复到上一版本快照。");
        savePlan(restored, findPlanEntity(planId));
        return restored;
    }

    @Transactional("erpTransactionManager")
    public SchedulePlan lockTask(String planId, LockRequest request) {
        SchedulePlan source = getPlan(planId);
        List<ScheduleTaskRow> rows = source.taskRows().stream()
                .map(row -> request.taskId().equals(row.taskId())
                        ? new ScheduleTaskRow(row.id(), row.taskId(), row.orderNo(), row.productCode(), row.productName(),
                        row.operationNo(), row.operationName(), row.resourceCode(), row.resourceName(), row.startTime(), row.endTime(),
                        row.durationHours(), request.locked() ? "locked" : "normal", request.locked(), request.reason())
                        : row)
                .toList();
        saveAdjustment(planId, request.taskId(), request.locked() ? "lock" : "unlock", source.taskRows(), request,
                (request.locked() ? "锁定任务：" : "解锁任务：") + request.reason());
        saveVersion(planId, request.locked() ? "lock" : "unlock", request.operatorName(), request.reason(), source);
        SchedulePlan adjusted = new SchedulePlan(planId, source.planNo(), "adjusted", source.selectedOrderIds(),
                source.readiness(), source.ganttDays(), toGanttRows(rows), calculateScheduleMetrics(rows, source.readiness()),
                adjustedMetrics(source.adjustments()), impactRows(rows), publishImpacts(rows, source.readiness()), publishRows(rows, source.readiness()),
                publishChecks(source.adjustments(), source.readiness()), explainWithAi(planId, source.readiness(), rows, source.adjustments()), rows, source.adjustments());
        savePlan(adjusted, findPlanEntity(planId));
        return adjusted;
    }

    public List<PlanVersion> listVersions(String planId) {
        return jdbcTemplate.query("""
                        select id, version_no, version_type, operator_name, remark, created_at
                        from erp_schedule_plan_version
                        where plan_id = ?
                        order by version_no desc, id desc
                        """,
                (rs, rowNum) -> new PlanVersion(
                        rs.getLong("id"),
                        rs.getInt("version_no"),
                        rs.getString("version_type"),
                        rs.getString("operator_name"),
                        rs.getString("remark"),
                        String.valueOf(rs.getTimestamp("created_at"))
                ), planId);
    }

    private String buildAiChatPrompt(SchedulePlan plan, String message) {
        return "用户问题：" + message
                + "\n排产方案：" + writeJson(plan)
                + "\n回答要求："
                + "\n1. 只解释当前方案中的订单、工序、资源、风险和发布草稿。"
                + "\n2. 如果用户问是否可以提前或调整，请给出影响项和需要人工确认的事项。"
                + "\n3. 不要自动承诺正式发布，只能给计划员建议。";
    }

    private void saveAiChatLog(String planId, String prompt, String answer, boolean fallbackFlag) {
        try {
            jdbcTemplate.update("""
                    insert into erp_schedule_plan_explain_log
                    (plan_id, model_name, prompt_text, explanation_text, fallback_flag)
                    values (?, ?, ?, ?, ?)
                    """, planId, "dashscope/qwen-stream", prompt, answer, fallbackFlag ? 1 : 0);
        } catch (Exception e) {
            log.warn("ERP planning AI stream log skipped: {}", e.getMessage());
        }
    }

    @Transactional("erpTransactionManager")
    public PublishResult publish(String planId) {
        SchedulePlan plan = getPlan(planId);
        SchedulePlan published = new SchedulePlan(plan.planId(), plan.planNo(), "published", plan.selectedOrderIds(),
                plan.readiness(), plan.ganttDays(), plan.ganttRows(), plan.scheduleMetrics(), plan.adjustedMetrics(),
                plan.impactRows(), plan.publishImpacts(), plan.publishRows(), plan.publishChecks(), plan.explanation(), plan.taskRows(), plan.adjustments());
        savePlan(published, findPlanEntity(planId));
        PublishDrafts drafts = createPublishDrafts(plan);
        savePublishLog(planId, drafts);
        return new PublishResult(planId, "published", "生产计划已发布，已生成生产、采购、仓储、销售草稿单据。", plan.publishRows(), plan.publishChecks(), drafts);
    }

    public PublishDrafts listPublishDrafts(String planId) {
        return new PublishDrafts(
                queryDraftRows("production", """
                        select id, '生产' module, order_no object, concat(operation_name, ' / ', resource_name) action,
                               owner, status, audit_note
                        from erp_production_task_draft where plan_id = ? order by id
                        """, planId),
                queryDraftRows("purchase", """
                        select id, '采购' module, concat(material_name, ' ', required_qty) object, '采购/催料草稿' action,
                               '采购跟单' owner, status, audit_note
                        from erp_purchase_request_draft where plan_id = ? order by id
                        """, planId),
                queryDraftRows("warehouse", """
                        select id, '仓储' module, material_name object, '备料草稿' action,
                               '仓库员' owner, status, audit_note
                        from erp_warehouse_prepare_draft where plan_id = ? order by id
                        """, planId),
                queryDraftRows("sales", """
                        select id, '销售' module, order_no object, '交期风险提醒' action,
                               '销售跟单' owner, status, risk_text audit_note
                        from erp_sales_delivery_notice where plan_id = ? order by id
                        """, planId)
        );
    }

    private List<PublishDraftRow> queryDraftRows(String draftType, String sql, String planId) {
        return jdbcTemplate.query(sql,
                (rs, rowNum) -> new PublishDraftRow(
                        rs.getLong("id"),
                        draftType,
                        rs.getString("module"),
                        rs.getString("object"),
                        rs.getString("action"),
                        rs.getString("owner"),
                        rs.getString("status"),
                        rs.getString("audit_note")
                ), planId);
    }

    private List<OrderPoolItem> selectOrders(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return orderMapper.selectList(new LambdaQueryWrapper<PlanningOrder>()
                        .in(PlanningOrder::getOrderNo, new LinkedHashSet<>(ids))
                        .orderByAsc(PlanningOrder::getDueDate))
                .stream()
                .map(this::toOrderPoolItem)
                .toList();
    }

    private OrderPoolItem toOrderPoolItem(PlanningOrder order) {
        OrderReadinessSnapshot snapshot = evaluateOrderReadiness(order.getOrderNo(), order.getProductCode(), order.getProductName(), order.getQty());
        List<String> riskKeys = new ArrayList<>(snapshot.riskKeys());
        riskKeys.addAll(readJson(order.getRisksJson(), new TypeReference<List<String>>() {
        }, List.of()));
        String riskText = snapshot.issues().isEmpty() && StringUtils.hasText(order.getRisk())
                ? order.getRisk()
                : snapshot.riskText();
        return new OrderPoolItem(
                order.getOrderNo(),
                order.getOrderNo(),
                order.getCustomer(),
                order.getProductCode(),
                order.getProductName(),
                order.getQty(),
                order.getDueDate(),
                order.getPriority(),
                order.getWorkshop(),
                snapshot.productStatus(),
                snapshot.bomStatus(),
                snapshot.routingStatus(),
                snapshot.inventoryStatus(),
                snapshot.readiness(),
                riskText,
                riskKeys.stream().distinct().toList(),
                snapshot.issues()
        );
    }

    private OrderReadinessSnapshot evaluateOrderReadiness(String orderNo, String productCode, String productName, String qty) {
        List<ReadinessIssue> issues = new ArrayList<>();
        List<String> risks = new ArrayList<>();
        String productStatus = "OK";
        String bomStatus = "OK";
        String routingStatus = "OK";
        String inventoryStatus = "OK";

        if (!hasProductMaster(productCode, productName)) {
            productStatus = "缺商品资料";
            risks.add("product");
            issues.add(new ReadinessIssue("product", "缺商品资料", "danger",
                    "订单没有可引用的商品资料，不能进入排产。",
                    "去商品资料补齐", "/knowflow/erp/products", Map.of("productCode", safe(productCode))));
        }

        PlanningBom bom = validBomFor(productCode);
        if (bom == null) {
            bomStatus = "缺BOM";
            risks.add("bom");
            issues.add(new ReadinessIssue("bom", "缺BOM", "danger",
                    "没有有效 BOM，无法展开物料需求。",
                    "去生产资料维护BOM", "/knowflow/erp/manufacturing-data", Map.of("tab", "bom", "productCode", safe(productCode))));
        }

        PlanningRouting routing = validRoutingFor(productCode);
        if (routing == null) {
            routingStatus = "缺工艺";
            risks.add("routing");
            issues.add(new ReadinessIssue("routing", "缺工艺", "danger",
                    "没有有效工艺路线，无法判断工序和资源。",
                    "去生产资料维护工艺", "/knowflow/erp/manufacturing-data", Map.of("tab", "routing", "productCode", safe(productCode))));
        }

        if (bom == null) {
            inventoryStatus = "待检查";
        } else {
            InventoryCheck inventoryCheck = checkInventoryByBom(bom, qty);
            inventoryStatus = inventoryCheck.status();
            if (inventoryCheck.shortageQty() > 0) {
                risks.add("material");
                risks.add("inventory");
                issues.add(new ReadinessIssue("inventory", "缺库存", "warning",
                        "按 BOM 展开后缺口 " + round(inventoryCheck.shortageQty()) + "，可进入待排但必须处理缺料风险。",
                        "去库存台账补数据", "/knowflow/erp/warehouse", Map.of("productCode", safe(productCode), "materialCode", safe(inventoryCheck.materialCode()))));
            }
        }

        String readiness = issues.stream().anyMatch(issue -> "danger".equals(issue.level())) ? BLOCKED
                : issues.isEmpty() ? READY : WARNING;
        String riskText = issues.isEmpty() ? "齐套，可进入排产" :
                issues.stream().map(ReadinessIssue::title).distinct().collect(Collectors.joining("；"));
        return new OrderReadinessSnapshot(productStatus, bomStatus, routingStatus, inventoryStatus, readiness,
                riskText, risks.stream().distinct().toList(), issues);
    }

    private boolean hasProductMaster(String productCode, String productName) {
        if (!StringUtils.hasText(productCode) && !StringUtils.hasText(productName)) {
            return false;
        }
        try {
            Integer total = jdbcTemplate.queryForObject("select count(1) from product", Integer.class);
            if (total == null || total == 0) {
                return true;
            }
            Integer matched = jdbcTemplate.queryForObject("""
                    select count(1)
                    from product
                    where coalesce(deleted, 0) = 0
                      and (product_code = ? or product_name = ?)
                    """, Integer.class, productCode, productName);
            return matched != null && matched > 0;
        } catch (Exception e) {
            return true;
        }
    }

    private PlanningBom validBomFor(String productCode) {
        if (!StringUtils.hasText(productCode)) {
            return null;
        }
        List<PlanningBom> boms = bomMapper.selectList(new LambdaQueryWrapper<PlanningBom>()
                .eq(PlanningBom::getProductCode, productCode)
                .orderByDesc(PlanningBom::getId));
        for (PlanningBom bom : boms) {
            if (!"有效".equals(bom.getStatus())) {
                continue;
            }
            List<com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.BomItem> items =
                    readJson(bom.getItemsJson(), new TypeReference<List<com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.BomItem>>() {
                    }, List.of());
            if (!items.isEmpty() && items.stream().allMatch(item -> item.qtyPer() > 0)) {
                return bom;
            }
        }
        return null;
    }

    private PlanningRouting validRoutingFor(String productCode) {
        if (!StringUtils.hasText(productCode)) {
            return null;
        }
        List<PlanningRouting> routings = routingMapper.selectList(new LambdaQueryWrapper<PlanningRouting>()
                .eq(PlanningRouting::getProductCode, productCode)
                .orderByDesc(PlanningRouting::getId));
        for (PlanningRouting routing : routings) {
            if (!"有效".equals(routing.getStatus())) {
                continue;
            }
            List<OperationStep> operations = readJson(routing.getOperationsJson(), new TypeReference<List<OperationStep>>() {
            }, List.of());
            if (!operations.isEmpty() && operations.stream().noneMatch(step -> !StringUtils.hasText(step.hours()) || step.hours().contains("待补"))) {
                return routing;
            }
        }
        return null;
    }

    private InventoryCheck checkInventoryByBom(PlanningBom bom, String qty) {
        List<com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.BomItem> items =
                readJson(bom.getItemsJson(), new TypeReference<List<com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.BomItem>>() {
                }, List.of());
        double orderQty = parseQty(qty);
        double shortageQty = 0;
        String shortageMaterial = "-";
        boolean lowStock = false;
        for (com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.BomItem item : items) {
            InventoryBalance inventory = loadInventory(item.materialCode(), item.materialName(), item.availableQty());
            InboundSupply inbound = loadInboundSupply(item.materialCode(), item.materialName());
            double requiredQty = orderQty * item.qtyPer() * (1 + Math.max(0, item.lossRate()));
            double availableQty = Math.max(0, inventory.availableQty() - inventory.lockedQty() - inventory.safetyStock());
            double shortage = Math.max(0, requiredQty - availableQty - inbound.quantity());
            if (shortage > 0) {
                shortageQty += shortage;
                if ("-".equals(shortageMaterial)) {
                    shortageMaterial = item.materialCode();
                }
            }
            lowStock = lowStock || Math.max(0, inventory.availableQty() - inventory.lockedQty()) < inventory.safetyStock();
        }
        if (shortageQty > 0) {
            return new InventoryCheck("缺库存", shortageQty, shortageMaterial);
        }
        return new InventoryCheck(lowStock ? "低库存" : "OK", 0, "-");
    }

    private void refreshOrderReadiness(List<OrderPoolItem> selected) {
        for (OrderPoolItem item : selected) {
            try {
                jdbcTemplate.update("""
                        update erp_planning_order
                        set readiness = ?, risk = ?, risks_json = ?
                        where order_no = ?
                        """, item.readiness(), item.risk(), writeJson(item.risks()), item.orderNo());
            } catch (Exception e) {
                log.debug("ERP planning order readiness refresh skipped: {}", e.getMessage());
            }
        }
    }

    private String formatDraftQty(Object quantity, String unit) {
        String qty = Objects.toString(quantity, "0");
        if (qty.endsWith(".0000")) {
            qty = qty.substring(0, qty.length() - 5);
        }
        return (qty + " " + (StringUtils.hasText(unit) ? unit : "PCS")).trim();
    }

    private String workshopFor(String productCode) {
        PlanningRouting routing = validRoutingFor(productCode);
        if (routing == null) {
            return "-";
        }
        List<OperationStep> operations = readJson(routing.getOperationsJson(), new TypeReference<List<OperationStep>>() {
        }, List.of());
        if (operations.isEmpty() || !StringUtils.hasText(operations.get(0).workCenter())) {
            return "-";
        }
        String workCenter = operations.get(0).workCenter();
        int separator = workCenter.indexOf('/');
        return separator > 0 ? workCenter.substring(0, separator).trim() : workCenter.trim();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private List<MaterialReadinessItem> calculateMaterialReadiness(List<OrderPoolItem> selected) {
        List<MaterialReadinessItem> result = new ArrayList<>();
        Map<String, Double> reservedByMaterial = new HashMap<>();
        for (OrderPoolItem order : selected) {
            PlanningBom bom = activeBom(order.productCode());
            if (bom == null) {
                PlanningBom draftBom = anyBom(order.productCode());
                String status = draftBom == null ? "BOM缺失" : "BOM未发布";
                String suggestion = draftBom == null ? "先补齐 BOM，再进入正式发布。" : "发布有效 BOM 后重新齐套检查。";
                result.add(new MaterialReadinessItem(order.orderNo(), order.productCode(), "-", status, "PCS",
                        parseQty(order.qty()), 0, 0, 0, parseQty(order.qty()), "待技术确认", "-", status, suggestion));
                continue;
            }
            List<com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.BomItem> items =
                    readJson(bom.getItemsJson(), new TypeReference<List<com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.BomItem>>() {
                    }, List.of());
            if (items.isEmpty()) {
                result.add(new MaterialReadinessItem(order.orderNo(), order.productCode(), "-", "BOM明细为空", "PCS",
                        parseQty(order.qty()), 0, 0, 0, parseQty(order.qty()), "待技术确认", "-", "BOM缺失", "维护 BOM 子件明细。"));
                continue;
            }
            for (com.yupi.yuaiagent.knowflow.erp.planning.model.PlanningModels.BomItem item : items) {
                double orderQty = parseQty(order.qty());
                double required = item.qtyPer() <= 0 ? 0 : orderQty * item.qtyPer() * (1 + Math.max(0, item.lossRate()));
                InventoryBalance inventory = loadInventory(item.materialCode(), item.materialName(), item.availableQty());
                double alreadyReserved = reservedByMaterial.getOrDefault(item.materialCode(), 0D);
                double available = Math.max(0, inventory.availableQty() - inventory.lockedQty() - inventory.safetyStock() - alreadyReserved);
                InboundSupply inboundSupply = loadInboundSupply(item.materialCode(), item.materialName());
                double onOrder = inboundSupply.quantity();
                double shortage = item.qtyPer() <= 0 ? orderQty : Math.max(0, required - available - onOrder);
                if (shortage <= 0) {
                    reservedByMaterial.put(item.materialCode(), alreadyReserved + required);
                }
                double netBeforeSafety = Math.max(0, inventory.availableQty() - inventory.lockedQty() - alreadyReserved);
                String status = item.qtyPer() <= 0 ? "BOM用量缺失" : shortage > 0 ? "缺料" : netBeforeSafety < inventory.safetyStock() ? "低库存" : "齐套";
                String suggestion = switch (status) {
                    case "BOM用量缺失" -> "补齐用量后重新齐套检查。";
                    case "缺料" -> "生成采购催料草稿，或后置相关工序。";
                    case "低库存" -> "通知仓储复核安全库存。";
                    default -> "可进入排程。";
                };
                result.add(new MaterialReadinessItem(order.orderNo(), order.productCode(), item.materialCode(), item.materialName(),
                        item.unit(), round(required), round(available), round(inventory.lockedQty()), round(onOrder), round(shortage),
                        shortage > 0 ? inboundSupply.expectedDate() : "-", substituteFor(item.materialCode()), status, suggestion));
            }
        }
        return result;
    }

    private Set<String> manufacturingRiskKeys(List<OrderPoolItem> selected) {
        Set<String> riskKeys = new LinkedHashSet<>();
        for (OrderPoolItem order : selected) {
            PlanningBom bom = activeBom(order.productCode());
            if (bom == null) {
                riskKeys.add("bom");
            }
            RoutingHealth routingHealth = routingHealth(order.productCode());
            if (!routingHealth.ok()) {
                riskKeys.add("routing");
            }
        }
        return riskKeys;
    }

    private PlanningBom activeBom(String productCode) {
        return bomMapper.selectOne(new LambdaQueryWrapper<PlanningBom>()
                .eq(PlanningBom::getProductCode, productCode)
                .eq(PlanningBom::getStatus, "有效")
                .last("limit 1"));
    }

    private PlanningBom anyBom(String productCode) {
        return bomMapper.selectOne(new LambdaQueryWrapper<PlanningBom>()
                .eq(PlanningBom::getProductCode, productCode)
                .orderByDesc(PlanningBom::getVersion)
                .last("limit 1"));
    }

    private PlanningRouting activeRouting(String productCode) {
        return routingMapper.selectOne(new LambdaQueryWrapper<PlanningRouting>()
                .eq(PlanningRouting::getProductCode, productCode)
                .eq(PlanningRouting::getStatus, "有效")
                .last("limit 1"));
    }

    private PlanningRouting anyRouting(String productCode) {
        return routingMapper.selectOne(new LambdaQueryWrapper<PlanningRouting>()
                .eq(PlanningRouting::getProductCode, productCode)
                .orderByDesc(PlanningRouting::getVersion)
                .last("limit 1"));
    }

    private RoutingHealth routingHealth(String productCode) {
        PlanningRouting routing = activeRouting(productCode);
        if (routing == null) {
            return new RoutingHealth(false, "缺有效工艺路线");
        }
        List<OperationStep> operations = readJson(routing.getOperationsJson(), new TypeReference<List<OperationStep>>() {
        }, List.of());
        if (operations.isEmpty()) {
            return new RoutingHealth(false, "缺工序明细");
        }
        boolean hasIncompleteOperation = operations.stream().anyMatch(operation ->
                !StringUtils.hasText(operation.no())
                        || !StringUtils.hasText(operation.name())
                        || !StringUtils.hasText(operation.workCenter())
                        || !StringUtils.hasText(operation.equipment())
                        || !StringUtils.hasText(operation.hours())
                        || operation.hours().contains("待"));
        return hasIncompleteOperation ? new RoutingHealth(false, "工序、工时或设备未补齐") : new RoutingHealth(true, "完整");
    }

    private void saveReadinessBatch(PlanningRequest request, ReadinessResult result) {
        try {
            String batchNo = "MRP-" + DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
            jdbcTemplate.update("""
                    insert into erp_readiness_check_batch
                    (batch_no, selected_order_ids_json, status, summary_text, operator_name)
                    values (?, ?, ?, ?, ?)
                    """, batchNo, writeJson(request.orderIds()), result.status(), result.text(), "计划员");
            for (MaterialReadinessItem item : result.materialItems()) {
                jdbcTemplate.update("""
                        insert into erp_readiness_check_item
                        (batch_no, order_no, product_code, material_code, material_name, required_qty,
                         available_qty, locked_qty, on_order_qty, shortage_qty, status, suggestion)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """, batchNo, item.orderNo(), item.productCode(), item.materialCode(), item.materialName(),
                        item.requiredQty(), item.availableQty(), item.lockedQty(), item.onOrderQty(), item.shortageQty(),
                        item.status(), item.suggestion());
            }
        } catch (Exception e) {
            log.warn("ERP readiness batch log skipped: {}", e.getMessage());
        }
    }

    private SchedulePlanEntity findPlanEntity(String planId) {
        return planMapper.selectOne(new LambdaQueryWrapper<SchedulePlanEntity>()
                .eq(SchedulePlanEntity::getPlanId, planId)
                .last("limit 1"));
    }

    private void savePlan(SchedulePlan plan, SchedulePlanEntity existing) {
        SchedulePlanEntity entity = existing == null ? new SchedulePlanEntity() : existing;
        entity.setPlanId(plan.planId());
        entity.setPlanNo(plan.planNo());
        entity.setStatus(plan.status());
        entity.setSelectedOrderIdsJson(writeJson(plan.selectedOrderIds()));
        entity.setReadinessJson(writeJson(plan.readiness()));
        entity.setGanttDaysJson(writeJson(plan.ganttDays()));
        entity.setGanttRowsJson(writeJson(plan.ganttRows()));
        entity.setScheduleMetricsJson(writeJson(plan.scheduleMetrics()));
        entity.setAdjustedMetricsJson(writeJson(plan.adjustedMetrics()));
        entity.setImpactRowsJson(writeJson(plan.impactRows()));
        entity.setPublishImpactsJson(writeJson(plan.publishImpacts()));
        entity.setPublishRowsJson(writeJson(plan.publishRows()));
        entity.setPublishChecksJson(writeJson(plan.publishChecks()));
        entity.setExplanationJson(writeJson(plan.explanation()));
        entity.setAdjustmentsJson(writeJson(plan.adjustments()));
        entity.setPublishedAt("published".equals(plan.status()) ? LocalDateTime.now() : entity.getPublishedAt());
        if (entity.getId() == null) {
            planMapper.insert(entity);
        } else {
            planMapper.updateById(entity);
        }
        saveTaskRows(plan.planId(), plan.taskRows());
    }

    private SchedulePlan toSchedulePlan(SchedulePlanEntity entity) {
        return new SchedulePlan(
                entity.getPlanId(),
                entity.getPlanNo(),
                entity.getStatus(),
                readJson(entity.getSelectedOrderIdsJson(), new TypeReference<List<String>>() {
                }, List.of()),
                readJson(entity.getReadinessJson(), new TypeReference<ReadinessResult>() {
                }, null),
                readJson(entity.getGanttDaysJson(), new TypeReference<List<String>>() {
                }, List.of()),
                readJson(entity.getGanttRowsJson(), new TypeReference<List<GanttRow>>() {
                }, List.of()),
                readJson(entity.getScheduleMetricsJson(), new TypeReference<List<PlanMetric>>() {
                }, List.of()),
                readJson(entity.getAdjustedMetricsJson(), new TypeReference<List<PlanMetric>>() {
                }, List.of()),
                readJson(entity.getImpactRowsJson(), new TypeReference<List<ImpactRow>>() {
                }, List.of()),
                readJson(entity.getPublishImpactsJson(), new TypeReference<List<PublishImpact>>() {
                }, List.of()),
                readJson(entity.getPublishRowsJson(), new TypeReference<List<PublishRow>>() {
                }, List.of()),
                readJson(entity.getPublishChecksJson(), new TypeReference<List<PublishCheck>>() {
                }, List.of()),
                readJson(entity.getExplanationJson(), new TypeReference<AiExplanation>() {
                }, null),
                loadTaskRows(entity.getPlanId()),
                readJson(entity.getAdjustmentsJson(), new TypeReference<List<String>>() {
                }, List.of())
        );
    }

    private List<ScheduleTaskRow> buildScheduleTasks(String planId, PlanningRequest request, ReadinessResult readiness) {
        ScheduleStrategy strategy = planningStrategy(request);
        return scheduleEngine.generate(buildScheduleContext(planId, request, readiness, strategy));
    }

    private ScheduleContext buildScheduleContext(String planId, PlanningRequest request, ReadinessResult readiness, ScheduleStrategy strategy) {
        List<OrderPoolItem> selected = selectOrders(request.orderIds());
        if (selected.isEmpty()) {
            selected = listOrders(new PlanningOrderQuery(null, request.workshop(), null, null)).stream().limit(3).toList();
        }
        Map<String, PlanningResource> resourceMap = resourceMapper.selectList(null).stream()
                .collect(Collectors.toMap(PlanningResource::getResourceCode, item -> item, (a, b) -> a));
        Map<String, List<OperationStep>> operationsByProduct = new LinkedHashMap<>();
        for (OrderPoolItem order : selected) {
            operationsByProduct.putIfAbsent(order.productCode(), operationsFor(order.productCode()));
        }
        return new ScheduleContext(planId, strategy, selected, readiness, operationsByProduct, resourceMap, loadResourceRules());
    }

    private ScheduleStrategy planningStrategy(PlanningRequest request) {
        LocalDate start = parseLocalDate(request.dateFrom(), LocalDate.now());
        LocalDate end = parseLocalDate(request.dateTo(), start.plusDays(5));
        if (end.isBefore(start)) {
            end = start.plusDays(5);
        }
        List<String> adjustments = request.adjustments() == null ? List.of() : request.adjustments();
        String goal = StringUtils.hasText(request.goal()) ? request.goal() : "delivery";
        return new ScheduleStrategy(start, end, goal, adjustments);
    }

    private LocalDate parseLocalDate(String value, LocalDate fallback) {
        if (!StringUtils.hasText(value)) {
            return fallback;
        }
        try {
            return LocalDate.parse(value);
        } catch (Exception e) {
            return fallback;
        }
    }

    private List<ResourceMatchRule> loadResourceRules() {
        try {
            return jdbcTemplate.query("""
                            select id, operation_keyword, work_center_keyword, equipment_keyword, resource_code, priority
                            from erp_schedule_resource_rule
                            where status = 'active'
                            order by priority asc, id asc
                            """,
                    (rs, rowNum) -> new ResourceMatchRule(
                            rs.getLong("id"),
                            rs.getString("operation_keyword"),
                            rs.getString("work_center_keyword"),
                            rs.getString("equipment_keyword"),
                            rs.getString("resource_code"),
                            rs.getInt("priority")
                    ));
        } catch (Exception e) {
            log.debug("ERP planning resource rules unavailable, using resource text fallback: {}", e.getMessage());
            return List.of();
        }
    }

    private List<OperationStep> operationsFor(String productCode) {
        PlanningRouting routing = activeRouting(productCode);
        if (routing == null) {
            routing = anyRouting(productCode);
        }
        if (routing == null) {
            return List.of();
        }
        return readJson(routing.getOperationsJson(), new TypeReference<List<OperationStep>>() {
        }, List.of());
    }

    private List<GanttRow> toGanttRows(List<ScheduleTaskRow> taskRows) {
        LocalDateTime base = ganttBase(taskRows);
        int windowDays = ganttWindowDays(taskRows, base);
        Map<String, List<ScheduleTaskRow>> grouped = taskRows.stream()
                .collect(Collectors.groupingBy(ScheduleTaskRow::resourceName, LinkedHashMap::new, Collectors.toList()));
        return grouped.entrySet().stream()
                .map(entry -> new GanttRow(entry.getKey(), resourceLoad(entry.getValue()), entry.getValue().stream()
                        .map(row -> new GanttTask(
                                row.taskId(),
                                row.orderNo(),
                                row.orderNo() + " " + row.operationName(),
                                displayTime(row.startTime()),
                                leftPercent(row.startTime(), base, windowDays),
                                Math.max(8, widthPercent(row.durationHours(), windowDays)),
                                row.level(),
                                row.operationName(),
                                row.startTime(),
                                row.endTime()
                        ))
                        .toList()))
                .toList();
    }

    private List<PlanMetric> calculateScheduleMetrics(List<ScheduleTaskRow> rows, ReadinessResult readiness) {
        long blocked = rows.stream().filter(row -> "blocked".equals(row.level())).count();
        long warning = rows.stream().filter(row -> "warning".equals(row.level()) || "bottleneck".equals(row.level())).count();
        double onTime = rows.isEmpty() ? 0 : Math.max(78, 100 - blocked * 8 - warning * 1.5);
        long resources = rows.stream().map(ScheduleTaskRow::resourceCode).distinct().count();
        return List.of(
                new PlanMetric("准交率", String.format("%.1f%%", onTime), blocked > 0 ? "阻塞订单已后置" : "按当前资料推算"),
                new PlanMetric("排程任务", String.valueOf(rows.size()), "工序级任务已落库"),
                new PlanMetric("资源数", String.valueOf(resources), "涉及产线/工作中心"),
                new PlanMetric("风险项", String.valueOf(readiness.risks().size()), "齐套、产能、库存、工艺")
        );
    }

    private List<ImpactRow> impactRows(List<ScheduleTaskRow> rows) {
        List<ImpactRow> impacts = new ArrayList<>();
        rows.stream().filter(ScheduleTaskRow::locked).findFirst().ifPresent(row ->
                impacts.add(new ImpactRow(row.orderNo() + " 急单", "未锁定", "锁定优先窗口", "拖拽和自动排程不会覆盖急单优先策略")));
        if (rows.stream().anyMatch(row -> "blocked".equals(row.level()))) {
            impacts.add(new ImpactRow("阻塞订单", "直接排入计划", "缺料后置/待确认", "发布时生成采购催料和销售交期提醒"));
        }
        if (rows.stream().anyMatch(row -> "bottleneck".equals(row.level()))) {
            impacts.add(new ImpactRow("瓶颈资源", "负荷不透明", "标记瓶颈并建议加班/外协", "需要车间主管人工确认"));
        }
        if (impacts.isEmpty()) {
            impacts.add(new ImpactRow("排产方案", "待生成", "已生成可执行工序", "生产、仓储可按任务窗口准备"));
        }
        return impacts;
    }

    private List<ScheduleTaskRow> applyAdjustmentPolicy(String planId, List<ScheduleTaskRow> source, ReadinessResult readiness, List<String> adjustments) {
        List<String> active = adjustments == null ? List.of() : adjustments;
        Set<String> shortageOrders = readiness == null || readiness.materialItems() == null
                ? Set.of()
                : readiness.materialItems().stream()
                .filter(item -> item.shortageQty() > 0 || item.status().contains("BOM"))
                .map(MaterialReadinessItem::orderNo)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<ScheduleTaskRow> rows = new ArrayList<>();
        for (ScheduleTaskRow row : source) {
            String level = row.level();
            String risk = row.riskText();
            String end = row.endTime();
            boolean bottleneck = "bottleneck".equals(row.level()) || isBottleneckResource(row.resourceCode());
            if (active.contains("outsource") && bottleneck && !row.locked()) {
                level = "outsourced";
                risk = "已建议外协释放瓶颈资源，需确认供应能力和成本。";
            }
            if (active.contains("overtime") && bottleneck) {
                level = "overtime";
                risk = "使用加班窗口，需主管审批。";
            }
            if (active.contains("postpone-shortage") && shortageOrders.contains(row.orderNo())) {
                level = "blocked";
                end = "待缺料解除";
                risk = "缺料订单后置，发布后生成采购催料。";
            }
            rows.add(new ScheduleTaskRow(row.id(), row.taskId(), row.orderNo(), row.productCode(), row.productName(),
                    row.operationNo(), row.operationName(), row.resourceCode(), row.resourceName(), row.startTime(), end,
                    row.durationHours(), level, row.locked(), risk));
        }
        saveAdjustment(planId, null, "policy_adjust", source, adjustments, "人工切换调整策略并完成影响复算。");
        return rows;
    }

    private ScheduleTaskRow moveRow(ScheduleTaskRow row, TaskMoveRequest request) {
        String resourceCode = StringUtils.hasText(request.resourceCode()) ? request.resourceCode() : row.resourceCode();
        String resourceName = StringUtils.hasText(request.resourceName()) ? request.resourceName() : lookupResourceName(resourceCode);
        String start = StringUtils.hasText(request.startTime()) ? request.startTime() : row.startTime();
        String end = StringUtils.hasText(request.endTime()) ? request.endTime() : row.endTime();
        return new ScheduleTaskRow(row.id(), row.taskId(), row.orderNo(), row.productCode(), row.productName(),
                row.operationNo(), row.operationName(), resourceCode, resourceName, start, end, row.durationHours(),
                "manual", row.locked(), "人工拖拽调整：" + request.reason());
    }

    private List<ScheduleTaskRow> markConflicts(List<ScheduleTaskRow> rows) {
        List<ScheduleTaskRow> result = new ArrayList<>();
        for (ScheduleTaskRow row : rows) {
            boolean conflict = rows.stream().anyMatch(other -> !row.taskId().equals(other.taskId())
                    && Objects.equals(row.resourceName(), other.resourceName())
                    && overlap(row.startTime(), row.endTime(), other.startTime(), other.endTime()));
            result.add(conflict
                    ? new ScheduleTaskRow(row.id(), row.taskId(), row.orderNo(), row.productCode(), row.productName(),
                    row.operationNo(), row.operationName(), row.resourceCode(), row.resourceName(), row.startTime(), row.endTime(),
                    row.durationHours(), "conflict", row.locked(), "资源时间冲突，请调整窗口或选择替代资源。")
                    : row);
        }
        return result;
    }

    private boolean overlap(String startA, String endA, String startB, String endB) {
        LocalDateTime a1 = parseDateTime(startA);
        LocalDateTime a2 = parseDateTime(endA);
        LocalDateTime b1 = parseDateTime(startB);
        LocalDateTime b2 = parseDateTime(endB);
        return a1 != null && a2 != null && b1 != null && b2 != null && a1.isBefore(b2) && b1.isBefore(a2);
    }

    private void saveTaskRows(String planId, List<ScheduleTaskRow> rows) {
        jdbcTemplate.update("delete from erp_schedule_plan_task where plan_id = ?", planId);
        if (rows == null) {
            return;
        }
        LocalDateTime base = ganttBase(rows);
        int windowDays = ganttWindowDays(rows, base);
        for (ScheduleTaskRow row : rows) {
            jdbcTemplate.update("""
                    insert into erp_schedule_plan_task
                    (plan_id, task_id, order_no, product_code, product_name, operation_no, operation_name,
                     resource_code, resource_name, start_time, end_time, duration_hours, left_percent, width_percent,
                     task_level, lock_flag, source_type, risk_text)
                    values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    planId, row.taskId(), row.orderNo(), row.productCode(), row.productName(), row.operationNo(), row.operationName(),
                    row.resourceCode(), row.resourceName(), parseDate(row.startTime()), parseDate(row.endTime()), row.durationHours(),
                    leftPercent(row.startTime(), base, windowDays), widthPercent(row.durationHours(), windowDays),
                    row.level(), row.locked() ? 1 : 0, "algorithm", row.riskText());
        }
    }

    private List<ScheduleTaskRow> loadTaskRows(String planId) {
        return jdbcTemplate.query("""
                        select * from erp_schedule_plan_task
                        where plan_id = ?
                        order by start_time, id
                        """,
                (rs, rowNum) -> new ScheduleTaskRow(
                        rs.getLong("id"),
                        rs.getString("task_id"),
                        rs.getString("order_no"),
                        rs.getString("product_code"),
                        rs.getString("product_name"),
                        rs.getString("operation_no"),
                        rs.getString("operation_name"),
                        rs.getString("resource_code"),
                        rs.getString("resource_name"),
                        formatDateTime(rs.getTimestamp("start_time") == null ? null : rs.getTimestamp("start_time").toLocalDateTime()),
                        formatDateTime(rs.getTimestamp("end_time") == null ? null : rs.getTimestamp("end_time").toLocalDateTime()),
                        rs.getDouble("duration_hours"),
                        rs.getString("task_level"),
                        rs.getInt("lock_flag") == 1,
                        rs.getString("risk_text")
                ), planId);
    }

    private void saveRisks(String planId, ReadinessResult readiness) {
        jdbcTemplate.update("delete from erp_schedule_plan_risk where plan_id = ?", planId);
        for (RiskItem risk : readiness.risks()) {
            jdbcTemplate.update("""
                    insert into erp_schedule_plan_risk
                    (plan_id, risk_key, risk_level, risk_title, risk_text, suggestion)
                    values (?, ?, ?, ?, ?, ?)
                    """, planId, risk.key(), risk.level(), risk.title(), risk.text(), risk.suggestion());
        }
    }

    private void saveAdjustment(String planId, String taskId, String type, Object before, Object after, String impact) {
        jdbcTemplate.update("""
                insert into erp_schedule_plan_adjustment
                (plan_id, task_id, adjustment_type, before_json, after_json, impact_text, operator_name)
                values (?, ?, ?, ?, ?, ?, ?)
                """, planId, taskId, type, writeJson(before), writeJson(after), impact, "计划员");
    }

    private void saveVersion(String planId, String versionType, String operatorName, String remark, SchedulePlan snapshot) {
        Integer nextVersion = jdbcTemplate.query("""
                        select coalesce(max(version_no), 0) + 1
                        from erp_schedule_plan_version
                        where plan_id = ?
                        """,
                rs -> rs.next() ? rs.getInt(1) : 1,
                planId);
        jdbcTemplate.update("""
                insert into erp_schedule_plan_version
                (plan_id, version_no, version_type, snapshot_json, operator_name, remark)
                values (?, ?, ?, ?, ?, ?)
                """, planId, nextVersion == null ? 1 : nextVersion, versionType, writeJson(snapshot),
                StringUtils.hasText(operatorName) ? operatorName : "计划员", remark);
    }

    private AiExplanation explainWithAi(String planId, ReadinessResult readiness, List<ScheduleTaskRow> rows, List<String> adjustments) {
        String prompt = "你是 ERP AI 排产助手，请用中文解释排产方案。"
                + "\n齐套结果：" + writeJson(readiness)
                + "\n任务：" + writeJson(rows)
                + "\n人工调整：" + writeJson(adjustments)
                + "\n要求：说明优先级、瓶颈、风险、需要人工确认的事项。";
        String fallback = explanation(readiness, adjustments).text();
        boolean fallbackFlag = false;
        String content = fallback;
        try {
            ChatModel chatModel = chatModelProvider.getIfAvailable();
            if (chatModel != null) {
                content = ChatClient.builder(chatModel)
                        .defaultSystem("你是面向中小制造企业的 ERP AI 排产解释助手，回答要专业、克制、可执行。")
                        .build()
                        .prompt()
                        .user(prompt)
                        .call()
                        .content();
            } else {
                fallbackFlag = true;
            }
        } catch (Exception e) {
            fallbackFlag = true;
            log.warn("ERP planning AI explanation fallback: {}", e.getMessage());
        }
        AiExplanation result = new AiExplanation(
                rows.isEmpty() ? "暂无可排任务。" : "已生成工序级排产方案，包含瓶颈、缺料和发布影响说明。",
                List.of("订单优先级", "BOM 齐套", "工艺路线", "资源日历", "人工调整记录"),
                readiness.risks(),
                List.of("确认瓶颈资源", "处理缺料订单", "发布前检查联动草稿"),
                StringUtils.hasText(content) ? content : fallback
        );
        jdbcTemplate.update("""
                insert into erp_schedule_plan_explain_log
                (plan_id, model_name, prompt_text, explanation_text, fallback_flag)
                values (?, ?, ?, ?, ?)
                """, planId, "dashscope/qwen", prompt, result.text(), fallbackFlag ? 1 : 0);
        return result;
    }

    private void seedAiSuggestions(SchedulePlan plan) {
        jdbcTemplate.update("delete from erp_schedule_ai_suggestion where plan_id = ? and status = 'pending'", plan.planId());
        if (plan.taskRows().stream().anyMatch(row -> "bottleneck".equals(row.level()) || "overtime".equals(row.level()))) {
            insertSuggestion(plan.planId(), "capacity", "瓶颈资源处理", "建议对高负荷资源开启加班窗口，或将非急单瓶颈工序转外协。",
                    "预计准交率提升 1.6%，但需要主管审批或成本确认。");
        }
        if (plan.readiness() != null && plan.readiness().materialItems().stream().anyMatch(item -> item.shortageQty() > 0)) {
            insertSuggestion(plan.planId(), "material", "缺料订单后置", "建议将缺料订单的组装/包装工序后置，并生成采购催料草稿。",
                    "避免发布不可执行任务，同时向销售同步交期风险。");
        }
        if (plan.taskRows().stream().anyMatch(row -> "conflict".equals(row.level()))) {
            insertSuggestion(plan.planId(), "conflict", "资源冲突修复", "检测到同资源时间重叠，建议撤销最近拖拽或改到备用资源。",
                    "消除甘特图冲突，减少车间执行歧义。");
        }
    }

    private void insertSuggestion(String planId, String type, String title, String detail, String impact) {
        jdbcTemplate.update("""
                insert into erp_schedule_ai_suggestion
                (plan_id, suggestion_type, title, detail, impact_text, status)
                values (?, ?, ?, ?, ?, 'pending')
                """, planId, type, title, detail, impact);
    }

    public List<AiSuggestion> listAiSuggestions(String planId) {
        return jdbcTemplate.query("""
                        select id, suggestion_type, title, detail, impact_text, status, created_at
                        from erp_schedule_ai_suggestion
                        where plan_id = ?
                        order by created_at desc, id desc
                        """,
                (rs, rowNum) -> new AiSuggestion(
                        rs.getLong("id"),
                        rs.getString("suggestion_type"),
                        rs.getString("title"),
                        rs.getString("detail"),
                        rs.getString("impact_text"),
                        rs.getString("status"),
                        String.valueOf(rs.getTimestamp("created_at"))
                ), planId);
    }

    @Transactional("erpTransactionManager")
    public SchedulePlan acceptAiSuggestion(String planId, Long id) {
        AiSuggestion suggestion = updateAiSuggestionStatus(planId, id, "accepted");
        SchedulePlan plan = getPlan(planId);
        List<String> adjustments = new ArrayList<>(plan.adjustments() == null ? List.of() : plan.adjustments());
        if ("capacity".equals(suggestion.suggestionType()) && !adjustments.contains("overtime")) {
            adjustments.add("overtime");
        }
        if ("material".equals(suggestion.suggestionType()) && !adjustments.contains("postpone-shortage")) {
            adjustments.add("postpone-shortage");
        }
        return adjustPlan(planId, new PlanningRequest(plan.selectedOrderIds(), null, null, null, "delivery", adjustments));
    }

    public AiSuggestion updateAiSuggestionStatus(String planId, Long id, String status) {
        jdbcTemplate.update("""
                update erp_schedule_ai_suggestion
                set status = ?
                where plan_id = ? and id = ?
                """, status, planId, id);
        return listAiSuggestions(planId).stream()
                .filter(item -> id.equals(item.id()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "AI 建议不存在：" + id));
    }


    private PublishDrafts createPublishDrafts(SchedulePlan plan) {
        clearDrafts(plan.planId());
        List<PublishDraftRow> production = new ArrayList<>();
        int seq = 1;
        for (ScheduleTaskRow row : plan.taskRows()) {
            String draftNo = "MO-DRAFT-" + plan.planId() + "-" + seq++;
            jdbcTemplate.update("""
                    insert into erp_production_task_draft
                    (draft_no, plan_id, order_no, operation_name, resource_name, start_time, end_time, owner, audit_note)
                    values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, draftNo, plan.planId(), row.orderNo(), row.operationName(), row.resourceName(),
                    parseDate(row.startTime()), parseDate(row.endTime()), "车间主管", row.riskText());
            Long id = jdbcTemplate.queryForObject("select id from erp_production_task_draft where draft_no = ?", Long.class, draftNo);
            production.add(new PublishDraftRow(id, "production", "生产", row.orderNo(), row.operationName() + " / " + row.resourceName(), "车间主管", "待确认", row.riskText()));
        }
        List<PublishDraftRow> purchase = new ArrayList<>();
        List<MaterialReadinessItem> shortageItems = plan.readiness() == null || plan.readiness().materialItems() == null
                ? List.of()
                : plan.readiness().materialItems().stream()
                .filter(item -> item.shortageQty() > 0 && StringUtils.hasText(item.materialCode()) && !"-".equals(item.materialCode()))
                .toList();
        int purchaseSeq = 1;
        for (MaterialReadinessItem item : shortageItems) {
            SupplierInfo supplier = loadSupplier(item.materialCode());
            String draftNo = "PR-DRAFT-" + plan.planId() + "-" + purchaseSeq++;
            jdbcTemplate.update("""
                    insert into erp_purchase_request_draft
                    (draft_no, plan_id, order_no, material_code, material_name, required_qty, due_date, supplier_name, audit_note)
                    values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, draftNo, plan.planId(), item.orderNo(), item.materialCode(), item.materialName(),
                    formatQty(item.shortageQty(), item.unit()), item.expectedDate(), supplier.name(), item.suggestion());
            Long id = jdbcTemplate.queryForObject("select id from erp_purchase_request_draft where draft_no = ?", Long.class, draftNo);
            purchase.add(new PublishDraftRow(id, "purchase", "采购",
                    item.materialName() + " " + formatQty(item.shortageQty(), item.unit()),
                    "生成采购/催料草稿", supplier.owner(), "待确认", item.suggestion()));
        }
        List<PublishDraftRow> warehouse = new ArrayList<>();
        List<MaterialReadinessItem> warehouseItems = plan.readiness() == null || plan.readiness().materialItems() == null
                ? List.of()
                : plan.readiness().materialItems().stream()
                .filter(item -> item.requiredQty() > 0 && StringUtils.hasText(item.materialName()) && !item.status().contains("BOM"))
                .collect(Collectors.toMap(MaterialReadinessItem::materialCode, item -> item, (a, b) -> a, LinkedHashMap::new))
                .values().stream().toList();
        for (MaterialReadinessItem item : warehouseItems) {
            String draftNo = "WH-DRAFT-" + plan.planId() + "-" + (warehouse.size() + 1);
            WarehouseInfo warehouseInfo = loadWarehouse(item.materialCode());
            jdbcTemplate.update("""
                    insert into erp_warehouse_prepare_draft
                    (draft_no, plan_id, order_no, material_name, warehouse_name, prepare_qty, prepare_time, audit_note)
                    values (?, ?, ?, ?, ?, ?, ?, ?)
                    """, draftNo, plan.planId(), item.orderNo(), item.materialName(), warehouseInfo.name(),
                    formatQty(item.requiredQty(), item.unit()), "按工序开始时间提前 1 天", "排产发布联动生成，需仓储确认备料。");
            Long id = jdbcTemplate.queryForObject("select id from erp_warehouse_prepare_draft where draft_no = ?", Long.class, draftNo);
            warehouse.add(new PublishDraftRow(id, "warehouse", "仓储", item.materialName(), "生成备料草稿",
                    warehouseInfo.owner(), "待确认", "排产发布联动生成，需仓储确认备料。"));
        }
        List<PublishDraftRow> sales = new ArrayList<>();
        List<String> blockedOrders = plan.taskRows().stream()
                .filter(row -> "blocked".equals(row.level()))
                .map(ScheduleTaskRow::orderNo)
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        for (String orderNo : blockedOrders) {
            OrderPoolItem order = loadOrder(orderNo);
            String risk = plan.taskRows().stream()
                    .filter(row -> orderNo.equals(row.orderNo()) && StringUtils.hasText(row.riskText()))
                    .map(ScheduleTaskRow::riskText)
                    .findFirst()
                    .orElse("排产存在阻塞风险，需要销售同步交期。");
            String noticeNo = "SALES-NOTICE-" + plan.planId() + "-" + (sales.size() + 1);
            jdbcTemplate.update("""
                    insert into erp_sales_delivery_notice
                    (notice_no, plan_id, order_no, customer, due_date, risk_text, suggestion)
                    values (?, ?, ?, ?, ?, ?, ?)
                    """, noticeNo, plan.planId(), orderNo, order.customer(), order.dueDate(), risk, "建议销售提前同步风险并确认替代交期。");
            Long id = jdbcTemplate.queryForObject("select id from erp_sales_delivery_notice where notice_no = ?", Long.class, noticeNo);
            sales.add(new PublishDraftRow(id, "sales", "销售", orderNo, "生成交期风险提醒", "销售跟单", "待确认", risk));
        }
        return new PublishDrafts(production, purchase, warehouse, sales);
    }

    private void clearDrafts(String planId) {
        jdbcTemplate.update("delete from erp_production_task_draft where plan_id = ?", planId);
        jdbcTemplate.update("delete from erp_purchase_request_draft where plan_id = ?", planId);
        jdbcTemplate.update("delete from erp_warehouse_prepare_draft where plan_id = ?", planId);
        jdbcTemplate.update("delete from erp_sales_delivery_notice where plan_id = ?", planId);
    }

    private void savePublishLog(String planId, PublishDrafts drafts) {
        jdbcTemplate.update("""
                insert into erp_schedule_publish_log
                (plan_id, publish_status, impact_json, operator_name)
                values (?, ?, ?, ?)
                """, planId, "published", writeJson(drafts), "计划员");
    }

    private boolean isBottleneckResource(String resourceCode) {
        if (!StringUtils.hasText(resourceCode)) {
            return false;
        }
        PlanningResource resource = resourceMapper.selectOne(new LambdaQueryWrapper<PlanningResource>()
                .eq(PlanningResource::getResourceCode, resourceCode)
                .last("limit 1"));
        if (resource == null) {
            return false;
        }
        String text = (resource.getStatus() == null ? "" : resource.getStatus())
                + (resource.getLoadText() == null ? "" : resource.getLoadText());
        if (text.contains("瓶颈") || text.contains("高负荷")) {
            return true;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+)").matcher(text);
        return matcher.find() && Integer.parseInt(matcher.group(1)) >= 90;
    }

    private String lookupResourceName(String resourceCode) {
        if (!StringUtils.hasText(resourceCode)) {
            return "未分配资源";
        }
        PlanningResource resource = resourceMapper.selectOne(new LambdaQueryWrapper<PlanningResource>()
                .eq(PlanningResource::getResourceCode, resourceCode)
                .last("limit 1"));
        return resource == null ? resourceCode : resource.getName();
    }

    private record InventoryBalance(double availableQty, double lockedQty, double safetyStock) {
    }

    private record InventoryCheck(String status, double shortageQty, String materialCode) {
    }

    private record OrderReadinessSnapshot(
            String productStatus,
            String bomStatus,
            String routingStatus,
            String inventoryStatus,
            String readiness,
            String riskText,
            List<String> riskKeys,
            List<ReadinessIssue> issues) {
    }

    private record InboundSupply(double quantity, String expectedDate) {
    }

    private record SupplierInfo(String name, String owner) {
    }

    private record WarehouseInfo(String name, String owner) {
    }

    private InventoryBalance loadInventory(String materialCode, String materialName, double fallbackAvailable) {
        InventoryBalance warehouseBalance = loadWarehouseInventory(materialCode, materialName);
        if (warehouseBalance != null) {
            return warehouseBalance;
        }
        try {
            return jdbcTemplate.query("""
                            select coalesce(sum(available_qty), 0) available_qty,
                                   coalesce(sum(locked_qty), 0) locked_qty,
                                   coalesce(max(safety_stock), 0) safety_stock
                            from erp_md_inventory_balance
                            where material_code = ? or material_name = ?
                            """,
                    rs -> rs.next()
                            ? new InventoryBalance(rs.getDouble("available_qty"), rs.getDouble("locked_qty"), rs.getDouble("safety_stock"))
                            : new InventoryBalance(fallbackAvailable, 0, 0),
                    materialCode, materialName);
        } catch (Exception e) {
            return new InventoryBalance(fallbackAvailable, 0, 0);
        }
    }

    private InventoryBalance loadWarehouseInventory(String materialCode, String materialName) {
        try {
            return jdbcTemplate.query("""
                            select count(1) row_count,
                                   coalesce(sum(available_qty), 0) available_qty,
                                   coalesce(sum(reserved_qty + frozen_qty), 0) locked_qty
                            from erp_inventory_balance
                            where deleted = 0
                              and (item_code = ? or item_name = ?)
                            """,
                    rs -> {
                        if (!rs.next() || rs.getInt("row_count") == 0) {
                            return null;
                        }
                        return new InventoryBalance(rs.getDouble("available_qty"), rs.getDouble("locked_qty"), 0);
                    },
                    materialCode, materialName);
        } catch (Exception e) {
            return null;
        }
    }

    private InboundSupply loadInboundSupply(String materialCode, String materialName) {
        try {
            return jdbcTemplate.query("""
                            select coalesce(sum(inbound_qty), 0) inbound_qty,
                                   min(expected_date) expected_date
                            from erp_purchase_order_inbound
                            where (material_code = ? or material_name = ?)
                              and status in ('open', 'confirmed', '在途', '待到货')
                            """,
                    rs -> {
                        if (!rs.next()) {
                            return new InboundSupply(0, "-");
                        }
                        double quantity = rs.getDouble("inbound_qty");
                        String expectedDate = rs.getString("expected_date");
                        return new InboundSupply(quantity, StringUtils.hasText(expectedDate) ? expectedDate : "-");
                    },
                    materialCode, materialName);
        } catch (Exception e) {
            return new InboundSupply(0, "-");
        }
    }

    private String substituteFor(String materialCode) {
        try {
            List<String> values = jdbcTemplate.query("""
                            select substitute_material_code
                            from erp_material_substitute
                            where material_code = ? and status = 'active'
                            order by priority asc, id asc
                            limit 1
                            """,
                    (rs, rowNum) -> rs.getString("substitute_material_code"), materialCode);
            return values.isEmpty() ? "-" : values.get(0);
        } catch (Exception e) {
            return "-";
        }
    }

    private SupplierInfo loadSupplier(String materialCode) {
        try {
            return jdbcTemplate.query("""
                            select coalesce(s.supplier_name, m.supplier_code, '待指定供应商') supplier_name,
                                   coalesce(s.contact_name, '采购跟单') owner_name
                            from erp_md_purchase_material m
                            left join erp_md_supplier s on s.supplier_code = m.supplier_code
                            where m.material_code = ?
                            limit 1
                            """,
                    rs -> rs.next()
                            ? new SupplierInfo(rs.getString("supplier_name"), rs.getString("owner_name"))
                            : new SupplierInfo("待指定供应商", "采购跟单"),
                    materialCode);
        } catch (Exception e) {
            return new SupplierInfo("待指定供应商", "采购跟单");
        }
    }

    private WarehouseInfo loadWarehouse(String materialCode) {
        WarehouseInfo warehouseLedgerInfo = loadWarehouseLedgerInfo(materialCode);
        if (warehouseLedgerInfo != null) {
            return warehouseLedgerInfo;
        }
        try {
            return jdbcTemplate.query("""
                            select coalesce(w.warehouse_name, b.warehouse_code, '待指定仓库') warehouse_name,
                                   coalesce(w.manager, '仓库员') owner_name
                            from erp_md_inventory_balance b
                            left join erp_md_warehouse w on w.warehouse_code = b.warehouse_code
                            where b.material_code = ?
                            order by b.available_qty desc
                            limit 1
                            """,
                    rs -> rs.next()
                            ? new WarehouseInfo(rs.getString("warehouse_name"), rs.getString("owner_name"))
                            : new WarehouseInfo("待指定仓库", "仓库员"),
                    materialCode);
        } catch (Exception e) {
            return new WarehouseInfo("待指定仓库", "仓库员");
        }
    }

    private WarehouseInfo loadWarehouseLedgerInfo(String materialCode) {
        try {
            return jdbcTemplate.query("""
                            select coalesce(warehouse_name, warehouse_code, '待指定仓库') warehouse_name
                            from erp_inventory_balance
                            where deleted = 0 and item_code = ?
                            order by available_qty desc
                            limit 1
                            """,
                    rs -> rs.next() ? new WarehouseInfo(rs.getString("warehouse_name"), "仓库员") : null,
                    materialCode);
        } catch (Exception e) {
            return null;
        }
    }

    private OrderPoolItem loadOrder(String orderNo) {
        PlanningOrder order = orderMapper.selectOne(new LambdaQueryWrapper<PlanningOrder>()
                .eq(PlanningOrder::getOrderNo, orderNo)
                .last("limit 1"));
        if (order != null) {
            return toOrderPoolItem(order);
        }
        return new OrderPoolItem(orderNo, orderNo, "-", "-", "-", "-", "-", "普通", "-",
                "缺商品资料", "待检查", "待检查", "待检查", "阻塞", "订单资料不存在", List.of("order"),
                List.of(new ReadinessIssue("order", "订单资料不存在", "danger",
                        "订单池中没有找到该订单，无法执行齐套检查。", "返回订单池刷新", "/knowflow/erp/planning", Map.of())));
    }

    private String formatQty(double qty, String unit) {
        return String.format("%.2f %s", qty, StringUtils.hasText(unit) ? unit : "");
    }

    private double parseQty(String value) {
        if (!StringUtils.hasText(value)) {
            return 0;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(value.replace(",", ""));
        return matcher.find() ? Double.parseDouble(matcher.group(1)) : 0;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private List<String> ganttDays(ScheduleStrategy strategy) {
        LocalDate start = strategy.startDate();
        return java.util.stream.IntStream.range(0, strategy.windowDays())
                .mapToObj(i -> start.plusDays(i).format(DateTimeFormatter.ofPattern("MM-dd")))
                .toList();
    }

    private String resourceLoad(List<ScheduleTaskRow> rows) {
        double hours = rows.stream().mapToDouble(ScheduleTaskRow::durationHours).sum();
        int load = (int) Math.min(99, Math.round(hours / 48 * 100));
        return (load >= 90 ? "瓶颈 " : "") + load + "%";
    }

    private LocalDateTime ganttBase(List<ScheduleTaskRow> rows) {
        return rows.stream()
                .map(row -> parseDateTime(row.startTime()))
                .filter(Objects::nonNull)
                .min(LocalDateTime::compareTo)
                .map(time -> time.toLocalDate().atTime(8, 0))
                .orElse(LocalDate.now().atTime(8, 0));
    }

    private int ganttWindowDays(List<ScheduleTaskRow> rows, LocalDateTime base) {
        LocalDateTime latest = rows.stream()
                .map(row -> parseDateTime(row.endTime()))
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .orElse(base.plusDays(5));
        long days = Duration.between(base, latest).toDays() + 1;
        return (int) Math.max(1, Math.min(14, days));
    }

    private int leftPercent(String startTime, LocalDateTime base, int windowDays) {
        LocalDateTime start = parseDateTime(startTime);
        if (start == null) {
            return 75;
        }
        long hours = Duration.between(base, start).toHours();
        return (int) Math.max(0, Math.min(92, Math.round(hours / (windowDays * 24.0) * 100)));
    }

    private int widthPercent(double hours, int windowDays) {
        return (int) Math.max(6, Math.min(28, Math.round(hours / (windowDays * 24.0) * 100)));
    }

    private String displayTime(String value) {
        if (!StringUtils.hasText(value) || value.contains("待")) {
            return value;
        }
        return value.substring(5, Math.min(value.length(), 16));
    }

    private Timestamp parseDate(String value) {
        LocalDateTime time = parseDateTime(value);
        return time == null ? null : Timestamp.valueOf(time);
    }

    private LocalDateTime parseDateTime(String value) {
        if (!StringUtils.hasText(value) || value.contains("待")) {
            return null;
        }
        return LocalDateTime.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? "待定" : value.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    private <T> T readJson(String json, TypeReference<T> typeReference, T fallback) {
        if (!StringUtils.hasText(json)) {
            return fallback;
        }
        try {
            return objectMapper.readValue(json, typeReference);
        } catch (Exception e) {
            log.warn("ERP planning JSON parse failed: {}", e.getMessage());
            return fallback;
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("ERP planning JSON serialize failed", e);
        }
    }

    private RiskItem defaultCapacityRisk() {
        return new RiskItem("capacity", "产能待评估", "info", "选择订单后系统会结合资源负荷和设备日历评估瓶颈。", "选择订单并执行齐套检查");
    }

    private List<RiskItem> buildRiskItems(Set<String> riskKeys, List<MaterialReadinessItem> materialItems, List<OrderPoolItem> selected) {
        List<RiskItem> risks = new ArrayList<>();
        if (riskKeys.contains("bom")) {
            long count = materialItems.stream().filter(item -> item.status().contains("BOM")).count();
            risks.add(new RiskItem("bom", "BOM 资料缺失", "danger",
                    count + " 个物料或订单存在 BOM 资料问题，不能直接发布正式排产。", "补齐 BOM 后重新齐套"));
        }
        if (riskKeys.contains("material")) {
            double shortageQty = materialItems.stream().mapToDouble(MaterialReadinessItem::shortageQty).sum();
            risks.add(new RiskItem("material", "关键物料缺口", "danger",
                    "当前齐套检查汇总缺口 " + round(shortageQty) + "，需要采购、替代料或后置策略。", "生成采购催料任务"));
        }
        if (riskKeys.contains("routing")) {
            long count = selected.stream().filter(order -> order.risks().contains("routing") || !routingHealth(order.productCode()).ok()).count();
            risks.add(new RiskItem("routing", "工艺路线待确认", "warning",
                    count + " 张订单缺少有效工艺、工序、工时或设备，标准工时会影响资源负荷计算。", "补齐工艺路线后重新齐套"));
        }
        if (riskKeys.contains("capacity")) {
            risks.add(new RiskItem("capacity", "产能瓶颈", "warning",
                    "所选订单命中高负荷资源或设备日历风险，建议评估加班、外协或后置。", "评估加班/外协"));
        }
        if (riskKeys.contains("stock")) {
            long count = materialItems.stream().filter(item -> "低库存".equals(item.status())).count();
            risks.add(new RiskItem("stock", "低库存提醒", "info",
                    count + " 个物料低于安全库存或接近安全库存，需要仓储复核。", "通知仓储补货"));
        }
        return risks;
    }

    private List<ReadinessItem> readinessChecks(Set<String> riskKeys, List<MaterialReadinessItem> materialItems) {
        double shortageQty = materialItems.stream().mapToDouble(MaterialReadinessItem::shortageQty).sum();
        long bomMissing = materialItems.stream().filter(item -> item.status().contains("BOM")).count();
        long lowStock = materialItems.stream().filter(item -> "低库存".equals(item.status())).count();
        return List.of(
                new ReadinessItem("BOM 齐套", riskKeys.contains("bom") ? bomMissing + " 项 BOM 资料需要补齐" : "所选订单均有关联 BOM", riskKeys.contains("bom") ? "阻塞" : "通过", riskKeys.contains("bom") ? "danger" : "ok"),
                new ReadinessItem("库存与在途", riskKeys.contains("material") ? "缺口合计 " + round(shortageQty) : lowStock > 0 ? lowStock + " 项低库存" : "库存可覆盖当前需求", riskKeys.contains("material") ? "缺料" : "齐套", riskKeys.contains("material") ? "danger" : riskKeys.contains("stock") ? "warn" : "ok"),
                new ReadinessItem("工艺路线", riskKeys.contains("routing") ? "缺有效工艺、工序、工时或设备" : "工序、工时、工作中心已维护", riskKeys.contains("routing") ? "待确认" : "完整", riskKeys.contains("routing") ? "warn" : "ok"),
                new ReadinessItem("设备产能", riskKeys.contains("capacity") ? "存在高负荷或设备日历风险" : "设备日历可承接", riskKeys.contains("capacity") ? "瓶颈" : "可用", riskKeys.contains("capacity") ? "warn" : "ok")
        );
    }

    private List<PlanMetric> adjustedMetrics(List<String> adjustments) {
        List<String> active = adjustments == null ? List.of("lock-rush", "overtime") : adjustments;
        boolean overtime = active.contains("overtime");
        boolean outsource = active.contains("outsource");
        return List.of(
                new PlanMetric("准交率", overtime || outsource ? "96.2%" : "94.6%", "较初版提升"),
                new PlanMetric("瓶颈负荷", outsource ? "86%" : "88%", "高负荷资源"),
                new PlanMetric("加班小时", overtime ? "6h" : "0h", "需审批"),
                new PlanMetric("成本影响", outsource ? "+3.2%" : "+0.8%", "外协 / 加班")
        );
    }

    private List<PublishImpact> publishImpacts(List<ScheduleTaskRow> rows, ReadinessResult readiness) {
        long productionCount = rows == null ? 0 : rows.size();
        long shortageCount = readiness == null || readiness.materialItems() == null ? 0
                : readiness.materialItems().stream().filter(item -> item.shortageQty() > 0).count();
        long warehouseCount = readiness == null || readiness.materialItems() == null ? 0
                : readiness.materialItems().stream().map(MaterialReadinessItem::materialCode).filter(StringUtils::hasText).distinct().count();
        long salesCount = rows == null ? 0
                : rows.stream().filter(row -> "blocked".equals(row.level())).map(ScheduleTaskRow::orderNo).distinct().count();
        return List.of(
                new PublishImpact("生产任务", String.valueOf(productionCount), "按工序任务生成生产草稿，供生产管理模块派工使用。", "ok"),
                new PublishImpact("采购催料", String.valueOf(shortageCount), shortageCount > 0 ? "缺料项需要生成采购或催料任务。" : "当前无缺料采购草稿。", shortageCount > 0 ? "warning" : "ok"),
                new PublishImpact("仓储备料", String.valueOf(warehouseCount), "按齐套物料生成备料提醒。", "ok"),
                new PublishImpact("销售提醒", String.valueOf(salesCount), salesCount > 0 ? "阻塞订单存在交期风险，需要销售确认话术。" : "暂无阻塞交期提醒。", salesCount > 0 ? "warning" : "ok")
        );
    }

    private List<PublishRow> publishRows(List<ScheduleTaskRow> rows, ReadinessResult readiness) {
        long orderCount = rows == null ? 0 : rows.stream().map(ScheduleTaskRow::orderNo).distinct().count();
        long taskCount = rows == null ? 0 : rows.size();
        long shortageCount = readiness == null || readiness.materialItems() == null ? 0
                : readiness.materialItems().stream().filter(item -> item.shortageQty() > 0).count();
        long blockedCount = rows == null ? 0
                : rows.stream().filter(row -> "blocked".equals(row.level())).map(ScheduleTaskRow::orderNo).distinct().count();
        return List.of(
                new PublishRow("生产", orderCount + " 张订单", "生成 " + taskCount + " 个工序任务", "车间主管", "待同步"),
                new PublishRow("采购", shortageCount + " 个缺料项", shortageCount > 0 ? "生成采购/催料任务" : "无需采购草稿", "采购跟单", shortageCount > 0 ? "待通知" : "无需处理"),
                new PublishRow("仓储", "齐套物料", "生成备料和库存占用提醒", "仓库员", "待同步"),
                new PublishRow("销售", blockedCount + " 张风险订单", blockedCount > 0 ? "输出交期风险解释" : "暂无交期阻塞", "销售跟单", blockedCount > 0 ? "待确认" : "无需处理")
        );
    }

    private List<PublishCheck> publishChecks(List<String> adjustments, ReadinessResult readiness) {
        List<String> active = adjustments == null ? List.of("lock-rush", "overtime") : adjustments;
        boolean hasBlocked = readiness != null && readiness.blockedCount() > 0;
        long shortageCount = readiness == null || readiness.materialItems() == null ? 0
                : readiness.materialItems().stream().filter(item -> item.shortageQty() > 0).count();
        List<PublishCheck> checks = new ArrayList<>();
        checks.add(new PublishCheck("齐套结果", hasBlocked ? "存在阻塞项，必须后置或生成协同任务" : "无阻塞齐套项", hasBlocked ? "需确认" : "通过", hasBlocked ? "warn" : "ok"));
        checks.add(new PublishCheck("缺料处理", shortageCount > 0 ? "将生成 " + shortageCount + " 个采购/催料草稿" : "无缺料采购草稿", shortageCount > 0 ? "待采购确认" : "通过", shortageCount > 0 ? "warn" : "ok"));
        checks.add(new PublishCheck("加班审批", "启用加班策略时需主管确认", active.contains("overtime") ? "待批" : "未启用", active.contains("overtime") ? "warn" : "ok"));
        checks.add(new PublishCheck("外协成本", "启用外协策略时需确认供应能力和成本", active.contains("outsource") ? "待确认" : "未启用", active.contains("outsource") ? "warn" : "ok"));
        checks.add(new PublishCheck("审计记录", "保留 AI 建议、人工调整和发布人", "开启", "ok"));
        return checks;
    }

    private AiExplanation explanation(ReadinessResult readiness, List<String> adjustments) {
        List<String> suggestions = new ArrayList<>(List.of("确认瓶颈资源", "处理缺料订单", "发布前检查协同草稿"));
        if (adjustments != null && adjustments.contains("outsource")) {
            suggestions.add("评估外协释放瓶颈产能");
        }
        int riskCount = readiness == null || readiness.risks() == null ? 0 : readiness.risks().size();
        return new AiExplanation(
                "已按订单优先级、齐套结果、工艺路线和资源负荷生成排产方案。",
                List.of("订单优先级", "客户等级", "工艺路线", "资源负荷", "缺料订单后置", "人工调整审计"),
                readiness == null ? List.of() : readiness.risks(),
                suggestions,
                "系统先按锁定订单、急单、客户等级和交期排序；再根据 BOM 齐套、库存、工艺路线和资源负荷安排工序。当前共有 " + riskCount + " 类风险需要计划员在发布前确认。"
        );
    }

    private record RoutingHealth(boolean ok, String message) {
    }
}
