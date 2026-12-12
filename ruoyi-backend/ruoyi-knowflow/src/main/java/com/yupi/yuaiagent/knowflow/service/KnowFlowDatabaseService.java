package com.yupi.yuaiagent.knowflow.service;

import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.DashboardOverview;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.DashboardStat;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.ChatMessage;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.ChatSession;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.Citation;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.DocumentChunk;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.DocumentItem;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.IngestionStep;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.KnowledgeChatResponse;
import com.yupi.yuaiagent.knowflow.model.KnowFlowModels.KnowledgeBase;
import com.yupi.yuaiagent.constant.FileConstant;
import cn.knowflow.vendor.springai.chat.client.ChatClient;
import cn.knowflow.vendor.springai.chat.model.ChatModel;
import cn.knowflow.vendor.springai.document.Document;
import cn.knowflow.vendor.springai.vectorstore.SearchRequest;
import cn.knowflow.vendor.springai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * KnowFlow database-backed service.
 *
 * The current frontend still consumes the Phase 1 response shape, so this class
 * keeps the existing DTO records and swaps the core knowledge-base/document
 * data source from memory to PostgreSQL.
 */
@Service
@Primary
public class KnowFlowDatabaseService extends KnowFlowMockDataService {

    private final JdbcTemplate jdbcTemplate;
    private final ChatClient chatClient;
    @Autowired(required = false)
    private VectorStore vectorStore;

    private final RowMapper<KnowledgeBase> knowledgeBaseRowMapper = (rs, rowNum) -> new KnowledgeBase(
            rs.getString("id"),
            rs.getString("name"),
            rs.getString("icon"),
            rs.getString("category"),
            rs.getString("description"),
            rs.getInt("document_count"),
            rs.getInt("chunk_count"),
            toNullableInt(rs.getBigDecimal("hit_rate")),
            formatTime(rs.getTimestamp("updated_at")),
            rs.getString("status")
    );

    private final RowMapper<DocumentItem> documentRowMapper = (rs, rowNum) -> new DocumentItem(
            rs.getLong("id"),
            rs.getString("kb_id"),
            rs.getString("name"),
            resolveDocumentType(rs.getString("source_type"), rs.getString("file_ext")),
            formatSize(rs.getLong("file_size")),
            Objects.toString(rs.getString("uploader"), "系统"),
            rs.getString("status"),
            rs.getInt("progress"),
            rs.getInt("chunk_count"),
            formatTime(rs.getTimestamp("updated_at")),
            Objects.toString(rs.getString("error_message"), "")
    );

    private final RowMapper<DocumentChunk> chunkRowMapper = (rs, rowNum) -> new DocumentChunk(
            String.valueOf(rs.getLong("id")),
            rs.getLong("document_id"),
            rs.getString("title"),
            (Integer) rs.getObject("page_no"),
            rs.getString("content"),
            rs.getBoolean("enabled")
    );

    private final RowMapper<ChatSession> chatSessionRowMapper = (rs, rowNum) -> new ChatSession(
            String.valueOf(rs.getLong("id")),
            rs.getString("title"),
            formatTime(rs.getTimestamp("updated_at"))
    );

    private final RowMapper<ChatMessage> chatMessageRowMapper = (rs, rowNum) -> new ChatMessage(
            rs.getLong("id"),
            rs.getString("role"),
            rs.getString("content"),
            formatTime(rs.getTimestamp("created_at")),
            List.of()
    );

    private final RowMapper<Citation> citationRowMapper = (rs, rowNum) -> new Citation(
            rs.getInt("display_id"),
            rs.getString("document_name"),
            rs.getString("location"),
            rs.getString("confidence"),
            rs.getString("snippet"),
            rs.getObject("chunk_id") == null ? null : rs.getLong("chunk_id"),
            rs.getObject("score") == null ? null : rs.getBigDecimal("score").doubleValue()
    );

    public KnowFlowDatabaseService(@org.springframework.beans.factory.annotation.Qualifier("knowflowKnowledgeJdbcTemplate") JdbcTemplate jdbcTemplate, ChatModel dashscopeChatModel) {
        this.jdbcTemplate = jdbcTemplate;
        this.chatClient = ChatClient.builder(dashscopeChatModel)
                .defaultSystem("""
                        你是 KnowFlow Agent，一个企业私有知识库问答助手。
                        只基于用户指定知识库中检索到的资料回答，不确定时明确说明未找到可靠依据。
                        回答要简洁、可执行，并在相关句子后标注引用编号，例如 [1]、[2]。
                        不要编造制度、价格、流程或权限信息。
                        """)
                .build();
    }

    @Override
    public DashboardOverview getDashboardOverview() {
        return new DashboardOverview(
                getDashboardStats(),
                listKnowledgeBases(null, null),
                listDocuments(null, null, null, null).stream().limit(5).toList(),
                getRisks(),
                getMissedQuestions()
        );
    }

