package com.yupi.yuaiagent.knowflow.service;

import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.ChatMessage;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.ChatSession;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.Citation;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.DashboardOverview;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.DashboardStat;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.DocumentChunk;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.DocumentItem;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.IngestionStep;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.KnowledgeBase;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.MissedQuestion;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.QaLog;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.QualityTask;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.RiskItem;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * KnowFlow Phase 1 内存数据服务。
 *
 * 先稳定接口契约和前端联调，Phase 2/3 再替换为数据库、文档入库和 RAG 真实实现。
 */
@Service
public class KnowFlowMockDataService {

    private final AtomicLong documentId = new AtomicLong(10);
    private final AtomicLong qaLogId = new AtomicLong(1005);

    private final List<DashboardStat> dashboardStats = new CopyOnWriteArrayList<>();
    private final List<KnowledgeBase> knowledgeBases = new CopyOnWriteArrayList<>();
    private final List<DocumentItem> documents = new CopyOnWriteArrayList<>();
    private final List<DocumentChunk> chunks = new CopyOnWriteArrayList<>();
    private final List<RiskItem> risks = new CopyOnWriteArrayList<>();
    private final List<MissedQuestion> missedQuestions = new CopyOnWriteArrayList<>();
    private final List<IngestionStep> ingestionSteps = new CopyOnWriteArrayList<>();
    private final List<Citation> citations = new CopyOnWriteArrayList<>();
    private final List<ChatSession> chatSessions = new CopyOnWriteArrayList<>();
    private final List<ChatMessage> initialMessages = new CopyOnWriteArrayList<>();
    private final List<QaLog> qaLogs = new CopyOnWriteArrayList<>();
    private final List<QualityTask> qualityTasks = new CopyOnWriteArrayList<>();

    public KnowFlowMockDataService() {
        seedDashboard();
        seedKnowledgeBases();
        seedDocuments();
        seedChunks();
        seedRisks();
        seedChat();
        seedLogsAndTasks();
    }

    public DashboardOverview getDashboardOverview() {
        return new DashboardOverview(
                dashboardStats,
                knowledgeBases,
                documents.stream().limit(5).toList(),
                risks,
                missedQuestions
        );
    }

    public List<DashboardStat> getDashboardStats() {
        return dashboardStats;
    }

    public List<RiskItem> getRisks() {
        return risks;
    }

    public List<MissedQuestion> getMissedQuestions() {
        return missedQuestions;
    }

    public List<KnowledgeBase> listKnowledgeBases(String keyword, String category) {
        return knowledgeBases.stream()
                .filter(kb -> !StringUtils.hasText(category) || "all".equals(category) || category.equals(kb.category()))
                .filter(kb -> !StringUtils.hasText(keyword)
                        || kb.name().contains(keyword)
                        || kb.description().contains(keyword)
                        || kb.category().contains(keyword))
                .toList();
    }

    public Optional<KnowledgeBase> getKnowledgeBase(String id) {
        return knowledgeBases.stream().filter(kb -> kb.id().equals(id)).findFirst();
    }

    public KnowledgeBase createKnowledgeBase(Map<String, Object> body) {
        String name = Objects.toString(body.getOrDefault("name", "新知识库"));
        String category = Objects.toString(body.getOrDefault("category", "未分类"));
        String description = Objects.toString(body.getOrDefault("description", "用于沉淀企业业务知识。"));
        String id = name.toLowerCase().replaceAll("[^a-z0-9]+", "-");
        if (!StringUtils.hasText(id) || "-".equals(id)) {
            id = "kb-" + (knowledgeBases.size() + 1);
        }
        KnowledgeBase kb = new KnowledgeBase(id, name, "📚", category, description, 0, 0, null, "刚刚", "new");
        knowledgeBases.add(kb);
        return kb;
    }

    public List<DocumentItem> listDocuments(String kbId, String type, String status, String keyword) {
        return documents.stream()
                .filter(doc -> !StringUtils.hasText(kbId) || kbId.equals(doc.kbId()))
                .filter(doc -> !StringUtils.hasText(type) || "all".equals(type) || type.equals(doc.type()))
                .filter(doc -> !StringUtils.hasText(status) || "all".equals(status) || status.equals(doc.status()))
                .filter(doc -> !StringUtils.hasText(keyword) || doc.name().contains(keyword))
                .toList();
    }

