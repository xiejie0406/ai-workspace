package com.paicli.llm;

import com.paicli.prompt.TurnReminder;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** 新版轮次提醒与既有 Responses 协议的整合边界。 */
class Sub2ApiTurnReminderTest {
    @Test void textRequestPreservesReminderAndOriginalInput() throws Exception {
        var reminder = new TurnReminder("2026-12-06", "Asia/Shanghai", "项目使用 Java 17");
        var message = new LlmClient.Message("user", "继续修改", null, null, null, null, null, reminder);
        var body = Sub2ApiResponsesCodec.request("fixture", List.of(message), null, null);
        assertEquals(reminder.prefix() + "继续修改", body.path("input").get(0).path("content").get(0).path("text").asText());
        assertEquals("继续修改", message.content());
    }

    @Test void imageRequestPrependsReminderOnceAndPreservesImageOrder() throws Exception {
        var bytes = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(1, 1,
                java.awt.image.BufferedImage.TYPE_INT_RGB), "png", bytes);
        var parts = List.of(LlmClient.ContentPart.text("分析图片"),
                LlmClient.ContentPart.imageBase64(java.util.Base64.getEncoder().encodeToString(bytes.toByteArray()), "image/png"));
        var reminder = new TurnReminder("2026-12-06", "Asia/Shanghai", "使用已有目录");
        var message = new LlmClient.Message("user", "分析图片", null, null, null, parts, null, reminder);
        var profile = new ModelProfile(null, 128000, true, null, null, false, false, 8192, "fixture");
        var blocks = Sub2ApiResponsesCodec.request("fixture", List.of(message), null, profile)
                .path("input").get(0).path("content");
        assertEquals(3, blocks.size());
        assertEquals(reminder.prefix(), blocks.get(0).path("text").asText());
        assertEquals("分析图片", blocks.get(1).path("text").asText());
        assertEquals("input_image", blocks.get(2).path("type").asText());
    }
}
