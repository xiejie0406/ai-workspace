package com.paicli.tool;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CodeSearchGoldenSetTest {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final int MAX_CHARS = 6_000;

    @Test
    void grepThenReadGoldenSetStaysWithinBudgetAndFindsExpectedCode() throws Exception {
        verifyGoldenSet(true);
    }

    @Test
    void ripgrepSuggestedReadsFindExpectedCodeWhenInstalled() throws Exception {
        try {
            org.junit.jupiter.api.Assumptions.assumeTrue(new ProcessBuilder("rg", "--version").start().waitFor() == 0);
        } catch (java.io.IOException unavailable) {
            org.junit.jupiter.api.Assumptions.abort("本机未安装 ripgrep");
        }
        verifyGoldenSet(false);
    }

    private void verifyGoldenSet(boolean forceJava) throws Exception {
        Path projectRoot = java.nio.file.Files.createTempDirectory("paicli-search-gold-");
        // 保留原gold和原期望路径；测试夹具按迁移后的模块归属复制实际源码，避免把模块拆分误判为能力丢失。
        List<GoldenCase> cases = loadGoldenSet();
        Path modules = Path.of("").toAbsolutePath().normalize().getParent();
        for (GoldenCase golden : cases) {
            Path source = null;
            for (String module : List.of("paicli-core", "paicli-cli", "paicli-eval")) {
                Path candidate = modules.resolve(module).resolve(golden.expectedPath());
                if (Files.isRegularFile(candidate)) { source = candidate; break; }
            }
            assertNotNull(source, "迁移目标必须保留gold需要的实际源文件: " + golden.expectedPath());
            Path target = projectRoot.resolve(golden.expectedPath()); Files.createDirectories(target.getParent());
            Files.copy(source, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        ToolRegistry registry = new ToolRegistry();
        registry.setProjectPath(projectRoot.toString());
        String previous = System.getProperty("paicli.search.disable.rg");
        System.setProperty("paicli.search.disable.rg", Boolean.toString(forceJava));
        try {
            for (GoldenCase goldenCase : cases) {
                Path expectedFile = projectRoot.resolve(goldenCase.expectedPath()).normalize();
                int expectedLine = lineContaining(expectedFile, goldenCase.expectedText());
                String grepJson = """
                        {"pattern":"%s","glob":"%s","max_results":20,"head_limit":5,"max_chars":%d}
                        """.formatted(jsonEscape(goldenCase.pattern()), jsonEscape(goldenCase.glob()), MAX_CHARS);

                String grepResult = registry.executeTool("grep_code", grepJson);

                assertTrue(grepResult.length() <= MAX_CHARS + 500,
                        () -> goldenCase.id() + " exceeded grep output budget: " + grepResult.length());
                assertTrue(containsExactLocation(grepResult, projectRoot, expectedFile, expectedLine),
                        () -> goldenCase.id() + " did not locate expected line. Output:\n" + grepResult);
                assertTrue(grepResult.contains("suggested_reads"),
                        () -> goldenCase.id() + " should guide the Agent to read nearby lines");

                assertTrue(grepResult.contains(forceJava ? "engine=java" : "engine=rg"), grepResult);
                boolean found = false;
                for (String line : grepResult.lines().filter(l -> l.startsWith("- read_file ")).toList()) {
                    String args = line.substring("- read_file ".length());
                    if (projectRoot.resolve(MAPPER.readTree(args).path("path").asText()).normalize().equals(expectedFile)) {
                        String readResult = registry.executeTool("read_file", args);
                        found |= readResult.contains(goldenCase.expectedText());
                    }
                }
                assertTrue(found, () -> goldenCase.id() + " suggestions missed the expected code: " + grepResult);
            }
        } finally {
            restoreSystemProperty("paicli.search.disable.rg", previous);
        }
    }

    private static boolean containsExactLocation(String output, Path projectRoot, Path expectedFile, int expectedLine) {
        var locations = java.util.regex.Pattern.compile("(?m)^\\d+\\. (.*):(\\d+)\\r?$").matcher(output);
        while (locations.find()) {
            Path actualFile = projectRoot.resolve(locations.group(1)).normalize();
            if (actualFile.equals(expectedFile) && Integer.parseInt(locations.group(2)) == expectedLine) {
                return true;
            }
        }
        return false;
    }

    private List<GoldenCase> loadGoldenSet() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/code-search/golden-set.json")) {
            assertNotNull(in, "golden-set.json should be packaged as a test resource");
            List<GoldenCase> cases = MAPPER.readValue(in, new TypeReference<>() {});
            assertFalse(cases.isEmpty(), "golden set should contain at least one case");
            return cases;
        }
    }

    private int lineContaining(Path file, String text) throws Exception {
        List<String> lines = Files.readAllLines(file);
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).contains(text)) {
                return i + 1;
            }
        }
        throw new AssertionError("Expected text not found in " + file + ": " + text);
    }

    private static String jsonEscape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static void restoreSystemProperty(String key, String previous) {
        if (previous == null) {
            System.clearProperty(key);
        } else {
            System.setProperty(key, previous);
        }
    }

    private record GoldenCase(
            String id,
            String question,
            String pattern,
            String glob,
            String expectedPath,
            String expectedText
    ) {}
}
