package com.yupi.yuaiagent.medical.controller;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KnowFlowMedicalUploadMigrationTest {
    @TempDir Path root;

    @Test void traversalAndExecutableNamesAreRejectedBeforeFileCreation() throws Exception {
        for (String name : new String[] {"../escape.md", "..\\escape.pdf", "C:\\escape.md", "file.md:stream", "payload.exe", "file\u0000.md"}) {
            assertThrows(IllegalArgumentException.class, () -> MedicalKnowledgeController.createUploadPath(root, name));
        }
        try (var files = Files.list(root)) { assertEquals(0, files.count()); }
    }

    @Test void duplicateOriginalNamesCreateDistinctFilesWithinRoot() throws Exception {
        Path first = MedicalKnowledgeController.createUploadPath(root, "诊疗指南.pdf");
        Path second = MedicalKnowledgeController.createUploadPath(root, "诊疗指南.pdf");
        assertEquals(root.toRealPath(), first.getParent());
        assertNotEquals(first, second);
        assertTrue(Files.isRegularFile(first));
        assertTrue(Files.isRegularFile(second));
    }
}
