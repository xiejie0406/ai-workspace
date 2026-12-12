package com.yupi.yuaiagent.knowflow.erp.purchase.service;

import com.yupi.yuaiagent.knowflow.erp.config.ErpSchemaInitializationSupport;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.DraftLine;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.PlatformOffer;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.PurchaseActionResult;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.PurchaseChatResult;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.PurchaseInquiry;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.PurchaseLine;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.PurchaseOffer;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.PurchaseOverview;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.RiskNote;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.RpaContactTask;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.SelectedOffer;
import com.yupi.yuaiagent.knowflow.erp.purchase.model.PurchaseAssistantModels.SupplierContact;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class PurchaseAssistantService {

    private static final long MAX_UPLOAD_SIZE = 10L * 1024 * 1024;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String DEMO_TASK_ID = "PUR-DEMO-001";

    private final AtomicLong sequence = new AtomicLong(1);
    private final Map<String, PurchaseTaskState> tasks = new ConcurrentHashMap<>();
    private final JdbcTemplate jdbcTemplate;
    private final ErpSchemaInitializationSupport schemaInitializationSupport;

    public PurchaseAssistantService(@Qualifier("erpDataSource") DataSource erpDataSource,
                                    ErpSchemaInitializationSupport schemaInitializationSupport) {
        this.jdbcTemplate = new JdbcTemplate(erpDataSource);
        this.schemaInitializationSupport = schemaInitializationSupport;
    }

    public PurchaseOverview getDemoOverview() {
        return overview(DEMO_TASK_ID);
    }

    public PurchaseOverview overview(String taskId) {
        return buildOverview(getState(taskId));
    }

    public PurchaseOverview parse(Map<String, Object> body) {
        String text = Objects.toString(body.getOrDefault("text", "我要一台办公电脑和一张学习桌"), "").trim();
        if (text.isBlank()) {
            text = "我要一台办公电脑和一张学习桌";
        }
        PurchaseTaskState state = createTask(text, "ai_chat");
        addAudit(state, "parse", "AI 已解析自然语言采购需求，生成 " + state.baseLines.size() + " 条采购行。");
        persistState(state);
        return buildOverview(state);
    }

    public PurchaseActionResult upload(String taskId, MultipartFile file) {
        PurchaseTaskState state = getState(taskId);
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("采购清单不能为空");
        }
        if (file.getSize() > MAX_UPLOAD_SIZE) {
            throw new IllegalArgumentException("采购清单不能超过 10MB");
        }
        String filename = Objects.toString(file.getOriginalFilename(), "采购清单");
        String lower = filename.toLowerCase(Locale.ROOT);
        if (!(lower.endsWith(".xlsx") || lower.endsWith(".xls") || lower.endsWith(".csv")
                || lower.endsWith(".pdf") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png"))) {
            throw new IllegalArgumentException("仅支持 Excel、CSV、PDF、JPG、PNG 采购清单");
        }
        addAudit(state, "upload", "已接收采购清单：" + filename + "，等待 OCR/表格解析接入。");
        persistState(state);
        return new PurchaseActionResult("已接收采购清单，当前使用样例解析结果继续演示。", buildOverview(state));
    }

    public PurchaseActionResult confirmMatch(String taskId, Long lineId) {
        PurchaseTaskState state = getState(taskId);
        requireLine(state, lineId);
        state.confirmedLineIds.add(lineId);
        addAudit(state, "confirm_match", "采购行 " + lineId + " 已人工确认商品匹配。");
        persistState(state);
        return new PurchaseActionResult("已确认商品匹配。", buildOverview(state));
    }

    public PurchaseActionResult sendInquiry(String taskId, Long lineId) {
        PurchaseTaskState state = getState(taskId);
        requireLine(state, lineId);
        state.inquirySentLineIds.add(lineId);
        addAudit(state, "send_inquiry", "已为采购行 " + lineId + " 生成 QQ / 微信 / 邮箱询价文本。");
        persistState(state);
        insertContactLogs(state, lineId);
        return new PurchaseActionResult("已生成询价文本并记录待外发任务。", buildOverview(state));
    }

    public PurchaseActionResult selectSupplierOffer(String taskId, String offerId) {
        PurchaseTaskState state = getState(taskId);
        PurchaseOffer offer = state.supplierOffers.stream()
                .filter(row -> row.id().equals(offerId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("报价不存在"));
        state.selectedOfferIds.put(offer.lineId(), offer.id());
        addAudit(state, "select_supplier_offer", "已选择供应商报价：" + offer.source() + " / " + offer.unitPrice());
        persistState(state);
        return new PurchaseActionResult("已选择供应商报价。", buildOverview(state));
    }

    public PurchaseActionResult runPlatformCompare(String taskId) {
        PurchaseTaskState state = getState(taskId);
        state.platformCompared = true;
        addAudit(state, "platform_compare", "已触发淘宝 / 1688 半自动比价，平台结果作为参考价。");
        persistState(state);
        return new PurchaseActionResult("已完成平台比价模拟采集。", buildOverview(state));
    }

    public PurchaseActionResult selectPlatformOffer(String taskId, String offerId) {
        PurchaseTaskState state = getState(taskId);
        PlatformOffer offer = state.platformOffers.stream()
                .filter(row -> row.id().equals(offerId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("平台报价不存在"));
        state.selectedOfferIds.put(offer.lineId(), offer.id());
        state.platformCompared = true;
        addAudit(state, "select_platform_offer", "已采用平台参考价：" + offer.platform() + " / " + offer.shop() + " / " + offer.unitPrice());
        persistState(state);
        return new PurchaseActionResult("已采用平台参考价，正式采购前需要补供应商档案。", buildOverview(state));
    }

    public PurchaseActionResult saveDraft(String taskId) {
        PurchaseTaskState state = getState(taskId);
        state.draftSaved = true;
        addAudit(state, "save_draft", "采购单草稿已保存，等待人工确认或审批。");
        persistState(state);
        return new PurchaseActionResult("采购单草稿已保存。", buildOverview(state));
    }

    public PurchaseActionResult validate(String taskId) {
        PurchaseTaskState state = getState(taskId);
        long missingSelection = state.baseLines.stream()
                .filter(line -> !state.selectedOfferIds.containsKey(line.id()))
                .count();
        String message = missingSelection == 0
                ? "校验通过：采购行、供应商、价格来源均已具备。"
                : "校验提醒：仍有 " + missingSelection + " 条采购行未手动选择报价，草稿将使用推荐报价。";
        addAudit(state, "validate", message);
        persistState(state);
        return new PurchaseActionResult(message, buildOverview(state));
    }

    public PurchaseChatResult chat(String taskId, Map<String, Object> body) {
        PurchaseOverview overview = overview(taskId);
        String message = Objects.toString(body.getOrDefault("message", ""), "");
        String reply = "我已基于当前采购任务检查商品匹配、供应商报价和平台参考价。"
                + "当前共有 " + overview.lines().size() + " 条采购行，"
                + overview.supplierOffers().size() + " 条供应商报价，"
                + overview.platformOffers().size() + " 条淘宝 / 1688 参考结果。";
        if (message.contains("风险")) {
            reply = "主要风险是平台价格只做参考、外发询价需要人工确认、正式采购单仍需审批。";
        }
        return new PurchaseChatResult(reply, true, overview);
    }

    public List<RpaContactTask> listRpaContactTasks(String status) {
        if (!databaseAvailable()) {
            return List.of();
        }
        String resolvedStatus = status == null || status.isBlank() ? "pending" : status;
        return jdbcTemplate.queryForList("""
                        select id, task_id, line_id, supplier_name, channel, rpa_mode, request_text, status, created_at
                        from erp_purchase_contact_log
                        where status = ?
                        order by created_at asc, id asc
                        limit 50
                        """, resolvedStatus)
                .stream()
                .map(row -> new RpaContactTask(lng(row.get("id")), str(row.get("task_id")), lng(row.get("line_id")),
                        str(row.get("supplier_name")), str(row.get("channel")), str(row.get("rpa_mode")),
                        str(row.get("request_text")), str(row.get("status")), formatTime(row.get("created_at"))))
                .toList();
    }

    public PurchaseActionResult completeRpaContactTask(Long logId, Map<String, Object> body) {
        if (!databaseAvailable()) {
            throw new IllegalStateException("ERP 数据库不可用，无法回写 RPA 结果");
        }
        List<Map<String, Object>> logs = jdbcTemplate.queryForList(
                "select * from erp_purchase_contact_log where id = ?", logId);
        if (logs.isEmpty()) {
            throw new IllegalArgumentException("RPA 联系任务不存在");
        }
        Map<String, Object> log = logs.get(0);
        String taskId = str(log.get("task_id"));
        String responseText = Objects.toString(body.getOrDefault("responseText", ""), "");
        String status = Objects.toString(body.getOrDefault("status", "done"), "done");
        String externalMessageId = Objects.toString(body.getOrDefault("externalMessageId", ""), "");
        jdbcTemplate.update("""
                update erp_purchase_contact_log
                set response_text = ?, status = ?, external_message_id = ?
                where id = ?
                """, responseText, status, externalMessageId, logId);
        PurchaseTaskState state = getState(taskId);
        addAudit(state, "rpa_contact_callback", "RPA 已回写 " + str(log.get("supplier_name")) + " 的联系结果：" + status);
        persistState(state);
        return new PurchaseActionResult("RPA 联系结果已回写。", buildOverview(state));
    }

    @SuppressWarnings("unchecked")
    public PurchaseActionResult appendPlatformOffers(String taskId, Map<String, Object> body) {
        PurchaseTaskState state = getState(taskId);
        List<Map<String, Object>> offers = (List<Map<String, Object>>) body.getOrDefault("offers", List.of());
        for (Map<String, Object> offer : offers) {
            String id = Objects.toString(offer.getOrDefault("id", "pf-" + state.platformOffers.size() + 1), "");
            Long lineId = lng(offer.getOrDefault("lineId", 1));
            state.platformOffers.removeIf(row -> row.id().equals(id));
            state.platformOffers.add(new PlatformOffer(id, lineId,
                    Objects.toString(offer.getOrDefault("platform", "1688"), "1688"),
                    Objects.toString(offer.getOrDefault("title", ""), ""),
                    Objects.toString(offer.getOrDefault("shop", ""), ""),
                    dbl(offer.getOrDefault("unitPrice", 0)),
                    integer(offer.getOrDefault("similarity", 0)),
                    Objects.toString(offer.getOrDefault("sourceUrl", ""), "")));
        }
        state.platformCompared = true;
        addAudit(state, "platform_offer_callback", "平台采集 Worker 已回写 " + offers.size() + " 条淘宝 / 1688 候选。");
        persistState(state);
        return new PurchaseActionResult("平台比价结果已入库。", buildOverview(state));
    }

    private PurchaseTaskState createTask(String requestText, String sourceType) {
        String taskId = "PUR-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-" + sequence.getAndIncrement();
        PurchaseTaskState state = seedState(taskId, requestText, sourceType);
        tasks.put(taskId, state);
        persistState(state);
        return state;
    }

    private PurchaseTaskState getState(String taskId) {
        String resolvedTaskId = (taskId == null || taskId.isBlank()) ? DEMO_TASK_ID : taskId;
        if (databaseAvailable()) {
            PurchaseTaskState stored = loadState(resolvedTaskId);
            if (stored != null) {
                tasks.put(resolvedTaskId, stored);
                return stored;
            }
        }
        return tasks.computeIfAbsent(resolvedTaskId, id -> {
            PurchaseTaskState state = seedState(id, "我要一台办公电脑和一张学习桌", "demo");
            persistState(state);
            return state;
        });
    }

    private PurchaseTaskState seedState(String taskId, String requestText, String sourceType) {
        PurchaseTaskState state = new PurchaseTaskState();
        state.taskId = taskId;
        state.inquiry = new PurchaseInquiry(
                "PI-" + taskId.replace("PUR-", ""),
                sourceType,
                requestText,
                "draft",
                "采购员",
                LocalDateTime.now().format(DATE_TIME_FORMATTER)
        );
        state.baseLines.add(new PurchaseLine(1L, "办公电脑", 1D, "台", "i5 / 16G / 512G",
                "P-OFFICE-PC-001", "办公电脑标准款", 92, "matched", null));
        state.baseLines.add(new PurchaseLine(2L, "学习桌", 1D, "张", "120cm 左右",
                "P-DESK-120", "学习桌 120cm", 74, "pending_confirm", null));
        state.confirmedLineIds.add(1L);

        state.suppliers.add(new SupplierContact(1L, 1L, "华东办公设备", "张经理", "QQ / 邮箱",
                "3849021", "", "office-east@example.com", "已回复"));
        state.suppliers.add(new SupplierContact(2L, 1L, "深圳数码供应链", "李经理", "微信 / 邮箱",
                "", "sz-digital-li", "li@example.com", "已回复"));
        state.suppliers.add(new SupplierContact(3L, 2L, "家具工厂 A", "王主管", "微信",
                "", "furniture-a", "", "待发送"));

        state.supplierOffers.add(new PurchaseOffer("o1", 1L, "华东办公设备", "华东办公设备", 3280D, 3, 92,
                "含税，3 天发货，支持对公。"));
        state.supplierOffers.add(new PurchaseOffer("o2", 1L, "深圳数码供应链", "深圳数码供应链", 3150D, 5, 88,
                "含税，5 天发货，整机保修。"));
        state.supplierOffers.add(new PurchaseOffer("o3", 2L, "家具工厂 A", "家具工厂 A", 420D, 7, 82,
                "含税，7 天交货，颜色可选。"));

        state.platformOffers.add(new PlatformOffer("p1", 1L, "1688", "商务办公电脑 i5 16G 512G 批发",
                "深圳整机工厂店", 2980D, 76, "https://www.1688.com/"));
        state.platformOffers.add(new PlatformOffer("p2", 1L, "淘宝", "办公台式电脑整机 i5 家用商用",
                "数码优选店", 3299D, 71, "https://www.taobao.com/"));
        state.platformOffers.add(new PlatformOffer("p3", 2L, "1688", "学生学习桌 120cm 可升降写字桌",
                "佛山家具源头厂", 368D, 84, "https://www.1688.com/"));
        state.platformOffers.add(new PlatformOffer("p4", 2L, "淘宝", "儿童学习桌家用书桌 1.2 米",
                "家居旗舰店", 499D, 78, "https://www.taobao.com/"));
        addAudit(state, "create", "采购助手任务已创建。");
        return state;
    }

    private PurchaseOverview buildOverview(PurchaseTaskState state) {
        List<PurchaseLine> lines = state.baseLines.stream()
                .map(line -> {
                    boolean confirmed = state.confirmedLineIds.contains(line.id());
                    int confidence = confirmed ? Math.max(line.confidence(), 88) : line.confidence();
                    String status = confirmed || confidence >= 80 ? "matched" : "pending_confirm";
                    return new PurchaseLine(line.id(), line.requestedName(), line.quantity(), line.unit(), line.specText(),
                            line.productCode(), line.matchedProduct(), confidence, status, selectedOffer(state, line.id()));
                })
                .toList();
        List<SupplierContact> suppliers = state.suppliers.stream()
                .map(row -> {
                    String status = row.status();
                    if (state.inquirySentLineIds.contains(row.lineId()) && "待发送".equals(status)) {
                        status = "已发送";
                    }
                    return new SupplierContact(row.id(), row.lineId(), row.name(), row.contact(), row.channel(),
                            row.qq(), row.wechat(), row.email(), status);
                })
                .toList();
        List<DraftLine> draftLines = lines.stream()
                .map(line -> toDraftLine(state, line))
                .toList();
        List<RiskNote> risks = List.of(
                new RiskNote("info", "联系方式", "供应商包含 QQ、微信和邮箱，当前接口只生成可复制询价文本，真实外发需 RPA 接入。"),
                new RiskNote("warning", "人工确认", "外发询价、采用平台参考价、生成采购单都需要人工确认。"),
                new RiskNote(state.platformCompared ? "success" : "info", "平台比价", state.platformCompared
                        ? "已完成淘宝 / 1688 参考价采集，正式采购前需核对同款。"
                        : "平台比价尚未触发，可在用户不满意供应商报价时启用。")
        );
        return new PurchaseOverview(state.taskId, state.inquiry, lines, suppliers,
                sortedOffers(state.supplierOffers), sortedPlatformOffers(state.platformOffers),
                draftLines, risks, List.copyOf(state.auditTrail));
    }

    private void persistState(PurchaseTaskState state) {
        if (!databaseAvailable()) {
            return;
        }
        try {
            PurchaseOverview overview = buildOverview(state);
            jdbcTemplate.update("""
                    insert into erp_purchase_inquiry
                    (task_id, inquiry_no, source_type, request_text, status, buyer, draft_saved)
                    values (?, ?, ?, ?, ?, ?, ?)
                    on duplicate key update source_type = values(source_type), request_text = values(request_text),
                    status = values(status), buyer = values(buyer), draft_saved = values(draft_saved)
                    """, state.taskId, state.inquiry.inquiryNo(), state.inquiry.sourceType(),
                    state.inquiry.requestText(), state.draftSaved ? "draft_saved" : state.inquiry.status(),
                    state.inquiry.buyer(), state.draftSaved ? 1 : 0);

            jdbcTemplate.update("delete from erp_purchase_order_draft_line where task_id = ?", state.taskId);
            jdbcTemplate.update("delete from erp_purchase_order_draft where task_id = ?", state.taskId);
            jdbcTemplate.update("delete from erp_purchase_offer where task_id = ?", state.taskId);
            jdbcTemplate.update("delete from erp_supplier_contact where task_id = ?", state.taskId);
            jdbcTemplate.update("delete from erp_purchase_inquiry_line where task_id = ?", state.taskId);
            jdbcTemplate.update("delete from erp_purchase_ai_audit_log where task_id = ?", state.taskId);

            for (PurchaseLine line : overview.lines()) {
                jdbcTemplate.update("""
                        insert into erp_purchase_inquiry_line
                        (task_id, line_id, requested_name, quantity, unit, spec_text, product_code,
                         matched_product, confidence, match_status, selected_offer_id)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """, state.taskId, line.id(), line.requestedName(), bd(line.quantity()), line.unit(),
                        line.specText(), line.productCode(), line.matchedProduct(), line.confidence(),
                        line.matchStatus(), line.selectedOffer() == null ? null : line.selectedOffer().id());
            }
            for (SupplierContact supplier : overview.suppliers()) {
                jdbcTemplate.update("""
                        insert into erp_supplier_contact
                        (task_id, contact_id, line_id, supplier_name, contact_name, channel, qq, wechat, email, status)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """, state.taskId, supplier.id(), supplier.lineId(), supplier.name(), supplier.contact(),
                        supplier.channel(), supplier.qq(), supplier.wechat(), supplier.email(), supplier.status());
            }
            for (PurchaseOffer offer : state.supplierOffers) {
                boolean selected = offer.id().equals(state.selectedOfferIds.get(offer.lineId()));
                jdbcTemplate.update("""
                        insert into erp_purchase_offer
                        (task_id, offer_id, line_id, source_type, source_name, supplier_name, unit_price,
                         lead_time_days, confidence, reply_snapshot, selected)
                        values (?, ?, ?, 'supplier', ?, ?, ?, ?, ?, ?, ?)
                        """, state.taskId, offer.id(), offer.lineId(), offer.source(), offer.supplier(),
                        bd(offer.unitPrice()), offer.leadTimeDays(), offer.confidence(), offer.replySnapshot(),
                        selected ? 1 : 0);
            }
            for (PlatformOffer offer : state.platformOffers) {
                boolean selected = offer.id().equals(state.selectedOfferIds.get(offer.lineId()));
                jdbcTemplate.update("""
                        insert into erp_purchase_offer
                        (task_id, offer_id, line_id, source_type, source_name, supplier_name, platform, title,
                         shop, unit_price, similarity, source_url, selected)
                        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """, state.taskId, offer.id(), offer.lineId(), offer.platform(), offer.platform() + " · " + offer.shop(),
                        offer.platform() + " 外部参考", offer.platform(), offer.title(), offer.shop(),
                        bd(offer.unitPrice()), offer.similarity(), offer.sourceUrl(), selected ? 1 : 0);
            }
            if (state.draftSaved) {
                double totalAmount = overview.draftLines().stream().mapToDouble(DraftLine::amount).sum();
                long supplierCount = overview.draftLines().stream().map(DraftLine::supplier).distinct().count();
                jdbcTemplate.update("""
                        insert into erp_purchase_order_draft
                        (task_id, draft_no, status, supplier_count, total_amount, created_by)
                        values (?, ?, 'draft', ?, ?, ?)
                        """, state.taskId, "POD-" + state.taskId.replace("PUR-", ""), supplierCount, bd(totalAmount), state.inquiry.buyer());
                for (DraftLine line : overview.draftLines()) {
                    jdbcTemplate.update("""
                            insert into erp_purchase_order_draft_line
                            (task_id, line_id, supplier_name, item_name, quantity, unit, unit_price, amount, source_snapshot)
                            values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """, state.taskId, line.lineId(), line.supplier(), line.itemName(), bd(line.quantity()),
                            line.unit(), bd(line.unitPrice()), bd(line.amount()), line.source());
                }
            }
            for (AuditEvent event : state.auditEvents) {
                jdbcTemplate.update("""
                        insert into erp_purchase_ai_audit_log
                        (task_id, action, detail, operator_name, created_at)
                        values (?, ?, ?, 'AI 采购助手', ?)
                        """, state.taskId, event.action, event.detail, Timestamp.valueOf(event.createdAt));
            }
        } catch (Exception ignored) {
            // Keep the in-memory task usable when local MySQL is unavailable or still starting.
        }
    }

    private PurchaseTaskState loadState(String taskId) {
        try {
            List<Map<String, Object>> inquiries = jdbcTemplate.queryForList(
                    "select * from erp_purchase_inquiry where task_id = ?", taskId);
            if (inquiries.isEmpty()) {
                return null;
            }
            Map<String, Object> row = inquiries.get(0);
            PurchaseTaskState state = new PurchaseTaskState();
            state.taskId = taskId;
            state.inquiry = new PurchaseInquiry(str(row.get("inquiry_no")), str(row.get("source_type")),
                    str(row.get("request_text")), str(row.get("status")), str(row.get("buyer")),
                    formatTime(row.get("created_at")));
            state.draftSaved = bool(row.get("draft_saved"));

            for (Map<String, Object> lineRow : jdbcTemplate.queryForList(
                    "select * from erp_purchase_inquiry_line where task_id = ? order by line_id", taskId)) {
                Long lineId = lng(lineRow.get("line_id"));
                String selectedOfferId = str(lineRow.get("selected_offer_id"));
                String matchStatus = str(lineRow.get("match_status"));
                state.baseLines.add(new PurchaseLine(lineId, str(lineRow.get("requested_name")),
                        dbl(lineRow.get("quantity")), str(lineRow.get("unit")), str(lineRow.get("spec_text")),
                        str(lineRow.get("product_code")), str(lineRow.get("matched_product")),
                        integer(lineRow.get("confidence")), matchStatus, null));
                if ("matched".equals(matchStatus)) {
                    state.confirmedLineIds.add(lineId);
                }
                if (!selectedOfferId.isBlank()) {
                    state.selectedOfferIds.put(lineId, selectedOfferId);
                }
            }
            for (Map<String, Object> supplierRow : jdbcTemplate.queryForList(
                    "select * from erp_supplier_contact where task_id = ? order by contact_id", taskId)) {
                Long lineId = lng(supplierRow.get("line_id"));
                String status = str(supplierRow.get("status"));
                if ("已发送".equals(status)) {
                    state.inquirySentLineIds.add(lineId);
                }
                state.suppliers.add(new SupplierContact(lng(supplierRow.get("contact_id")), lineId,
                        str(supplierRow.get("supplier_name")), str(supplierRow.get("contact_name")),
                        str(supplierRow.get("channel")), str(supplierRow.get("qq")), str(supplierRow.get("wechat")),
                        str(supplierRow.get("email")), status));
            }
            for (Map<String, Object> offerRow : jdbcTemplate.queryForList(
                    "select * from erp_purchase_offer where task_id = ? order by line_id, unit_price", taskId)) {
                String sourceType = str(offerRow.get("source_type"));
                if ("supplier".equals(sourceType)) {
                    state.supplierOffers.add(new PurchaseOffer(str(offerRow.get("offer_id")), lng(offerRow.get("line_id")),
                            str(offerRow.get("source_name")), str(offerRow.get("supplier_name")),
                            dbl(offerRow.get("unit_price")), integer(offerRow.get("lead_time_days")),
                            integer(offerRow.get("confidence")), str(offerRow.get("reply_snapshot"))));
                } else {
                    state.platformCompared = true;
                    state.platformOffers.add(new PlatformOffer(str(offerRow.get("offer_id")), lng(offerRow.get("line_id")),
                            str(offerRow.get("platform")), str(offerRow.get("title")), str(offerRow.get("shop")),
                            dbl(offerRow.get("unit_price")), integer(offerRow.get("similarity")), str(offerRow.get("source_url"))));
                }
            }
            for (Map<String, Object> auditRow : jdbcTemplate.queryForList(
                    "select * from erp_purchase_ai_audit_log where task_id = ? order by id", taskId)) {
                addAuditTrail(state, str(auditRow.get("detail")));
            }
            if (state.auditTrail.isEmpty()) {
                addAudit(state, "load", "已从数据库加载采购助手任务。");
            }
            return state;
        } catch (Exception e) {
            return null;
        }
    }

    private void insertContactLogs(PurchaseTaskState state, Long lineId) {
        if (!databaseAvailable()) {
            return;
        }
        try {
            PurchaseLine line = state.baseLines.stream()
                    .filter(item -> item.id().equals(lineId))
                    .findFirst()
                    .orElse(null);
            for (SupplierContact supplier : state.suppliers.stream().filter(item -> item.lineId().equals(lineId)).toList()) {
                jdbcTemplate.update("""
                        insert into erp_purchase_contact_log
                        (task_id, line_id, supplier_name, channel, rpa_mode, request_text, status)
                        values (?, ?, ?, ?, 'pending_rpa', ?, 'pending')
                        """, state.taskId, lineId, supplier.name(), supplier.channel(),
                        line == null ? "" : "请报价：" + line.requestedName() + "，数量 " + line.quantity() + line.unit() + "，规格 " + line.specText());
            }
        } catch (Exception ignored) {
        }
    }

    private boolean databaseAvailable() {
        try {
            return schemaInitializationSupport.isDatabaseAvailable("ERP purchase assistant runtime", false);
        } catch (Exception e) {
            return false;
        }
    }

    private SelectedOffer selectedOffer(PurchaseTaskState state, Long lineId) {
        String selectedId = state.selectedOfferIds.get(lineId);
        return selectedId == null ? null : selectedOfferById(state, selectedId);
    }

    private SelectedOffer selectedOfferById(PurchaseTaskState state, String selectedId) {
        for (PurchaseOffer offer : state.supplierOffers) {
            if (offer.id().equals(selectedId)) {
                return new SelectedOffer(offer.id(), offer.lineId(), offer.source(), offer.supplier(), null, null, null,
                        offer.unitPrice(), offer.leadTimeDays(), offer.confidence());
            }
        }
        for (PlatformOffer offer : state.platformOffers) {
            if (offer.id().equals(selectedId)) {
                return new SelectedOffer(offer.id(), offer.lineId(), offer.platform() + " · " + offer.shop(),
                        offer.platform() + " 外部参考", offer.platform(), offer.title(), offer.shop(),
                        offer.unitPrice(), null, offer.similarity());
            }
        }
        return null;
    }

    private DraftLine toDraftLine(PurchaseTaskState state, PurchaseLine line) {
        SelectedOffer selected = line.selectedOffer();
        if (selected == null) {
            PurchaseOffer recommended = state.supplierOffers.stream()
                    .filter(row -> row.lineId().equals(line.id()))
                    .min(Comparator.comparing(PurchaseOffer::unitPrice))
                    .orElse(null);
            selected = recommended == null ? null : new SelectedOffer(recommended.id(), recommended.lineId(),
                    recommended.source(), recommended.supplier(), null, null, null,
                    recommended.unitPrice(), recommended.leadTimeDays(), recommended.confidence());
        }
        double unitPrice = selected == null ? 0D : selected.unitPrice();
        return new DraftLine(line.id(), selected == null ? "待选择" : selected.supplier(), line.matchedProduct(),
                line.quantity(), line.unit(), unitPrice, unitPrice * line.quantity(),
                selected == null ? "待选择报价" : selected.source());
    }

    private List<PurchaseOffer> sortedOffers(List<PurchaseOffer> offers) {
        return offers.stream()
                .sorted(Comparator.comparing(PurchaseOffer::lineId).thenComparing(PurchaseOffer::unitPrice))
                .toList();
    }

    private List<PlatformOffer> sortedPlatformOffers(List<PlatformOffer> offers) {
        return offers.stream()
                .sorted(Comparator.comparing(PlatformOffer::lineId).thenComparing(PlatformOffer::unitPrice))
                .toList();
    }

    private void requireLine(PurchaseTaskState state, Long lineId) {
        boolean exists = state.baseLines.stream().anyMatch(line -> line.id().equals(lineId));
        if (!exists) {
            throw new IllegalArgumentException("采购行不存在");
        }
    }

    private void addAudit(PurchaseTaskState state, String action, String detail) {
        state.auditTrail.add(detail);
        state.auditEvents.add(new AuditEvent(action, detail, LocalDateTime.now()));
    }

    private void addAuditTrail(PurchaseTaskState state, String detail) {
        if (!detail.isBlank()) {
            state.auditTrail.add(detail);
        }
    }

    private BigDecimal bd(Double value) {
        return BigDecimal.valueOf(value == null ? 0D : value);
    }

    private String str(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private Long lng(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(str(value));
    }

    private Integer integer(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        String text = str(value);
        return text.isBlank() ? null : Integer.parseInt(text);
    }

    private Double dbl(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        String text = str(value);
        return text.isBlank() ? 0D : Double.parseDouble(text);
    }

    private boolean bool(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof Number number) {
            return number.intValue() != 0;
        }
        return "true".equalsIgnoreCase(str(value)) || "1".equals(str(value));
    }

    private String formatTime(Object value) {
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime().format(DATE_TIME_FORMATTER);
        }
        return str(value);
    }

    private static class PurchaseTaskState {
        private String taskId;
        private PurchaseInquiry inquiry;
        private final List<PurchaseLine> baseLines = new ArrayList<>();
        private final List<SupplierContact> suppliers = new ArrayList<>();
        private final List<PurchaseOffer> supplierOffers = new ArrayList<>();
        private final List<PlatformOffer> platformOffers = new ArrayList<>();
        private final Set<Long> confirmedLineIds = new HashSet<>();
        private final Set<Long> inquirySentLineIds = new HashSet<>();
        private final Map<Long, String> selectedOfferIds = new HashMap<>();
        private boolean platformCompared;
        private boolean draftSaved;
        private final List<String> auditTrail = new ArrayList<>();
        private final List<AuditEvent> auditEvents = new ArrayList<>();
    }

    private record AuditEvent(String action, String detail, LocalDateTime createdAt) {
    }
}
