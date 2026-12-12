package com.yupi.yuaiagent.demo.chatclient;



import com.yupi.yuaiagent.advisor.MyLoggerAdvisor;

import jakarta.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.chat.client.ChatClient;

import cn.knowflow.vendor.springai.chat.client.advisor.MessageChatMemoryAdvisor;

import cn.knowflow.vendor.springai.chat.memory.ChatMemory;

import cn.knowflow.vendor.springai.chat.memory.InMemoryChatMemoryRepository;

import cn.knowflow.vendor.springai.chat.memory.MessageWindowChatMemory;

import cn.knowflow.vendor.springai.chat.model.ChatModel;

import org.springframework.stereotype.Service;

import reactor.core.publisher.Flux;



import java.util.List;

import java.util.Map;

import java.util.UUID;

import java.util.concurrent.ConcurrentHashMap;



/**

 * ChatClient 进阶用法示例

 * 

 * 演示 ChatClient 的高级特性：对话记忆、流式输出、结构化输出、Advisor 机制

 * 

 * @author yupi

 */

@Service

@Slf4j

public class ChatClientAdvancedDemo {



    @Resource

    private ChatModel dashscopeChatModel;



    // 存储不同会话的 ChatClient（带记忆功能）

    private final Map<String, ChatClient> chatClientMap = new ConcurrentHashMap<>();

    

    // 共享的记忆存储

    private final MessageWindowChatMemory sharedMemory = MessageWindowChatMemory.builder()

            .chatMemoryRepository(new InMemoryChatMemoryRepository())

            .maxMessages(20)

            .build();



    // ==================== 1. 对话记忆（多轮对话） ====================



    /**

     * 获取或创建带记忆的 ChatClient

     */

    private ChatClient getOrCreateMemoryChatClient() {

        return ChatClient.builder(dashscopeChatModel)

                .defaultAdvisors(

                        MessageChatMemoryAdvisor.builder(sharedMemory).build(),

                        new MyLoggerAdvisor()

                )

                .build();

    }



    /**

     * 示例1：带记忆的对话

     * 

     * 使用同一个 chatId 可以保持对话上下文

     * 

     * @param chatId 会话ID（相同ID的对话会共享记忆）

     * @param message 用户消息

     */

    public String demo01_ChatWithMemory(String chatId, String message) {

        ChatClient chatClient = getOrCreateMemoryChatClient();

        

        String response = chatClient

                .prompt()

                .user(message)

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))

                .call()

                .content();

        

        log.info("对话[{}] 用户：{}", chatId, message);

        log.info("对话[{}] AI：{}", chatId, response);

        return response;

    }



    /**

     * 示例3：清空会话记忆

     */

    public String demo03_ClearMemory(String chatId) {

        sharedMemory.clear(chatId);

        log.info("已清空会话[{}]的记忆", chatId);

        return "会话 " + chatId + " 的记忆已清空";

    }



    // ==================== 2. 流式输出（SSE） ====================



    /**

     * 示例4：流式输出

     * 

     * 返回 Flux 响应式流，实现打字机效果

     */

    public Flux<String> demo04_StreamOutput(String message) {

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        log.info("流式请求：{}", message);

        

        return chatClient

                .prompt()

                .user(message)

                .stream()

                .content()

                .doOnNext(chunk -> log.debug("流式片段：{}", chunk))

                .doOnComplete(() -> log.info("流式输出完成"));

    }



    /**

     * 示例5：流式输出 + 对话记忆

     */

    public Flux<String> demo05_StreamWithMemory(String chatId, String message) {

        ChatClient chatClient = getOrCreateMemoryChatClient();

        

        log.info("流式对话[{}]：{}", chatId, message);

        

        return chatClient

                .prompt()

                .user(message)

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))

                .stream()

                .content()

                .doOnNext(chunk -> log.debug("流式片段：{}", chunk))

                .doOnComplete(() -> log.info("流式输出完成"));

    }



    // ==================== 3. 结构化输出 ====================



    /**

     * 图书信息结构

     */

    public record BookInfo(String title, String author, String description) {}



    /**

     * 示例6：结构化输出 - 返回单个对象

     */

    public BookInfo demo06_StructuredOutput(String topic) {

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        BookInfo book = chatClient

                .prompt()

                .user("推荐一本关于 " + topic + " 的书籍，返回书名、作者和简介")

                .call()

                .entity(BookInfo.class);

        

        log.info("结构化输出 - 书籍推荐：{}", book);

        return book;

    }



    /**

     * 编程语言信息结构

     */

    public record LanguageInfo(String name, String description, String useCase) {}



    /**

     * 示例7：结构化输出 - 返回列表

     */

    public List<LanguageInfo> demo07_StructuredOutputList(int count) {

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        List<LanguageInfo> languages = chatClient

                .prompt()

                .system("返回 JSON 数组格式")

                .user("列出 " + count + " 种流行的编程语言，包含名称、简介和应用场景")

                .call()

                .entity(new org.springframework.core.ParameterizedTypeReference<List<LanguageInfo>>() {});

        

        log.info("结构化输出 - 语言列表：{}", languages);

        return languages;

    }



    /**

     * 恋爱报告结构（复杂嵌套）

     */

    public record LoveAdvice(String situation, List<String> suggestions, String summary) {}



    /**

     * 示例8：结构化输出 - 恋爱建议报告

     */

    public LoveAdvice demo08_LoveAdviceReport(String problem) {

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultSystem("你是一个恋爱专家，善于分析感情问题并给出建议")

                .build();

        

        LoveAdvice advice = chatClient

                .prompt()

                .user(problem)

                .call()

                .entity(LoveAdvice.class);

        

        log.info("恋爱建议报告：{}", advice);

        return advice;

    }



    // ==================== 4. Advisor 机制演示 ====================



    /**

     * 示例9：使用多个 Advisor

     */

    public String demo09_MultipleAdvisors(String chatId, String message) {

        // 组合多个 Advisor

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultSystem("你是一个有趣的聊天机器人")

                .defaultAdvisors(

                        MessageChatMemoryAdvisor.builder(sharedMemory).build(),

                        new MyLoggerAdvisor()

                )

                .build();

        

        String response = chatClient

                .prompt()

                .user(message)

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))

                .call()

                .content();

        

        return response;

    }

}