    public DocumentItem createUploadDocument(Map<String, Object> body) {
        String kbId = Objects.toString(body.getOrDefault("kbId", "product"));
        String name = Objects.toString(body.getOrDefault("name", "新上传文档.pdf"));
        DocumentItem doc = new DocumentItem(
                documentId.incrementAndGet(),
                kbId,
                name,
                "PDF",
                "2.4MB",
                "当前用户",
                "queued",
                0,
                0,
                "刚刚",
                ""
        );
        documents.add(0, doc);
        return doc;
    }

    public DocumentItem createUrlDocument(Map<String, Object> body) {
        String kbId = Objects.toString(body.getOrDefault("kbId", "product"));
        String url = Objects.toString(body.getOrDefault("url", "https://help.example.com/article"));
        DocumentItem doc = new DocumentItem(
                documentId.incrementAndGet(),
                kbId,
                url,
                "URL",
                "-",
                "当前用户",
                "queued",
                0,
                0,
                "刚刚",
                ""
        );
        documents.add(0, doc);
        return doc;
    }

    public Optional<DocumentItem> retryDocument(Long id) {
        return replaceDocument(id, doc -> new DocumentItem(
                doc.id(),
                doc.kbId(),
                doc.name(),
                doc.type(),
                doc.size(),
                doc.uploader(),
                "parsing",
                35,
                doc.chunks(),
                "刚刚",
                ""
        ));
    }

    public Optional<DocumentItem> reindexDocument(Long id) {
        return replaceDocument(id, doc -> new DocumentItem(
                doc.id(),
                doc.kbId(),
                doc.name(),
                doc.type(),
                doc.size(),
                doc.uploader(),
                "indexing",
                68,
                doc.chunks(),
                "刚刚",
                ""
        ));
    }

    public List<IngestionStep> getIngestionSteps() {
        return ingestionSteps;
    }

    public List<DocumentChunk> listChunks(Long documentId) {
        return chunks.stream()
                .filter(chunk -> documentId == null || documentId.equals(chunk.documentId()))
                .toList();
    }

    public Optional<DocumentChunk> updateChunk(String id, Map<String, Object> body) {
        return replaceChunk(id, chunk -> new DocumentChunk(
                chunk.id(),
                chunk.documentId(),
                Objects.toString(body.getOrDefault("title", chunk.title())),
                chunk.page(),
                Objects.toString(body.getOrDefault("content", chunk.content())),
                chunk.enabled()
        ));
    }

    public Optional<DocumentChunk> setChunkEnabled(String id, boolean enabled) {
        return replaceChunk(id, chunk -> new DocumentChunk(
                chunk.id(),
                chunk.documentId(),
                chunk.title(),
                chunk.page(),
                chunk.content(),
                enabled
        ));
    }

    public List<ChatSession> getChatSessions() {
        return chatSessions;
    }

    public List<ChatMessage> getInitialMessages() {
        return initialMessages;
    }

    public List<Citation> getCitations() {
        return citations;
    }

    public List<QaLog> listQaLogs(String quality, String risk, String keyword) {
        return qaLogs.stream()
                .filter(log -> !StringUtils.hasText(quality) || "all".equals(quality) || quality.equals(log.answerQuality()))
                .filter(log -> !StringUtils.hasText(risk) || "all".equals(risk) || risk.equals(log.risk()))
                .filter(log -> !StringUtils.hasText(keyword)
                        || log.question().contains(keyword)
                        || log.user().contains(keyword)
                        || log.knowledgeBase().contains(keyword))
                .collect(Collectors.toList());
    }

    public QaLog createQaLog(Map<String, Object> body) {
        QaLog log = new QaLog(
                qaLogId.incrementAndGet(),
                Objects.toString(body.getOrDefault("question", "新的问答日志")),
                Objects.toString(body.getOrDefault("answerQuality", "unknown")),
                Objects.toString(body.getOrDefault("knowledgeBase", "产品手册库")),
                Objects.toString(body.getOrDefault("user", "当前用户")),
                Objects.toString(body.getOrDefault("role", "员工")),
                0,
                "0ms",
                "created",
                "刚刚",
                Objects.toString(body.getOrDefault("risk", "低"))
        );
        qaLogs.add(0, log);
        return log;
    }

    public List<QualityTask> listQualityTasks() {
        return qualityTasks;
    }

