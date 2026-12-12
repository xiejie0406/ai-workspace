package com.paicli.memory;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class EmptyReadOnlyMemoryStoreTest {
    @Test void emptyViewRejectsEveryMutationInsteadOfReportingSuccess() {
        var store = new EmptyReadOnlyMemoryStore();
        var entry = new MemoryEntry("id", "fact", MemoryEntry.MemoryType.FACT, Map.of("scope", "global"), 1);
        assertTrue(store.list().isEmpty());
        assertThrows(IllegalStateException.class, () -> store.write(entry, null, false, "project"));
        assertThrows(IllegalStateException.class, () -> store.proposeAutomatic(entry));
        assertThrows(IllegalStateException.class, () -> store.verify("id", Instant.now()));
        assertThrows(IllegalStateException.class, () -> store.delete("id"));
        assertThrows(IllegalStateException.class, store::clear);
        assertTrue(store.list().isEmpty());
    }
}