    @Override
    public List<DashboardStat> getDashboardStats() {
        int kbCount = queryInt("select count(*) from kf_knowledge_base where deleted = false");
        int docCount = queryInt("select count(*) from kf_document where deleted = false");
        int todayQuestions = queryInt("""
                select count(*)
                from kf_qa_log
                where created_at >= date_trunc('day', now())
                """);
        Integer avgHitRate = jdbcTemplate.queryForObject("""
                select round(avg(hit_rate))::int
                from kf_knowledge_base
                where deleted = false
                  and hit_rate is not null
                """, Integer.class);
        int lowScores = queryInt("""
                select count(*)
                from kf_qa_log
                where answer_quality in ('useless', 'missed')
                """);

        return List.of(
                new DashboardStat("知识库", String.valueOf(kbCount), "已接入数据库", "up"),
                new DashboardStat("文档总数", String.valueOf(docCount), "来自 kf_document", "up"),
                new DashboardStat("今日提问", String.valueOf(todayQuestions), "来自问答日志", "up"),
                new DashboardStat("命中率", avgHitRate == null ? "--" : avgHitRate + "%", "知识库平均值", "up"),
                new DashboardStat("低评分", String.valueOf(lowScores), "待处理", "warn")
        );
    }

    @Override
    public List<KnowledgeBase> listKnowledgeBases(String keyword, String category) {
        String normalizedKeyword = normalizeLike(keyword);
        String normalizedCategory = StringUtils.hasText(category) && !"all".equals(category) ? category : null;
        StringBuilder sql = new StringBuilder("""
                select kb.id,
                       kb.name,
                       kb.icon,
                       kb.category,
                       kb.description,
                       coalesce(doc_stats.document_count, 0) as document_count,
                       coalesce(doc_stats.chunk_count, 0) as chunk_count,
                       kb.hit_rate,
                       kb.updated_at,
                       kb.status
                from kf_knowledge_base kb
                left join (
                    select d.kb_id,
                           count(distinct d.id) as document_count,
                           count(c.id) as chunk_count
                    from kf_document d
                    left join kf_document_chunk c on c.document_id = d.id
                    where d.deleted = false
                    group by d.kb_id
                ) doc_stats on doc_stats.kb_id = kb.id
                where kb.deleted = false
                """);
        List<Object> params = new java.util.ArrayList<>();
        if (normalizedCategory != null) {
            sql.append(" and kb.category = ?");
            params.add(normalizedCategory);
        }
        if (normalizedKeyword != null) {
            sql.append(" and (kb.name like ? or kb.description like ? or kb.category like ?)");
            params.add(normalizedKeyword);
            params.add(normalizedKeyword);
            params.add(normalizedKeyword);
        }
        sql.append(" order by kb.sort_order, kb.created_at");
        return jdbcTemplate.query(sql.toString(), knowledgeBaseRowMapper, params.toArray());
    }

    @Override
    public Optional<KnowledgeBase> getKnowledgeBase(String id) {
        List<KnowledgeBase> result = jdbcTemplate.query("""
                select kb.id,
                       kb.name,
                       kb.icon,
                       kb.category,
                       kb.description,
                       coalesce(doc_stats.document_count, 0) as document_count,
                       coalesce(doc_stats.chunk_count, 0) as chunk_count,
                       kb.hit_rate,
                       kb.updated_at,
                       kb.status
                from kf_knowledge_base kb
                left join (
                    select d.kb_id,
                           count(distinct d.id) as document_count,
                           count(c.id) as chunk_count
                    from kf_document d
                    left join kf_document_chunk c on c.document_id = d.id
                    where d.deleted = false
                    group by d.kb_id
                ) doc_stats on doc_stats.kb_id = kb.id
                where kb.id = ?
                  and kb.deleted = false
                """, knowledgeBaseRowMapper, id);
        return result.stream().findFirst();
    }

    @Override
    public KnowledgeBase createKnowledgeBase(Map<String, Object> body) {
        String name = Objects.toString(body.getOrDefault("name", "新知识库")).trim();
        String category = Objects.toString(body.getOrDefault("category", "未分类")).trim();
        String description = Objects.toString(body.getOrDefault("description", "用于沉淀企业业务知识。")).trim();
        String id = buildKnowledgeBaseId(name);

        jdbcTemplate.update("""
                insert into kf_knowledge_base (id, name, icon, category, description, status, sort_order)
                values (?, ?, ?, ?, ?, 'new', ?)
                """, id, name, "📒", category, description, nextKnowledgeBaseSortOrder());

        return getKnowledgeBase(id).orElseThrow();
    }

    @Override
    public List<DocumentItem> listDocuments(String kbId, String type, String status, String keyword) {
        String normalizedKbId = StringUtils.hasText(kbId) ? kbId : null;
        String normalizedType = StringUtils.hasText(type) && !"all".equals(type) ? type : null;
        String normalizedStatus = StringUtils.hasText(status) && !"all".equals(status) ? status : null;
        String normalizedKeyword = normalizeLike(keyword);

        StringBuilder sql = new StringBuilder("""
                select d.id,
                       d.kb_id,
                       d.name,
                       d.file_ext,
                       d.file_size,
                       d.source_type,
                       d.status,
                       d.progress,
                       d.chunk_count,
                       d.error_message,
                       d.updated_at,
                       coalesce(u.display_name, '系统') as uploader
                from kf_document d
                left join kf_user u on u.id = d.uploader_user_id
                where d.deleted = false
                """);
        List<Object> params = new java.util.ArrayList<>();
        if (normalizedKbId != null) {
            sql.append(" and d.kb_id = ?");
            params.add(normalizedKbId);
        }
        if (normalizedStatus != null) {
            sql.append(" and d.status = ?");
            params.add(normalizedStatus);
        }
        if (normalizedType != null) {
            sql.append("""
                     and (upper(coalesce(d.file_ext, d.source_type)) = upper(?)
                       or (? = 'URL' and d.source_type = 'url')
                       or (? = 'Markdown' and lower(d.file_ext) = 'md')
                       or (? = 'Word' and lower(d.file_ext) in ('doc', 'docx')))
                    """);
            params.add(normalizedType);
            params.add(normalizedType);
            params.add(normalizedType);
            params.add(normalizedType);
        }
        if (normalizedKeyword != null) {
            sql.append(" and d.name like ?");
            params.add(normalizedKeyword);
        }
        sql.append(" order by d.updated_at desc, d.id desc");
        return jdbcTemplate.query(sql.toString(), documentRowMapper, params.toArray());
    }