    public QualityTask createQualityTask(Map<String, Object> body) {
        QualityTask task = new QualityTask(
                "task-" + (qualityTasks.size() + 1),
                Objects.toString(body.getOrDefault("title", "知识库优化任务")),
                Objects.toString(body.getOrDefault("source", "低质量问答")),
                Objects.toString(body.getOrDefault("owner", "知识库管理员")),
                Objects.toString(body.getOrDefault("priority", "中")),
                "待处理"
        );
        qualityTasks.add(0, task);
        return task;
    }

    private void seedDashboard() {
        dashboardStats.addAll(List.of(
                new DashboardStat("知识库", "12", "+2 本月新增", "up"),
                new DashboardStat("文档总数", "1,284", "+48 本周", "up"),
                new DashboardStat("今日提问", "356", "较昨日 +12%", "up"),
                new DashboardStat("命中率", "87.5%", "较上周 +3.2%", "up"),
                new DashboardStat("低评分", "18", "待处理", "warn")
        ));
    }

    private Optional<DocumentItem> replaceDocument(Long id, java.util.function.Function<DocumentItem, DocumentItem> mapper) {
        for (int i = 0; i < documents.size(); i++) {
            DocumentItem current = documents.get(i);
            if (current.id().equals(id)) {
                DocumentItem updated = mapper.apply(current);
                documents.set(i, updated);
                return Optional.of(updated);
            }
        }
        return Optional.empty();
    }

    private Optional<DocumentChunk> replaceChunk(String id, java.util.function.Function<DocumentChunk, DocumentChunk> mapper) {
        for (int i = 0; i < chunks.size(); i++) {
            DocumentChunk current = chunks.get(i);
            if (current.id().equals(id)) {
                DocumentChunk updated = mapper.apply(current);
                chunks.set(i, updated);
                return Optional.of(updated);
            }
        }
        return Optional.empty();
    }

    private void seedKnowledgeBases() {
        knowledgeBases.addAll(List.of(
                new KnowledgeBase("product", "产品手册库", "📘", "售前支持", "产品功能、操作说明、版本变更和常见配置问题。", 128, 4892, 91, "10 分钟前", "normal"),
                new KnowledgeBase("service-sop", "售后 SOP 库", "📗", "售后服务", "退费、维修、客户投诉、异常升级等标准流程。", 45, 1203, 84, "2 小时前", "warning"),
                new KnowledgeBase("hr", "HR 制度库", "📕", "人事制度", "入离职、请假、报销、绩效和员工手册。", 67, 2456, 76, "昨天", "danger"),
                new KnowledgeBase("maintenance", "设备维修库", "📙", "制造运维", "设备手册、报警码、巡检记录和维修流程。", 23, 890, 93, "3 天前", "normal"),
                new KnowledgeBase("finance", "财务制度库", "📒", "财务", "费用报销、付款审批、发票和预算制度。", 12, 345, null, "刚刚", "new")
        ));
    }

    private void seedDocuments() {
        documents.addAll(new ArrayList<>(List.of(
                new DocumentItem(1L, "product", "产品功能手册.pdf", "PDF", "8.2MB", "张三", "ready", 100, 368, "今天 14:20", ""),
                new DocumentItem(2L, "product", "售后处理流程.docx", "Word", "2.1MB", "李四", "indexing", 72, 0, "今天 13:48", ""),
                new DocumentItem(3L, "product", "常见问题.md", "Markdown", "620KB", "王五", "ready", 100, 94, "昨天 18:12", ""),
                new DocumentItem(4L, "product", "官网帮助中心", "URL", "-", "张三", "failed", 0, 0, "昨天 16:03", "网页正文抓取失败，疑似需要登录或存在反爬限制。"),
                new DocumentItem(5L, "service-sop", "退费制度.pdf", "PDF", "1.4MB", "赵六", "queued", 0, 0, "刚刚", "")
        )));
    }

    private void seedChunks() {
        chunks.addAll(List.of(
                new DocumentChunk("001", 1L, "产品概述", 1, "KnowFlow Agent 是面向中小企业的私有化 AI 知识库平台，支持企业文档上传、智能问答、引用追溯和报告生成。", true),
                new DocumentChunk("002", 1L, "登录与权限", 2, "系统提供超级管理员、知识库管理员、业务主管和普通员工四类角色。不同角色可访问不同知识库和管理功能。", true),
                new DocumentChunk("003", 1L, "文档解析流程", 4, "文档上传后会依次进入排队中、解析中、分块中、索引中和已就绪状态。失败时支持查看原因并重试。", true),
                new DocumentChunk("004", 1L, "报告导出", 8, "系统支持将问答会话、客户问题汇总和 SOP 执行清单导出为 PDF，用于复盘、培训和管理汇报。", true)
        ));
    }

