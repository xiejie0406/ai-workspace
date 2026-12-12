package com.yupi.yuaiagent.demo.app;



import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.Parameter;

import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.MediaType;

import org.springframework.web.bind.annotation.*;

import org.springframework.web.client.RestTemplate;

import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Flux;



import java.util.UUID;



/**

 * LoveApp 学习示例控制器

 *

 * 将原 test 目录下的 LoveAppTest.java 改写为 HTTP 接口方式

 * 便于通过 Swagger UI 或浏览器直接测试

 *

 * 原测试文件位置：src/test/java/com/yupi/yuaiagent/app/LoveAppTest.java

 *

 * 【测试方式】

 * 1. 启动项目

 * 2. 访问 http://localhost:8123/api/doc.html

 * 3. 找到 "LoveApp 学习示例" 分组

 * 4. 点击接口进行测试

 *

 * @author yupi

 */

@Slf4j

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController

@RequestMapping("/knowflow/demo/app")

@Tag(name = "LoveApp 学习示例", description = "AI 恋爱大师应用的各种功能演示")

public class LoveAppDemoController {



    /**

     * 后端 API 基础地址

     */

    private static final String BASE_URL = "http://localhost:8123/api";



    @Resource

    private RestTemplate restTemplate;



    // ==================== 1. 基础对话测试 ====================



    /**

     * 测试多轮对话记忆

     *

     * 原测试代码：LoveAppTest.testChat()

     *

     * 演示 AI 恋爱大师的多轮对话记忆功能：

     * - 第一轮：用户自我介绍

     * - 第二轮：用户倾诉烦恼

     * - 第三轮：验证 AI 是否记住了之前的内容

     *

     * @return 三轮对话的结果

     */

    @Operation(summary = "多轮对话记忆测试", description = "测试 AI 是否能记住之前的对话内容")

    @GetMapping("/chat/memory")

    public String testChatMemory() {

        String chatId = UUID.randomUUID().toString();

        StringBuilder result = new StringBuilder();



        // 第一轮：用户自我介绍

        String message1 = "你好，我是程序员鱼皮";

        String answer1 = callLoveAppSync(message1, chatId);

        result.append("【第1轮】\n用户：").append(message1).append("\n");

        result.append("AI：").append(answer1).append("\n\n");



        // 第二轮：用户倾诉烦恼

        String message2 = "我想让另一半（编程导航）更爱我";

        String answer2 = callLoveAppSync(message2, chatId);

        result.append("【第2轮】\n用户：").append(message2).append("\n");

        result.append("AI：").append(answer2).append("\n\n");



        // 第三轮：验证 AI 是否记住了之前的内容

        String message3 = "我的另一半叫什么来着？刚跟你说过，帮我回忆一下";

        String answer3 = callLoveAppSync(message3, chatId);

        result.append("【第3轮 - 验证记忆】\n用户：").append(message3).append("\n");

        result.append("AI：").append(answer3).append("\n");



        log.info("多轮对话测试完成，chatId: {}", chatId);

        return result.toString();

    }



    /**

     * 单轮对话测试

     *

     * @param message 用户消息

     * @param chatId  会话ID（可选）

     * @return AI 回复

     */

    @Operation(summary = "单轮对话", description = "发送单条消息并获取回复")

    @GetMapping("/chat/single")

    public String testSingleChat(

            @Parameter(description = "用户消息", example = "如何追求心仪的女生？")

            @RequestParam(defaultValue = "如何追求心仪的女生？") String message,

            @Parameter(description = "会话ID")

            @RequestParam(required = false) String chatId) {



        if (chatId == null) {

            chatId = UUID.randomUUID().toString();

        }



        return callLoveAppSync(message, chatId);

    }



    // ==================== 2. SSE 流式对话测试 ====================



    /**

     * SSE 流式对话测试

     *

     * 演示如何调用流式接口

     *

     * @param message 用户消息

     * @param chatId  会话ID

     * @return 流式响应

     */

    @Operation(summary = "SSE 流式对话", description = "测试流式响应效果")

