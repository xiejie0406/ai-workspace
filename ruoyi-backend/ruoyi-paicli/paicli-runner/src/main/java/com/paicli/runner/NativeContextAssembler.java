package com.paicli.runner;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayDeque;
import java.util.List;
import java.util.UUID;

/** 固定租约截止的派发分页全部恢复后才调度算法；游标不前进立即停止。 */
public final class NativeContextAssembler {
    // 历史视图和原账本共同占用本机容量；不是可由中心扩大到无界的分页参数。
    static final Capacity DEFAULT_CAPACITY = new Capacity(32L * 1024 * 1024, 20_000, 128, 1_000_000);
    record Capacity(long bytes, long records, long media, long tokens) {
        Capacity { if (bytes < 4 || records < 1 || media < 0 || tokens < 1) throw new IllegalArgumentException("历史装配容量无效"); }
    }
    private NativeContextAssembler() { }
    public static JsonNode load(CenterHttpClient center, RunnerLease lease, JsonNode initial) throws IOException {
        return load(center, lease, initial, DEFAULT_CAPACITY);
    }
    static JsonNode load(CenterHttpClient center, RunnerLease lease, JsonNode initial, Capacity capacity) throws IOException {
        lease.ensureActive();
        if (!initial.isObject()) throw new IOException("中心上下文格式无效");
        if(PersonalDirectoryContext.textOnly(lease.claim())){
            if(!initial.path("textOnly").asBoolean())throw new IOException("中心上下文改变了纯问答无工具边界");
            for(String field:new String[]{"ownerUserId","runtimeCanonicalPath","runtimeFingerprint"})if(lease.claim().hasNonNull(field)
                &&!lease.claim().path(field).asText().equals(initial.path(field).asText()))throw new IOException("中心上下文改变了纯问答本人身份或运行目录");
        }
        if(lease.claim().hasNonNull("directoryContext")){
            JsonNode expected=lease.claim().path("directoryContext"),actual=initial.path("directoryContext");
            for(String field:new String[]{"id","ownerUserId","runnerId","path","rootFingerprint","version"})
                if(!expected.path(field).asText().equals(actual.path(field).asText()))throw new IOException("中心上下文改变了租约固定个人目录："+field);
        }
        CapacityCounter counter = new CapacityCounter(capacity);
        JsonNode first = initial.path("history"); if (!first.isArray()) first = initial.path("messages");
        counter.add(first); counter.add(initial.path("ledgerEntries"));
        ObjectNode context = CanonicalJson.MAPPER.createObjectNode();
        // history/messages是同一装配视图，避免deepCopy临时复制两份大型历史别名。
        var fields = initial.fields();
        while (fields.hasNext()) {
            var field = fields.next();
            if (!field.getKey().equals("history") && !field.getKey().equals("messages")) context.set(field.getKey(), field.getValue().deepCopy());
        }
        long end = context.path("endSequence").asLong();
        ArrayNode history = CanonicalJson.MAPPER.createArrayNode();
        if (first.isArray()) history.addAll((ArrayNode) first.deepCopy());
        long cursor = context.path("historyCursor").asLong(), summary = context.path("historySummaryOffset").asLong();
        boolean more = context.path("historyHasMore").asBoolean(); int pages = 0;
        while (more) {
            lease.ensureActive(); if (++pages > 10000) throw new IOException("中心历史分页超过本机装配容量，请先压缩上下文");
            ObjectNode request = lease.identity(); request.put("afterSequence", cursor); request.put("summaryOffset", summary); request.put("endSequence", end); request.put("limit", 200);
            JsonNode page = center.post("/paicli/runner/v1/history/read", request, UUID.randomUUID().toString());
            if (page.path("endSequence").asLong(-1) != end || !page.path("messages").isArray()) throw new IOException("中心历史分页截止或格式改变");
            long next = page.path("cursor").asLong(-1), nextSummary = page.path("summaryOffset").asLong(-1);
            more = page.path("hasMore").asBoolean();
            if (next < cursor || next > end || nextSummary < summary || (more && next == cursor && nextSummary == summary)) throw new IOException("中心历史分页游标未前进");
            counter.add(page.path("messages"));
            history.addAll((ArrayNode) page.path("messages")); cursor = next; summary = nextSummary;
        }
        context.set("history", history); context.set("messages", history); context.put("historyCursor", cursor); context.put("historySummaryOffset", summary); context.put("historyHasMore", false);
        ArrayNode entries = CanonicalJson.MAPPER.createArrayNode(); if (context.path("ledgerEntries").isArray()) entries.addAll((ArrayNode) context.path("ledgerEntries"));
        cursor = context.path("ledgerCursor").asLong(); more = context.path("ledgerHasMore").asBoolean(); pages = 0;
        while (more) {
            lease.ensureActive(); if (++pages > 10000) throw new IOException("中心原账本分页超过本机装配容量，请缩小会话范围");
            ObjectNode request = lease.identity(); request.put("afterSequence", cursor); request.put("endSequence", end); request.put("limit", 200);
            JsonNode page = center.post("/paicli/runner/v1/ledger/read", request, UUID.randomUUID().toString());
            if (page.path("endSequence").asLong(-1) != end || !page.path("entries").isArray()) throw new IOException("中心原账本分页截止或格式改变");
            long next = page.path("cursor").asLong(-1); more = page.path("hasMore").asBoolean();
            if (next < cursor || next > end || (more && next == cursor)) throw new IOException("中心原账本分页游标未前进");
            counter.add(page.path("entries"));
            entries.addAll((ArrayNode) page.path("entries")); cursor = next;
        }
        lease.ensureActive();
        context.set("ledgerEntries", entries); context.put("ledgerCursor", cursor); context.put("ledgerHasMore", false); return context;
    }
    /** 逐条流式计数字节，不为计算限额再生成一份巨型JSON或静默保留末尾若干条。 */
    private static final class CapacityCounter {
        private final Capacity limit; private long bytes = 4, records, media, tokens;
        CapacityCounter(Capacity limit) { this.limit = limit; }
        void add(JsonNode values) throws IOException {
            if (!values.isArray()) return;
            for (JsonNode value : values) {
                if (++records > limit.records()) reject("消息/账本条目数");
                CanonicalJson.MAPPER.writeValue(new OutputStream() {
                    public void write(int value) throws IOException { count(1); }
                    public void write(byte[] value, int offset, int length) throws IOException { count(length); }
                    private void count(int length) throws IOException { bytes += length; if (bytes > limit.bytes()) reject("累计UTF-8字节"); }
                }, value);
                if (++bytes > limit.bytes()) reject("累计UTF-8字节"); // 数组分隔开销
                tokens += 4;
                ArrayDeque<JsonNode> remaining = new ArrayDeque<>(); remaining.add(value);
                while (!remaining.isEmpty()) {
                    JsonNode node = remaining.removeFirst();
                    if (node.isObject() && (List.of("image_artifact", "image_base64", "image_url", "input_image").contains(node.path("type").asText())
                            || node.hasNonNull("imageBase64") || node.hasNonNull("imageUrl"))) {
                        media++; tokens += 4096; // 与实际图像读取解耦的保守容量估计
                    } else if (node.isObject()) {
                        var fields = node.fields();
                        while (fields.hasNext()) {
                            var field = fields.next();
                            if (field.getKey().equals("attachments") && field.getValue().isArray()) {
                                media += field.getValue().size(); tokens += 4096L * field.getValue().size();
                            } else remaining.add(field.getValue());
                        }
                    } else if (node.isArray()) node.forEach(remaining::add);
                    else if (node.isTextual()) tokens += (node.textValue().length() + 1L) / 2;
                    if (media > limit.media()) reject("媒体数量");
                    if (tokens > limit.tokens()) reject("估算Token");
                }
            }
        }
        private void reject(String dimension) throws IOException { throw new IOException("中心历史与原账本装配超过" + dimension + "容量，请先压缩上下文或缩小会话范围；未截断任何历史"); }
    }
}