    @Override
    public DocumentItem createUploadDocument(Map<String, Object> body) {
        String kbId = Objects.toString(body.getOrDefault("kbId", "product")).trim();
        String name = Objects.toString(body.getOrDefault("name", "新上传文档.pdf")).trim();
        String ext = extractExtension(name);
        long fileSize = toLong(body.get("fileSize"), 0L);
        Long id = insertDocument(kbId, name, ext, fileSize, "file", null);
        incrementKnowledgeBaseDocumentCount(kbId);
        return getDocument(id).orElseThrow();
    }

    @Transactional
    public DocumentItem uploadDocumentFile(String kbId, MultipartFile file) {
        if (!StringUtils.hasText(kbId)) {
            throw new IllegalArgumentException("知识库 ID 不能为空");
        }
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
        if (!FileConstant.isFileSizeAllowed(file.getSize())) {
            throw new IllegalArgumentException("文件大小必须在 10MB 以内");
        }

        String originalFilename = sanitizeFilename(file.getOriginalFilename());
        String ext = extractExtension(originalFilename);
        byte[] bytes = readFileBytes(file);
        String sha256 = sha256Hex(bytes);
        Path savedPath = saveUploadFile(kbId, originalFilename, bytes);

        Long documentId = insertDocumentRecord(
                kbId,
                originalFilename,
                originalFilename,
                ext,
                file.getSize(),
                "file",
                null,
                savedPath.toString(),
                sha256,
                "parsing",
                30,
                null
        );
        incrementKnowledgeBaseDocumentCount(kbId);

        if (!isPlainTextDocument(ext)) {
            markDocumentFailed(documentId, "当前阶段仅支持 Markdown 和 TXT 文档解析，PDF/Word 会在下一阶段接入。");
            return getDocument(documentId).orElseThrow();
        }

        String content = new String(bytes, StandardCharsets.UTF_8);
        List<ChunkDraft> chunkDrafts = splitIntoChunks(content);
        if (chunkDrafts.isEmpty()) {
            markDocumentFailed(documentId, "文档没有可解析的文本内容。");
            return getDocument(documentId).orElseThrow();
        }

        markDocumentIndexing(documentId);
        List<StoredChunk> storedChunks = insertChunks(kbId, documentId, chunkDrafts);
        try {
            indexChunks(kbId, documentId, originalFilename, storedChunks);
        } catch (RuntimeException e) {
            markDocumentFailed(documentId, "Vector indexing failed: " + safeErrorMessage(e));
            return getDocument(documentId).orElseThrow();
        }
        markDocumentReady(documentId, chunkDrafts.size());
        incrementKnowledgeBaseChunkCount(kbId, chunkDrafts.size());
        return getDocument(documentId).orElseThrow();
    }

    @Override
    public DocumentItem createUrlDocument(Map<String, Object> body) {
        String kbId = Objects.toString(body.getOrDefault("kbId", "product")).trim();
        String url = Objects.toString(body.getOrDefault("url", "https://help.example.com/article")).trim();
        String name = Objects.toString(body.getOrDefault("name", url)).trim();
        Long id = insertDocument(kbId, name, null, 0L, "url", url);
        incrementKnowledgeBaseDocumentCount(kbId);
        return getDocument(id).orElseThrow();
    }

    @Override
    public Optional<DocumentItem> retryDocument(Long id) {
        jdbcTemplate.update("""
                update kf_document
                set status = 'parsing',
                    progress = 35,
                    error_message = null,
                    updated_at = now()
                where id = ?
                  and deleted = false
                """, id);
        return getDocument(id);
    }

    @Override
    public Optional<DocumentItem> reindexDocument(Long id) {
        jdbcTemplate.update("""
                update kf_document
                set status = 'indexing',
                    progress = 68,
                    error_message = null,
                    updated_at = now()
                where id = ?
                  and deleted = false
                """, id);
        return getDocument(id);
    }

    @Override
    public List<IngestionStep> getIngestionSteps() {
        return getIngestionSteps(null, null);
    }

    public List<IngestionStep> getIngestionSteps(String kbId, Long documentId) {
        Optional<DocumentIngestionState> state = findDocumentIngestionState(kbId, documentId);
        if (state.isEmpty()) {
            return idleIngestionSteps();
        }
        return buildIngestionSteps(state.get());
    }

    @Override
    public List<DocumentChunk> listChunks(Long documentId) {
        if (documentId == null) {
            return jdbcTemplate.query("""
                    select id, document_id, title, page_no, content, enabled
                    from kf_document_chunk
                    order by document_id, chunk_index
                    """, chunkRowMapper);
        }
        return jdbcTemplate.query("""
                select id, document_id, title, page_no, content, enabled
                from kf_document_chunk
                where document_id = ?
                order by document_id, chunk_index
                """, chunkRowMapper, documentId);
    }

    @Override
    public List<ChatSession> getChatSessions() {
        return getChatSessions(null);
    }

