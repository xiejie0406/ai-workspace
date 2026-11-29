package com.ruoyi.fashion.application.agent.run;

import com.ruoyi.fashion.configuration.FashionModuleEnabled;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** 通过私有标准输入输出调用本机演示，不把测试数据交给正式任务通道。 */
@FashionModuleEnabled
@Profile("local")
@ConditionalOnProperty(prefix = "fashion.ai-dialogue", name = "enabled", havingValue = "true")
@Service
public class FashionDialoguePreviewService {
    private static final int MAX_OUTPUT_BYTES = 64 * 1024;
    private static final Set<String> CHILD_ENVIRONMENT = Set.of("SYSTEMROOT", "WINDIR", "TEMP", "TMP");
    private final Semaphore slots = new Semaphore(2);
    private final ObjectMapper mapper;
    private final String pythonExecutable;
    private final String pythonSource;

    public FashionDialoguePreviewService(ObjectMapper mapper,
            @Value("${fashion.ai-dialogue.python-executable:}") String pythonExecutable,
            @Value("${fashion.ai-dialogue.python-source:}") String pythonSource) {
        this.mapper = mapper;
        this.pythonExecutable = pythonExecutable;
        this.pythonSource = pythonSource;
    }

    public JsonNode run(Map<String, Object> input) {
        if (!slots.tryAcquire()) {
            throw new PreviewException("Python 测试正在处理其他请求，请稍后重试");
        }
        Process process = null;
        FutureTask<byte[]> exchange = null;
        try {
            process = startPython();
            Process child = process;
            byte[] payload = mapper.writeValueAsBytes(input);
            exchange = new FutureTask<>(() -> exchange(child, payload));
            Thread worker = new Thread(exchange, "fashion-dialogue-preview");
            worker.setDaemon(true);
            worker.start();
            JsonNode response = mapper.readTree(exchange.get(8, TimeUnit.SECONDS));
            if (response == null || !response.isObject() || !"demo".equals(response.path("mode").asText())
                    || !response.path("result").isObject()) {
                throw new PreviewException("Python 返回的数据格式不正确");
            }
            return response;
        } catch (TimeoutException e) {
            throw new PreviewException("Python 处理超时，请重试");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PreviewException("Python 测试已中断，请重试");
        } catch (IOException | InvalidPathException e) {
            throw new PreviewException("无法启动 Python，请检查本机测试配置");
        } catch (ExecutionException | tools.jackson.core.JacksonException e) {
            throw new PreviewException("Python 执行失败，请检查本机测试配置后重试");
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
            if (exchange != null) {
                exchange.cancel(true);
            }
            slots.release();
        }
    }

    private Process startPython() throws IOException {
        Path executable = Path.of(pythonExecutable);
        Path source = Path.of(pythonSource);
        if (!executable.isAbsolute() || !Files.isRegularFile(executable) || !source.isAbsolute()
                || !Files.isRegularFile(source.resolve("fashion_ai/dialogue_preview.py"))) {
            throw new PreviewException("本机 Python 测试入口未配置或文件不存在");
        }
        ProcessBuilder builder = new ProcessBuilder(executable.toString(), "-s", "-P", "-B", "-X", "utf8",
                "-m", "fashion_ai.dialogue_preview");
        builder.directory(source.toFile());
        builder.redirectError(ProcessBuilder.Redirect.DISCARD);
        Map<String, String> env = builder.environment();
        env.keySet().removeIf(key -> !CHILD_ENVIRONMENT.contains(key.toUpperCase(java.util.Locale.ROOT)));
        env.put("PYTHONPATH", source.toString());
        return builder.start();
    }

    private static byte[] exchange(Process process, byte[] input) throws IOException, InterruptedException {
        try (var stdin = process.getOutputStream()) {
            stdin.write(input);
        }
        try (var stdout = process.getInputStream()) {
            byte[] output = stdout.readNBytes(MAX_OUTPUT_BYTES + 1);
            if (output.length > MAX_OUTPUT_BYTES || process.waitFor() != 0) {
                throw new IOException("Python preview failed");
            }
            return output;
        }
    }

    public static final class PreviewException extends RuntimeException {
        public PreviewException(String message) {
            super(message);
        }
    }
}
