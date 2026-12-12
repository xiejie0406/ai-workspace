package com.paicli.memory;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** 纯问答的空记忆视图；不访问网络和磁盘，也不伪造任何写入成功。 */
public final class EmptyReadOnlyMemoryStore implements CentralMemoryStore {
    @Override public List<MemoryEntry> list() { return List.of(); }
    @Override public MemoryWriteResult write(MemoryEntry entry, String replaceId,
            boolean allowConflict, String projectKey) { throw readOnly(); }
    @Override public boolean proposeAutomatic(MemoryEntry entry) { throw readOnly(); }
    @Override public Optional<MemoryEntry> verify(String id, Instant verifiedAt) { throw readOnly(); }
    @Override public boolean delete(String id) { throw readOnly(); }
    @Override public void clear() { throw readOnly(); }
    private static IllegalStateException readOnly() { return new IllegalStateException("纯文本问答禁止记忆写入"); }
}