    public List<ChatSession> getChatSessions(String kbId) {
        StringBuilder sql = new StringBuilder("""
                select id, title, updated_at
                from kf_chat_session
                where deleted = false
                """);
        List<Object> params = new ArrayList<>();
        if (StringUtils.hasText(kbId)) {
            sql.append(" and kb_id = ?");
            params.add(kbId);
        }
        sql.append(" order by updated_at desc, id desc limit 50");
        return jdbcTemplate.query(sql.toString(), chatSessionRowMapper, params.toArray());
    }

    @Override
    public List<ChatMessage> getInitialMessages() {
        return List.of();
    }

    public List<ChatMessage> getChatMessages(Long sessionId) {
        if (sessionId == null) {
            return List.of();
        }
        return jdbcTemplate.query("""
                select id, role, content, created_at
                from kf_chat_message
                where session_id = ?
                order by created_at, id
                """, chatMessageRowMapper, sessionId);
    }

    @Override
    public List<Citation> getCitations() {
        return List.of();
    }

    public List<Citation> getCitations(Long qaLogId, Long sessionId) {
        Long resolvedQaLogId = qaLogId;
        if (resolvedQaLogId == null && sessionId != null) {
            List<Long> qaLogIds = jdbcTemplate.query("""
                    select id
                    from kf_qa_log
                    where session_id = ?
                    order by created_at desc, id desc
                    limit 1
                    """, (rs, rowNum) -> rs.getLong("id"), sessionId);
            resolvedQaLogId = qaLogIds.stream().findFirst().orElse(null);
        }
        if (resolvedQaLogId == null) {
            return List.of();
        }
        return jdbcTemplate.query("""
                select sort_order + 1 as display_id,
                       document_name,
                       location,
                       confidence,
                       snippet,
                       chunk_id,
                       score
                from kf_qa_citation
                where qa_log_id = ?
                order by sort_order, id
                """, citationRowMapper, resolvedQaLogId);
    }

    @Transactional
    public KnowledgeChatResponse askKnowledgeBase(Map<String, Object> body) {
        String question = Objects.toString(body.getOrDefault("question", "")).trim();
        if (!StringUtils.hasText(question)) {
            throw new IllegalArgumentException("question 不能为空");
        }
        String kbId = Objects.toString(body.getOrDefault("kbId", "product")).trim();
        int topK = Math.max(1, Math.min(8, (int) toLong(body.get("topK"), 5L)));
        long startAt = System.currentTimeMillis();

        SearchRequest searchRequest = SearchRequest.builder()
                .query(question)
                .topK(topK)
                .similarityThreshold(0.2)
                .filterExpression("source == 'knowflow' && kb_id == '" + escapeFilterValue(kbId) + "'")
                .build();
        List<Document> retrievedDocuments = getVectorStore().similaritySearch(searchRequest);
        List<Citation> citations = buildCitations(retrievedDocuments);

        String answer;
        if (retrievedDocuments.isEmpty()) {
            answer = "当前知识库中没有检索到足够可靠的资料，我不能编造答案。建议补充相关制度、SOP 或产品文档后再提问。";
        } else {
            answer = chatClient.prompt()
                    .user(buildRagPrompt(question, citations, retrievedDocuments))
                    .call()
                    .content();
        }

        Long sessionId = parseLong(Objects.toString(body.get("sessionId"), ""));
        if (sessionId == null) {
            sessionId = createChatSession(kbId, question);
        }
        insertChatMessage(sessionId, "user", question);
        insertChatMessage(sessionId, "assistant", answer);

        int latencyMs = Math.toIntExact(Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - startAt));
        Long qaLogId = insertQaLog(sessionId, kbId, question, answer, citations.size(), latencyMs);
        insertQaCitations(qaLogId, citations);

