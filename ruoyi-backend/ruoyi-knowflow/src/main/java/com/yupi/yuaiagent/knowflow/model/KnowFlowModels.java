package com.yupi.yuaiagent.knowflow.model;

import java.util.List;

/**
 * KnowFlow 静态业务模型。
 *
 * Phase 1 先用内存数据跑通接口和前端联调，后续再替换为数据库实体、DTO 和 VO 分层。
 */
public final class KnowFlowModels {

    private KnowFlowModels() {
    }

    public record DashboardStat(String label, String value, String change, String trend) {
    }

    public record KnowledgeBase(
            String id,
            String name,
            String icon,
            String category,
            String description,
            Integer documents,
            Integer chunks,
            Integer hitRate,
            String updatedAt,
            String status
    ) {
    }

    public record DocumentItem(
            Long id,
            String kbId,
            String name,
            String type,
            String size,
            String uploader,
            String status,
            Integer progress,
            Integer chunks,
            String updatedAt,
            String error
    ) {
    }

    public record DocumentChunk(
            String id,
            Long documentId,
            String title,
            Integer page,
            String content,
            Boolean enabled
    ) {
    }

    public record RiskItem(
            String id,
            String level,
            String title,
            String description,
            String action,
            String target
    ) {
    }

    public record MissedQuestion(String question, String suggestion) {
    }

    public record IngestionStep(String name, String description, String status, Integer progress) {
    }

    public record Citation(
            Integer id,
            String document,
            String location,
            String confidence,
            String snippet,
            Long chunkId,
            Double score
    ) {
    }

    public record KnowledgeChatResponse(
            String answer,
            List<Citation> citations,
            Long sessionId,
            Long qaLogId,
            Integer retrievedCount
    ) {
    }

    public record ChatSession(String id, String title, String time) {
    }

    public record ChatMessage(Long id, String role, String content, String time, List<Integer> citations) {
    }

    public record QaLog(
            Long id,
            String question,
            String answerQuality,
            String knowledgeBase,
            String user,
            String role,
            Integer citations,
            String latency,
            String status,
            String time,
            String risk
    ) {
    }

    public record QualityTask(
            String id,
            String title,
            String source,
            String owner,
            String priority,
            String status
    ) {
    }

    public record DashboardOverview(
            List<DashboardStat> stats,
            List<KnowledgeBase> knowledgeBases,
            List<DocumentItem> recentDocuments,
            List<RiskItem> risks,
            List<MissedQuestion> missedQuestions
    ) {
    }
}