    private void seedRisks() {
        risks.addAll(List.of(
                new RiskItem("hr-low-hit", "高", "HR 制度库命中率偏低", "近 7 天 24 个问题未命中，集中在离职交接和试用期制度。", "处理", "/knowflow/admin/logs?quality=missed"),
                new RiskItem("service-low-score", "中", "售后 SOP 库低评分增加", "退货、换新和超期售后流程存在 12 条差评。", "查看", "/knowflow/admin/logs?quality=bad"),
                new RiskItem("crawl-failed", "中", "官网帮助中心抓取失败", "3 个网页入库任务失败，疑似需要登录或存在反爬限制。", "重试", "/knowflow/kb/product"),
                new RiskItem("finance-new", "低", "财务制度库待初始化", "12 篇文档已上传，等待建立索引和抽样质检。", "继续", "/knowflow/kb/finance")
        ));
        missedQuestions.addAll(List.of(
                new MissedQuestion("离职交接需要哪些签字？", "建议上传离职管理制度"),
                new MissedQuestion("客户退货处理时效？", "建议上传售后服务规范"),
                new MissedQuestion("加班餐补标准是多少？", "建议上传差旅报销制度")
        ));
        ingestionSteps.addAll(List.of(
                new IngestionStep("文件上传", "校验大小、格式和重复文件", "done", 100),
                new IngestionStep("文本解析", "提取标题、表格、章节层级和页码", "done", 100),
                new IngestionStep("智能切片", "按章节和 token 长度生成可检索分段", "done", 100),
                new IngestionStep("向量化索引", "写入 PgVector 并建立引用关系", "running", 68),
                new IngestionStep("抽样质检", "生成测试问题，验证召回和引用", "waiting", 0)
        ));
    }

    private void seedChat() {
        chatSessions.addAll(List.of(
                new ChatSession("refund", "退费流程", "10:32"),
                new ChatSession("alarm", "E03 报警", "09:48"),
                new ChatSession("contract", "合同审批", "昨天"),
                new ChatSession("onboard", "新员工入职", "周一")
        ));
        citations.addAll(List.of(
                new Citation(1, "售后处理流程.docx", "第 3 页 / 退费审批", "高", "客户提交退费申请后，客服需先核实订单状态和服务交付情况。符合条件的退费申请应提交主管审批。", 1L, 0.91),
                new Citation(2, "退费制度.pdf", "第 8 页 / 时效要求", "中", "普通退费工单应在 2 个工作日内完成初审；涉及合同争议时需升级给法务或业务负责人。", 2L, 0.86)
        ));
        initialMessages.addAll(List.of(
                new ChatMessage(1L, "user", "客户申请退费怎么处理？", "10:32", List.of()),
                new ChatMessage(2L, "assistant", "根据售后 SOP，退费流程建议按以下步骤处理：\n\n1. 核实订单状态、付款记录和服务交付情况。\n2. 判断是否符合退费条件，包括退费期限、服务状态和合同约定。\n3. 符合条件时提交主管审批；涉及争议时升级给业务负责人。\n4. 审批通过后同步财务处理，并在工单中记录处理结果。", "10:33", List.of(1, 2))
        ));
    }

    private void seedLogsAndTasks() {
        qaLogs.addAll(List.of(
                new QaLog(1001L, "客户申请退费怎么处理？", "有用", "售后 SOP 库", "陈晓", "客服", 2, "2.1s", "resolved", "今天 10:33", "低"),
                new QaLog(1002L, "离职交接需要哪些签字？", "未命中", "HR 制度库", "林敏", "HRBP", 0, "1.6s", "missed", "今天 09:52", "中"),
                new QaLog(1003L, "E03 报警应该按什么步骤处理？", "有用", "设备维修库", "周强", "设备工程师", 3, "2.8s", "resolved", "昨天 16:18", "低"),
                new QaLog(1004L, "客户退货处理时效多久？", "无用", "售后 SOP 库", "吴越", "客服", 1, "2.4s", "flagged", "昨天 14:06", "高")
        ));
        qualityTasks.addAll(List.of(
                new QualityTask("task-001", "补充离职交接制度", "离职交接需要哪些签字？", "HR 管理员", "高", "待处理"),
                new QualityTask("task-002", "复核超期退货引用", "客户退货处理时效多久？", "客服主管", "中", "已分派")
        ));
    }
}