        return new KnowledgeChatResponse(answer, citations, sessionId, qaLogId, retrievedDocuments.size());
    }

    @Override
    public Optional<DocumentChunk> updateChunk(String id, Map<String, Object> body) {
        Long chunkId = parseLong(id);
        if (chunkId == null) {
            return Optional.empty();
        }
        jdbcTemplate.update("""
                update kf_document_chunk
                set title = ?,
                    content = ?,
                    updated_at = now()
                where id = ?
                """,
                Objects.toString(body.getOrDefault("title", "")),
                Objects.toString(body.getOrDefault("content", "")),
                chunkId
        );
        return getChunk(chunkId);
    }

    @Override
    public Optional<DocumentChunk> setChunkEnabled(String id, boolean enabled) {
        Long chunkId = parseLong(id);
        if (chunkId == null) {
            return Optional.empty();
        }
        jdbcTemplate.update("""
                update kf_document_chunk
                set enabled = ?,
                    updated_at = now()
                where id = ?
                """, enabled, chunkId);
        return getChunk(chunkId);
    }

    private List<Citation> buildCitations(List<Document> documents) {
        List<Citation> citations = new ArrayList<>();
        for (int i = 0; i < documents.size(); i++) {
            Document document = documents.get(i);
            Map<String, Object> metadata = document.getMetadata();
            Long chunkId = toLongMetadata(metadata.get("chunk_id"));
            String documentName = Objects.toString(metadata.getOrDefault("document_name", "未知文档"));
            String title = Objects.toString(metadata.getOrDefault("title", "分段 " + (i + 1)));
            Double score = document.getScore();
            citations.add(new Citation(
                    i + 1,
                    documentName,
                    title,
                    resolveConfidence(score),
                    truncateText(document.getText(), 240),
                    chunkId,
                    score
            ));
        }
        return citations;
    }

    private String buildRagPrompt(String question, List<Citation> citations, List<Document> documents) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("请基于以下资料回答问题。若资料不足，请说明未找到可靠依据。\n\n");
        prompt.append("问题：").append(question).append("\n\n");
        prompt.append("资料：\n");
        for (int i = 0; i < documents.size(); i++) {
            Citation citation = citations.get(i);
            prompt.append("[").append(citation.id()).append("] ")
                    .append(citation.document()).append(" / ")
                    .append(citation.location()).append("\n")
                    .append(documents.get(i).getText())
                    .append("\n\n");
        }
        prompt.append("回答要求：使用中文，先给结论，再给步骤或要点；涉及资料内容时标注引用编号。");
        return prompt.toString();
    }

    private Long createChatSession(String kbId, String question) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    insert into kf_chat_session (kb_id, title, updated_at)
                    values (?, ?, now())
                    """, new String[]{"id"});
            ps.setString(1, kbId);
            ps.setString(2, truncateText(question, 120));
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Create chat session failed: generated id is empty");
        }
        return key.longValue();
    }

    private void insertChatMessage(Long sessionId, String role, String content) {
        jdbcTemplate.update("""
                insert into kf_chat_message (session_id, role, content)
                values (?, ?, ?)
                """, sessionId, role, content);
        jdbcTemplate.update("""
                update kf_chat_session
                set updated_at = now()
                where id = ?
                """, sessionId);
    }

    private Long insertQaLog(Long sessionId, String kbId, String question, String answer, int citationCount, int latencyMs) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    insert into kf_qa_log (
                      session_id, kb_id, question, answer, answer_quality, risk_level,
                      citation_count, latency_ms, updated_at
                    )
                    values (?, ?, ?, ?, 'unknown', 'low', ?, ?, now())
                    """, new String[]{"id"});
            ps.setLong(1, sessionId);
            ps.setString(2, kbId);
            ps.setString(3, question);
            ps.setString(4, answer);
            ps.setInt(5, citationCount);
            ps.setInt(6, latencyMs);
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Create QA log failed: generated id is empty");
        }
        return key.longValue();
    }

    private void insertQaCitations(Long qaLogId, List<Citation> citations) {
        for (int i = 0; i < citations.size(); i++) {
            Citation citation = citations.get(i);
            Long documentId = findDocumentIdByChunkId(citation.chunkId()).orElse(null);
            String vectorDocId = findVectorDocIdByChunkId(citation.chunkId()).orElse(null);
            jdbcTemplate.update("""
                    insert into kf_qa_citation (
                      qa_log_id, document_id, chunk_id, vector_doc_id, document_name,
                      location, snippet, score, confidence, sort_order
                    )
                    values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    qaLogId,
                    documentId,
                    citation.chunkId(),
                    vectorDocId,
                    citation.document(),
                    citation.location(),
                    citation.snippet(),
                    citation.score(),
                    citation.confidence(),
                    i
            );
        }
    }

    private Optional<Long> findDocumentIdByChunkId(Long chunkId) {
        if (chunkId == null) {
            return Optional.empty();
        }
        List<Long> ids = jdbcTemplate.queryForList(
                "select document_id from kf_document_chunk where id = ?",
                Long.class,
                chunkId
        );
        return ids.stream().filter(Objects::nonNull).findFirst();
    }

    private Optional<String> findVectorDocIdByChunkId(Long chunkId) {
        if (chunkId == null) {
            return Optional.empty();
        }
        List<String> ids = jdbcTemplate.queryForList(
                "select vector_doc_id from kf_document_chunk where id = ?",
                String.class,
                chunkId
        );
        return ids.stream().filter(Objects::nonNull).findFirst();
    }

    private Optional<DocumentIngestionState> findDocumentIngestionState(String kbId, Long documentId) {
        StringBuilder sql = new StringBuilder("""
                select d.id,
                       d.name,
                       d.status,
                       d.progress,
                       d.chunk_count,
                       d.error_message,
                       count(c.id) as stored_chunks,
                       count(c.vector_doc_id) as vectorized_chunks
                from kf_document d
                left join kf_document_chunk c on c.document_id = d.id
                where d.deleted = false
                """);
        List<Object> params = new ArrayList<>();
        if (documentId != null) {
            sql.append(" and d.id = ?");
            params.add(documentId);
        }
        if (StringUtils.hasText(kbId)) {
            sql.append(" and d.kb_id = ? ");
            params.add(kbId);
        }
        sql.append("""
                group by d.id, d.name, d.status, d.progress, d.chunk_count, d.error_message, d.updated_at
                order by d.updated_at desc, d.id desc
                limit 1
                """);
        List<DocumentIngestionState> states = jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new DocumentIngestionState(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("status"),
                rs.getInt("progress"),
                rs.getInt("chunk_count"),
                rs.getInt("stored_chunks"),
                rs.getInt("vectorized_chunks"),
                rs.getString("error_message")
        ), params.toArray());
        return states.stream().findFirst();
    }

    private List<IngestionStep> idleIngestionSteps() {
        return List.of(
                new IngestionStep("文件上传", "等待选择文件并完成格式、大小校验", "waiting", 0),
                new IngestionStep("文本解析", "提取正文、标题和结构信息", "waiting", 0),
                new IngestionStep("智能切片", "按标题和长度生成可检索分段", "waiting", 0),
                new IngestionStep("向量化索引", "写入 PgVector 并建立引用关系", "waiting", 0),
                new IngestionStep("抽样质检", "生成测试问题，验证召回和引用", "waiting", 0)
        );
    }

    private List<IngestionStep> buildIngestionSteps(DocumentIngestionState state) {
        boolean failed = "failed".equals(state.status());
        boolean hasChunks = state.storedChunks() > 0 || state.chunkCount() > 0;
        boolean vectorized = state.vectorizedChunks() > 0
                && state.vectorizedChunks() >= Math.max(1, state.storedChunks());
        boolean ready = "ready".equals(state.status());

        return List.of(
                new IngestionStep(
                        "文件上传",
                        "已保存《" + state.name() + "》并记录文件指纹",
                        failed ? "done" : "done",
                        100
                ),
                new IngestionStep(
                        "文本解析",
                        failed && !hasChunks ? Objects.toString(state.errorMessage(), "解析失败") : "提取正文、标题和章节结构",
                        failed && !hasChunks ? "failed" : "done",
                        failed && !hasChunks ? Math.max(30, state.progress()) : 100
                ),
                new IngestionStep(
                        "智能切片",
                        hasChunks ? "生成 " + Math.max(state.storedChunks(), state.chunkCount()) + " 个可检索分段" : "等待解析结果生成分段",
                        failed && !hasChunks ? "waiting" : hasChunks ? "done" : stepStatus(state.status(), "parsing"),
                        hasChunks ? 100 : Math.min(60, Math.max(0, state.progress()))
                ),
                new IngestionStep(
                        "向量化索引",
                        vectorized ? "已写入 " + state.vectorizedChunks() + " 条向量并回填引用关系" : "写入 PgVector 并建立引用关系",
                        failed && hasChunks && !vectorized ? "failed" : vectorized ? "done" : stepStatus(state.status(), "indexing"),
                        vectorized ? 100 : Math.min(90, Math.max(0, state.progress()))
                ),
                new IngestionStep(
                        "抽样质检",
                        ready ? "基础入库完成，自动质检将在下一阶段接入" : "等待索引完成后执行",
                        ready ? "waiting" : "waiting",
                        ready ? 0 : 0
                )
        );
    }

    private static String stepStatus(String documentStatus, String activeStatus) {
        if (activeStatus.equals(documentStatus)) {
            return "running";
        }
        if ("queued".equals(documentStatus)) {
            return "waiting";
        }
        return "waiting";
    }

    private Optional<DocumentItem> getDocument(Long id) {
        List<DocumentItem> result = jdbcTemplate.query("""
                select d.id,
                       d.kb_id,
                       d.name,
                       d.file_ext,
                       d.file_size,
                       d.source_type,
                       d.status,
                       d.progress,
                       d.chunk_count,
                       d.error_message,
                       d.updated_at,
                       coalesce(u.display_name, '系统') as uploader
                from kf_document d
                left join kf_user u on u.id = d.uploader_user_id
                where d.id = ?
                  and d.deleted = false
                """, documentRowMapper, id);
        return result.stream().findFirst();
    }

    private Optional<DocumentChunk> getChunk(Long id) {
        List<DocumentChunk> result = jdbcTemplate.query("""
                select id, document_id, title, page_no, content, enabled
                from kf_document_chunk
                where id = ?
                """, chunkRowMapper, id);
        return result.stream().findFirst();
    }

    private Long insertDocument(String kbId, String name, String ext, long fileSize, String sourceType, String sourceUrl) {
        return insertDocumentRecord(
                kbId,
                name,
                sourceType.equals("file") ? name : null,
                ext,
                fileSize,
                sourceType,
                sourceUrl,
                null,
                null,
                "queued",
                0,
                null
        );
    }

    private Long insertDocumentRecord(
            String kbId,
            String name,
            String originalFilename,
            String ext,
            long fileSize,
            String sourceType,
            String sourceUrl,
            String storagePath,
            String sha256,
            String status,
            int progress,
            String errorMessage) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement("""
                    insert into kf_document (
                      kb_id, name, original_filename, file_ext, file_size, source_type, source_url,
                      storage_path, content_sha256, status, progress, chunk_count, error_message, updated_at
                    )
                    values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, now())
                    """, new String[]{"id"});
            ps.setString(1, kbId);
            ps.setString(2, name);
            ps.setString(3, originalFilename);
            ps.setString(4, ext);
            ps.setLong(5, fileSize);
            ps.setString(6, sourceType);
            ps.setString(7, sourceUrl);
            ps.setString(8, storagePath);
            ps.setString(9, sha256);
            ps.setString(10, status);
            ps.setInt(11, progress);
            ps.setString(12, errorMessage);
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("创建文档记录失败，未返回主键");
        }
        return key.longValue();
    }

    private List<StoredChunk> insertChunks(String kbId, Long documentId, List<ChunkDraft> chunks) {
        List<StoredChunk> storedChunks = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            ChunkDraft chunk = chunks.get(i);
            int chunkIndex = i;
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement("""
                        insert into kf_document_chunk (
                          kb_id, document_id, chunk_index, page_no, title, content, token_count
                        )
                        values (?, ?, ?, ?, ?, ?, ?)
                        """, new String[]{"id"});
                ps.setString(1, kbId);
                ps.setLong(2, documentId);
                ps.setInt(3, chunkIndex);
                ps.setObject(4, null);
                ps.setString(5, chunk.title());
                ps.setString(6, chunk.content());
                ps.setInt(7, Math.max(1, chunk.content().length() / 2));
                return ps;
            }, keyHolder);
            Number key = keyHolder.getKey();
            if (key == null) {
                throw new IllegalStateException("Create document chunk failed: generated id is empty");
            }
            storedChunks.add(new StoredChunk(key.longValue(), chunkIndex, chunk.title(), chunk.content()));
        }
        return storedChunks;
    }

    private void indexChunks(String kbId, Long documentId, String documentName, List<StoredChunk> chunks) {
        if (chunks.isEmpty()) {
            return;
        }

        List<IndexedVectorDocument> indexedDocuments = chunks.stream()
                .map(chunk -> {
                    String vectorDocId = UUID.randomUUID().toString();
                    Map<String, Object> metadata = new HashMap<>();
                    metadata.put("source", "knowflow");
                    metadata.put("kb_id", kbId);
                    metadata.put("document_id", documentId);
                    metadata.put("document_name", documentName);
                    metadata.put("chunk_id", chunk.id());
                    metadata.put("chunk_index", chunk.index());
                    metadata.put("title", chunk.title());

                    Document document = Document.builder()
                            .id(vectorDocId)
                            .text(chunk.content())
                            .metadata(metadata)
                            .build();
                    return new IndexedVectorDocument(vectorDocId, chunk.id(), document);
                })
                .toList();

        getVectorStore().add(indexedDocuments.stream()
                .map(IndexedVectorDocument::document)
                .toList());

        for (IndexedVectorDocument indexedDocument : indexedDocuments) {
            jdbcTemplate.update("""
                    update kf_document_chunk
                    set vector_doc_id = ?,
                        metadata = metadata || jsonb_build_object('vector_doc_id', ?),
                        updated_at = now()
                    where id = ?
                    """,
                    indexedDocument.vectorDocId(),
                    indexedDocument.vectorDocId(),
                    indexedDocument.chunkId()
            );
        }
    }

    private void markDocumentIndexing(Long documentId) {
        jdbcTemplate.update("""
                update kf_document
                set status = 'indexing',
                    progress = 70,
                    error_message = null,
                    updated_at = now()
                where id = ?
                """, documentId);
    }

    private void markDocumentReady(Long documentId, int chunkCount) {
        jdbcTemplate.update("""
                update kf_document
                set status = 'ready',
                    progress = 100,
                    chunk_count = ?,
                    parsed_at = now(),
                    updated_at = now(),
                    error_message = null
                where id = ?
                """, chunkCount, documentId);
    }

    private void markDocumentFailed(Long documentId, String errorMessage) {
        jdbcTemplate.update("""
                update kf_document
                set status = 'failed',
                    progress = 0,
                    error_message = ?,
                    updated_at = now()
                where id = ?
                """, errorMessage, documentId);
    }

    private void incrementKnowledgeBaseDocumentCount(String kbId) {
        jdbcTemplate.update("""
                update kf_knowledge_base
                set document_count = document_count + 1,
                    updated_at = now()
                where id = ?
                """, kbId);
    }

    private void incrementKnowledgeBaseChunkCount(String kbId, int chunkCount) {
        jdbcTemplate.update("""
                update kf_knowledge_base
                set chunk_count = chunk_count + ?,
                    updated_at = now()
                where id = ?
                """, chunkCount, kbId);
    }

    private Path saveUploadFile(String kbId, String filename, byte[] bytes) {
        try {
            Path uploadDir = Path.of(FileConstant.FILE_SAVE_DIR, "knowflow-upload", kbId);
            Files.createDirectories(uploadDir);
            Path target = uploadDir.resolve(System.currentTimeMillis() + "-" + filename);
            Files.copy(new java.io.ByteArrayInputStream(bytes), target, StandardCopyOption.REPLACE_EXISTING);
            return target;
        } catch (IOException e) {
            throw new IllegalStateException("保存上传文件失败", e);
        }
    }

    private byte[] readFileBytes(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            return inputStream.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException("读取上传文件失败", e);
        }
    }

    private static String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("当前 JDK 不支持 SHA-256", e);
        }
    }

    private static String sanitizeFilename(String filename) {
        String safeName = StringUtils.hasText(filename) ? filename.trim() : "upload.txt";
        safeName = safeName.replaceAll("[\\\\/:*?\"<>|]", "_");
        if (!StringUtils.hasText(safeName) || ".".equals(safeName) || "..".equals(safeName)) {
            return "upload.txt";
        }
        return safeName;
    }

    private static boolean isPlainTextDocument(String ext) {
        if (!StringUtils.hasText(ext)) {
            return false;
        }
        return switch (ext.toLowerCase()) {
            case "md", "markdown", "txt" -> true;
            default -> false;
        };
    }

    private static List<ChunkDraft> splitIntoChunks(String rawContent) {
        String normalized = rawContent
                .replace("\uFEFF", "")
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .trim();
        if (!StringUtils.hasText(normalized)) {
            return List.of();
        }

        List<ChunkDraft> chunks = new ArrayList<>();
        String[] sections = normalized.split("(?m)(?=^#{1,6}\\s+)");
        for (String section : sections) {
            String trimmed = section.trim();
            if (!StringUtils.hasText(trimmed)) {
                continue;
            }
            String title = extractChunkTitle(trimmed, chunks.size() + 1);
            splitLargeSection(title, trimmed, chunks);
        }
        return chunks;
    }

    private static void splitLargeSection(String title, String content, List<ChunkDraft> chunks) {
        int maxLength = 1400;
        int overlap = 160;
        if (content.length() <= maxLength) {
            chunks.add(new ChunkDraft(title, content));
            return;
        }

        int start = 0;
        int part = 1;
        while (start < content.length()) {
            int end = Math.min(content.length(), start + maxLength);
            int newline = content.lastIndexOf('\n', end);
            if (newline > start + 400) {
                end = newline;
            }
            String partContent = content.substring(start, end).trim();
            if (StringUtils.hasText(partContent)) {
                chunks.add(new ChunkDraft(title + " (" + part++ + ")", partContent));
            }
            if (end >= content.length()) {
                break;
            }
            start = Math.max(end - overlap, start + 1);
        }
    }

    private static String extractChunkTitle(String content, int index) {
        String firstLine = content.lines().findFirst().orElse("").trim();
        String title = firstLine.replaceFirst("^#{1,6}\\s+", "").trim();
        if (!StringUtils.hasText(title)) {
            return "片段 " + index;
        }
        return title.length() > 80 ? title.substring(0, 80) : title;
    }

    private static String safeErrorMessage(RuntimeException e) {
        String message = e.getMessage();
        if (!StringUtils.hasText(message)) {
            return e.getClass().getSimpleName();
        }
        return message.length() > 240 ? message.substring(0, 240) : message;
    }

    private VectorStore getVectorStore() {
        if (vectorStore == null) {
            throw new IllegalStateException("VectorStore 未配置，当前仅可使用非 RAG 功能。");
        }
        return vectorStore;
    }

    private static String escapeFilterValue(String value) {
        return value.replace("\\", "\\\\").replace("'", "\\'");
    }

    private static String resolveConfidence(Double score) {
        if (score == null) {
            return "medium";
        }
        if (score >= 0.8) {
            return "high";
        }
        if (score < 0.55) {
            return "low";
        }
        return "medium";
    }

    private static Long toLongMetadata(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String truncateText(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }

    private int nextKnowledgeBaseSortOrder() {
        Integer value = jdbcTemplate.queryForObject(
                "select coalesce(max(sort_order), 0) + 10 from kf_knowledge_base",
                Integer.class
        );
        return value == null ? 10 : value;
    }

    private String buildKnowledgeBaseId(String name) {
        String id = name.toLowerCase().replaceAll("[^a-z0-9]+", "-");
        id = id.replaceAll("^-|-$", "");
        if (!StringUtils.hasText(id)) {
            id = "kb-" + System.currentTimeMillis();
        }
        String candidate = id;
        int suffix = 1;
        while (Boolean.TRUE.equals(jdbcTemplate.queryForObject(
                "select exists(select 1 from kf_knowledge_base where id = ?)",
                Boolean.class,
                candidate
        ))) {
            candidate = id + "-" + suffix++;
        }
        return candidate;
    }

    private int queryInt(String sql) {
        Integer value = jdbcTemplate.queryForObject(sql, Integer.class);
        return value == null ? 0 : value;
    }

    private static String normalizeLike(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return "%" + value.trim() + "%";
    }

    private static Integer toNullableInt(BigDecimal value) {
        return value == null ? null : value.intValue();
    }

    private static Long parseLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static long toLong(Object value, long defaultValue) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            return defaultValue;
        }
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static String extractExtension(String name) {
        int index = name.lastIndexOf('.');
        if (index < 0 || index == name.length() - 1) {
            return null;
        }
        return name.substring(index + 1).toLowerCase();
    }

    private static String resolveDocumentType(String sourceType, String fileExt) {
        if ("url".equals(sourceType)) {
            return "URL";
        }
        if (!StringUtils.hasText(fileExt)) {
            return "File";
        }
        return switch (fileExt.toLowerCase()) {
            case "pdf" -> "PDF";
            case "doc", "docx" -> "Word";
            case "md", "markdown" -> "Markdown";
            default -> fileExt.toUpperCase();
        };
    }

    private static String formatSize(long bytes) {
        if (bytes <= 0) {
            return "-";
        }
        if (bytes < 1024) {
            return bytes + "B";
        }
        if (bytes < 1024 * 1024) {
            return String.format("%.1fKB", bytes / 1024.0);
        }
        return String.format("%.1fMB", bytes / 1024.0 / 1024.0);
    }

    private static String formatTime(Timestamp timestamp) {
        if (timestamp == null) {
            return "";
        }
        Duration duration = Duration.between(timestamp.toInstant(), Instant.now());
        if (duration.toMinutes() < 1) {
            return "刚刚";
        }
        if (duration.toHours() < 1) {
            return duration.toMinutes() + " 分钟前";
        }
        if (duration.toDays() < 1) {
            return duration.toHours() + " 小时前";
        }
        if (duration.toDays() == 1) {
            return "昨天";
        }
        return duration.toDays() + " 天前";
    }

    private record ChunkDraft(String title, String content) {
    }

    private record StoredChunk(Long id, int index, String title, String content) {
    }

    private record IndexedVectorDocument(String vectorDocId, Long chunkId, Document document) {
    }

    private record DocumentIngestionState(
            Long id,
            String name,
            String status,
            int progress,
            int chunkCount,
            int storedChunks,
            int vectorizedChunks,
            String errorMessage) {
    }
}