    @GetMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)

    public Flux<String> testStreamChat(

            @Parameter(description = "用户消息", example = "讲一个关于程序员恋爱的故事")

            @RequestParam(defaultValue = "讲一个关于程序员恋爱的故事") String message,

            @Parameter(description = "会话ID")

            @RequestParam(required = false) String chatId) {



        if (chatId == null) {

            chatId = UUID.randomUUID().toString();

        }



        // 使用 WebClient 调用 SSE 接口

        WebClient webClient = WebClient.create(BASE_URL);

        String finalChatId = chatId;



        return webClient.get()

                .uri(uriBuilder -> uriBuilder

                        .path("/ai/love_app/chat/sse")

                        .queryParam("message", message)

                        .queryParam("chatId", finalChatId)

                        .build())

                .retrieve()

                .bodyToFlux(String.class);

    }



    // ==================== 3. 工具调用测试 ====================



    /**

     * 工具调用测试 - 联网搜索

     *

     * 原测试代码：LoveAppTest.doChatWithTools()

     */

    @Operation(summary = "工具调用 - 联网搜索", description = "测试 AI 联网搜索约会地点")

    @GetMapping("/chat/tools/search")

    public String testToolsSearch(

            @Parameter(description = "搜索内容", example = "周末想带女朋友去上海约会，推荐几个适合情侣的小众打卡地？")

            @RequestParam(defaultValue = "周末想带女朋友去上海约会，推荐几个适合情侣的小众打卡地？") String message) {



        String chatId = UUID.randomUUID().toString();

        // 注意：这里需要调用 doChatWithTools 接口

        // 由于原 Controller 没有暴露这个接口，这里演示如何直接调用 LoveApp

        log.info("工具调用测试 - 联网搜索: {}", message);

        return "请通过 /ai/love_app/chat/sync 接口测试，或扩展 AiController 添加工具调用接口\n" +

                "原测试消息: " + message;

    }



    /**

     * 工具调用测试 - PDF 生成

     */

    @Operation(summary = "工具调用 - PDF 生成", description = "测试生成约会计划 PDF")

    @GetMapping("/chat/tools/pdf")

    public String testToolsPdf(

            @Parameter(description = "PDF 内容", example = "生成一份'七夕约会计划'PDF，包含餐厅预订、活动流程和礼物清单")

            @RequestParam(defaultValue = "生成一份'七夕约会计划'PDF，包含餐厅预订、活动流程和礼物清单") String message) {



        String chatId = UUID.randomUUID().toString();

        log.info("工具调用测试 - PDF 生成: {}", message);

        return "请通过 /ai/love_app/chat/sync 接口测试，或扩展 AiController 添加工具调用接口\n" +

                "原测试消息: " + message;

    }



    // ==================== 4. RAG 知识库测试 ====================



    /**

     * RAG 知识库问答测试

     *

     * 原测试代码：LoveAppTest.doChatWithRag()

     */

    @Operation(summary = "RAG 知识库问答", description = "测试基于恋爱知识库的问答")

    @GetMapping("/chat/rag")

    public String testRag(

            @Parameter(description = "问题", example = "我已经结婚了，但是婚后关系不太亲密，怎么办？")

            @RequestParam(defaultValue = "我已经结婚了，但是婚后关系不太亲密，怎么办？") String message) {



        String chatId = UUID.randomUUID().toString();

        log.info("RAG 知识库测试: {}", message);

        return "请通过 /ai/love_app/chat/sync 接口测试，或扩展 AiController 添加 RAG 接口\n" +

                "原测试消息: " + message;

    }



    // ==================== 私有辅助方法 ====================



    /**

     * 调用 LoveApp 同步接口

     */

    private String callLoveAppSync(String message, String chatId) {

        String url = BASE_URL + "/ai/love_app/chat/sync?message={message}&chatId={chatId}";

        try {

            return restTemplate.getForObject(url, String.class, message, chatId);

        } catch (Exception e) {

            log.error("调用 LoveApp 接口失败", e);

            return "调用失败: " + e.getMessage();

        }

    }

}

