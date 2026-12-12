package com.yupi.yuaiagent.controller;



import com.yupi.yuaiagent.agent.YuManus;

import com.yupi.yuaiagent.app.LoveApp;

import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.Parameter;

import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.chat.model.ChatModel;

import cn.knowflow.vendor.springai.tool.ToolCallback;

import org.springframework.http.MediaType;

import org.springframework.http.codec.ServerSentEvent;

import org.springframework.util.StringUtils;

import org.springframework.web.bind.annotation.GetMapping;

import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import reactor.core.publisher.Flux;



import java.io.IOException;

import java.util.UUID;



/**

 * AI 应用控制器

 *

 * 提供 AI 恋爱大师和 YuManus 超级智能体的 HTTP 接口，支持同步和流式两种调用方式。

 *

 * @author yupi

 */

@Slf4j

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController

@RequestMapping("/knowflow/ai")

@Tag(name = "AI 应用接口", description = "提供 AI 恋爱大师和 YuManus 智能体服务")

public class AiController {



    /**

     * SSE 连接超时时间（毫秒）

     */

    private static final long SSE_TIMEOUT_MS = 180_000L;



    /**

     * 日志截断长度

     */

    private static final int LOG_TRUNCATE_LENGTH = 100;



    /**

     * AI 恋爱大师应用

     */

    @Resource

    private LoveApp loveApp;



    /**

     * 所有可用的 AI 工具

     */

    @Resource

    private ToolCallback[] allTools;



    /**

     * DashScope 聊天模型

     */

    @Resource

    private ChatModel dashscopeChatModel;



    /**

     * 同步调用 AI 恋爱大师应用

     *

     * @param message 用户消息，必填，不能为空

     * @param chatId  会话ID，用于多轮对话记忆，不传则自动生成

     * @return AI 完整回复文本

     */

    @Operation(summary = "同步对话", description = "同步调用恋爱大师，等待完整响应后返回")

    @GetMapping("/love_app/chat/sync")

    public String doChatWithLoveAppSync(

            @Parameter(description = "用户消息", required = true, example = "如何追求心仪的女生？")

            @RequestParam String message,

            @Parameter(description = "会话ID，用于多轮对话，不传则自动生成", example = "chat-abc123")

            @RequestParam(required = false) String chatId) {



        validateMessage(message);

        chatId = ensureChatId(chatId);



        log.info("同步对话请求 - chatId: {}, message: {}", chatId, truncateForLog(message));



        return loveApp.doChat(message, chatId);

    }



    /**

     * SSE 流式调用 - Flux<String>（推荐）

     *

     * @param message 用户消息

     * @param chatId  会话ID

     * @return 流式文本响应

     */

    @Operation(summary = "SSE 流式对话（推荐）", description = "使用 Flux<String> 实现流式响应，代码最简洁")

    @GetMapping(value = "/love_app/chat/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)

    public Flux<String> doChatWithLoveAppSSE(

            @Parameter(description = "用户消息", required = true)

            @RequestParam String message,

            @Parameter(description = "会话ID")

            @RequestParam(required = false) String chatId) {



        validateMessage(message);

        chatId = ensureChatId(chatId);



        log.info("SSE 流式对话请求 - chatId: {}, message: {}", chatId, truncateForLog(message));



        return loveApp.doChatByStream(message, chatId);

    }



    /**

     * SSE 流式调用 - Flux<ServerSentEvent>

     *

     * 支持自定义 SSE 事件属性（event、id、retry）

     *

     * @param message 用户消息

     * @param chatId  会话ID

     * @return 包装后的 SSE 事件流

     */

    @Operation(summary = "SSE 流式对话（ServerSentEvent）", description = "演示自定义 SSE 事件属性")

    @GetMapping(value = "/love_app/chat/server_sent_event", produces = MediaType.TEXT_EVENT_STREAM_VALUE)

    public Flux<ServerSentEvent<String>> doChatWithLoveAppServerSentEvent(

            @Parameter(description = "用户消息", required = true)

            @RequestParam String message,

            @Parameter(description = "会话ID")

            @RequestParam(required = false) String chatId) {



        validateMessage(message);

        chatId = ensureChatId(chatId);



        return loveApp.doChatByStream(message, chatId)

                .map(chunk -> ServerSentEvent.<String>builder()

                        .data(chunk)

                        .build());

    }



    /**

     * SSE 流式调用 - SseEmitter

     *

     * 传统 Spring MVC 方式实现 SSE，兼容非 WebFlux 项目

     *

     * @param message 用户消息

     * @param chatId  会话ID

     * @return SseEmitter 对象

     */

    @Operation(summary = "SSE 流式对话（SseEmitter）", description = "演示传统 MVC 方式实现 SSE")

    @GetMapping(value = "/love_app/chat/sse_emitter", produces = MediaType.TEXT_EVENT_STREAM_VALUE)

    public SseEmitter doChatWithLoveAppServerSseEmitter(

            @Parameter(description = "用户消息", required = true)

            @RequestParam String message,

            @Parameter(description = "会话ID")

            @RequestParam(required = false) String chatId) {



        validateMessage(message);

        chatId = ensureChatId(chatId);



        SseEmitter sseEmitter = new SseEmitter(SSE_TIMEOUT_MS);



        sseEmitter.onTimeout(() -> log.warn("SSE 连接超时"));

        sseEmitter.onError(e -> log.error("SSE 连接错误", e));

        sseEmitter.onCompletion(() -> log.debug("SSE 连接完成"));



        loveApp.doChatByStream(message, chatId)

                .subscribe(

                        chunk -> {

                            try {

                                sseEmitter.send(chunk);

                            } catch (IOException e) {

                                sseEmitter.completeWithError(e);

                            }

                        },

                        sseEmitter::completeWithError,

                        sseEmitter::complete

                );



        return sseEmitter;

    }



    /**

     * 流式调用 YuManus 超级智能体

     *

     * YuManus 是基于 ReAct（Reasoning + Acting）模式的自主规划智能体

     *

     * @param message 用户任务描述

     * @return SseEmitter 对象，推送智能体执行过程和结果

     */

    @Operation(summary = "YuManus 智能体对话", description = "调用自主规划智能体完成复杂任务，支持多工具调用")

    @GetMapping(value = "/manus/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)

    public SseEmitter doChatWithManus(

            @Parameter(description = "任务描述", required = true,

                    example = "帮我搜索今天的科技新闻并生成一份 PDF 报告")

            @RequestParam String message) {



        validateMessage(message);



        log.info("YuManus 任务请求 - message: {}", truncateForLog(message));



        YuManus yuManus = new YuManus(allTools, dashscopeChatModel);

        return yuManus.runStream(message);

    }



    /**

     * 校验消息参数

     *

     * @param message 用户消息

     */

    private void validateMessage(String message) {

        if (!StringUtils.hasText(message)) {

            throw new IllegalArgumentException("消息内容不能为空");

        }

    }



    /**

     * 确保 chatId 有值

     *

     * @param chatId 传入的 chatId，可能为 null 或空

     * @return 有效的 chatId

     */

    private String ensureChatId(String chatId) {
        return com.ruoyi.knowflow.KnowFlowIdentity.scopeChatId(chatId);
    }



    /**

     * 截断日志消息

     *

     * @param message 原始消息

     * @return 截断后的消息

     */

    private String truncateForLog(String message) {

        if (message.length() > LOG_TRUNCATE_LENGTH) {

            return message.substring(0, LOG_TRUNCATE_LENGTH) + "...";

        }

        return message;

    }

}

