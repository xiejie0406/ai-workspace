package com.yupi.yuaiagent.demo.chatclient;



import jakarta.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.chat.client.ChatClient;

import cn.knowflow.vendor.springai.chat.client.ChatClientMessageAggregator;

import cn.knowflow.vendor.springai.chat.client.ChatClientRequest;

import cn.knowflow.vendor.springai.chat.client.ChatClientResponse;

import cn.knowflow.vendor.springai.chat.client.advisor.MessageChatMemoryAdvisor;

import cn.knowflow.vendor.springai.chat.client.advisor.api.CallAdvisor;

import cn.knowflow.vendor.springai.chat.client.advisor.api.CallAdvisorChain;

import cn.knowflow.vendor.springai.chat.client.advisor.api.StreamAdvisor;

import cn.knowflow.vendor.springai.chat.client.advisor.api.StreamAdvisorChain;

import cn.knowflow.vendor.springai.chat.memory.ChatMemory;

import cn.knowflow.vendor.springai.chat.memory.InMemoryChatMemoryRepository;

import cn.knowflow.vendor.springai.chat.memory.MessageWindowChatMemory;

import cn.knowflow.vendor.springai.chat.model.ChatModel;

import cn.knowflow.vendor.springai.chat.model.ChatResponse;

import cn.knowflow.vendor.springai.chat.prompt.Prompt;

import org.springframework.stereotype.Component;

import reactor.core.publisher.Flux;



import java.util.List;



/**

 * ==============================================

 * 项目实际代码整合 - ChatClient 与 Advisor 完整实现

 * ==============================================

 * 

 * 本文件整合了项目中以下实际代码，便于学习：

 * 

 * 1. LoveApp.java - ChatClient 的使用示例

 * 2. MyLoggerAdvisor.java - 自定义日志 Advisor

 * 3. ReReadingAdvisor.java - 自定义 Re2 推理增强 Advisor

 * 

 * 源代码位置：

 * - src/main/java/com/yupi/yuaiagent/app/LoveApp.java

 * - src/main/java/com/yupi/yuaiagent/advisor/MyLoggerAdvisor.java

 * - src/main/java/com/yupi/yuaiagent/advisor/ReReadingAdvisor.java

 * 

 * @author yupi

 */

@Component

@Slf4j

public class ChatClientAdvisorDemo {



    // ==============================================

    // 第一部分：自定义 Advisor 实现

    // ==============================================



    /**

     * 【MyLoggerAdvisor 源码】

     * 

     * 自定义日志 Advisor

     * 功能：打印 info 级别日志、只输出单次用户提示词和 AI 回复的文本

     * 

     * 源代码：src/main/java/com/yupi/yuaiagent/advisor/MyLoggerAdvisor.java

     */

    @Slf4j

    public static class MyLoggerAdvisor implements CallAdvisor, StreamAdvisor {



        @Override

        public String getName() {

            return this.getClass().getSimpleName();

        }



        @Override

        public int getOrder() {

            return 0;

        }



        private ChatClientRequest before(ChatClientRequest request) {

            log.info("AI Request: {}", request.prompt());

            return request;

        }



        private void observeAfter(ChatClientResponse chatClientResponse) {

            log.info("AI Response: {}", chatClientResponse.chatResponse().getResult().getOutput().getText());

        }



        @Override

        public ChatClientResponse adviseCall(ChatClientRequest chatClientRequest, CallAdvisorChain chain) {

            chatClientRequest = before(chatClientRequest);

            ChatClientResponse chatClientResponse = chain.nextCall(chatClientRequest);

            observeAfter(chatClientResponse);

            return chatClientResponse;

        }



        @Override

        public Flux<ChatClientResponse> adviseStream(ChatClientRequest chatClientRequest, StreamAdvisorChain chain) {

            chatClientRequest = before(chatClientRequest);

            Flux<ChatClientResponse> chatClientResponseFlux = chain.nextStream(chatClientRequest);

            return (new ChatClientMessageAggregator()).aggregateChatClientResponse(chatClientResponseFlux, this::observeAfter);

        }

    }



    /**

     * 【ReReadingAdvisor 源码】

     * 

     * 自定义 Re2 Advisor

     * 功能：可提高大型语言模型的推理能力

     * 原理：让 AI 重新阅读问题，提升理解和推理能力

     * 

     * 源代码：src/main/java/com/yupi/yuaiagent/advisor/ReReadingAdvisor.java

     */

    public static class ReReadingAdvisor implements CallAdvisor, StreamAdvisor {



        /**

         * 执行请求前，改写 Prompt

         *

         * @param chatClientRequest

         * @return

         */

        private ChatClientRequest before(ChatClientRequest chatClientRequest) {

            String userText = chatClientRequest.prompt().getUserMessage().getText();

            // 添加上下文参数

            chatClientRequest.context().put("re2_input_query", userText);

            // 修改用户提示词

            String newUserText = """

                    %s

                    Read the question again: %s

                    """.formatted(userText, userText);

            Prompt newPrompt = chatClientRequest.prompt().augmentUserMessage(newUserText);

            return new ChatClientRequest(newPrompt, chatClientRequest.context());

        }



        @Override

        public ChatClientResponse adviseCall(ChatClientRequest chatClientRequest, CallAdvisorChain chain) {

            return chain.nextCall(this.before(chatClientRequest));

        }



        @Override

        public Flux<ChatClientResponse> adviseStream(ChatClientRequest chatClientRequest, StreamAdvisorChain chain) {

            return chain.nextStream(this.before(chatClientRequest));

        }



        @Override

        public int getOrder() {

            return 0;

        }



        @Override

        public String getName() {

            return this.getClass().getSimpleName();

        }

    }



    // ==============================================

    // 第二部分：LoveApp 完整实现

    // ==============================================



    /**

     * 以下代码来自：src/main/java/com/yupi/yuaiagent/app/LoveApp.java

     */



    @Resource

    private ChatModel dashscopeChatModel;



    private ChatClient chatClient;



    /**

     * 系统提示词（定义 AI 角色）

     */

    private static final String SYSTEM_PROMPT = "扮演深耕恋爱心理领域的专家。开场向用户表明身份，告知用户可倾诉恋爱难题。" +

            "围绕单身、恋爱、已婚三种状态提问：单身状态询问社交圈拓展及追求心仪对象的困扰；" +

            "恋爱状态询问沟通、习惯差异引发的矛盾；已婚状态询问家庭责任与亲属关系处理的问题。" +

            "引导用户详述事情经过、对方反应及自身想法，以便给出专属解决方案。";



    /**

     * 对话记忆存储

     */

    private MessageWindowChatMemory chatMemory;



    /**

     * 初始化 ChatClient

     * 

     * 【关键代码】展示如何配置 ChatClient + Advisor

     */

    public void initChatClient() {

        // 1. 初始化基于内存的对话记忆

        chatMemory = MessageWindowChatMemory.builder()

                .chatMemoryRepository(new InMemoryChatMemoryRepository())

                .maxMessages(20)  // 最多保留20条消息（滑动窗口）

                .build();



        // 2. 构建 ChatClient

        chatClient = ChatClient.builder(dashscopeChatModel)

                // 设置默认系统提示词

                .defaultSystem(SYSTEM_PROMPT)

                // 设置默认 Advisor 链

                .defaultAdvisors(

                        // Advisor 1: 对话记忆（内置）

                        MessageChatMemoryAdvisor.builder(chatMemory).build(),

                        // Advisor 2: 自定义日志（可按需开启）

                        new MyLoggerAdvisor()

                        // Advisor 3: 自定义推理增强（可按需开启）

                        // , new ReReadingAdvisor()

                )

                .build();

    }



    /**

     * AI 基础对话（支持多轮对话记忆）

     *

     * @param message 用户消息

     * @param chatId  会话ID

     * @return AI 回复

     */

    public String doChat(String message, String chatId) {

        // 确保 ChatClient 已初始化

        if (chatClient == null) {

            initChatClient();

        }



        ChatResponse chatResponse = chatClient

                .prompt()

                .user(message)

                // 通过 Advisor 参数传递会话ID

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))

                .call()

                .chatResponse();



        String content = chatResponse.getResult().getOutput().getText();

        log.info("content: {}", content);

        return content;

    }



    /**

     * AI 基础对话（支持多轮对话记忆，SSE 流式传输）

     *

     * @param message 用户消息

     * @param chatId  会话ID

     * @return 流式响应

     */

    public Flux<String> doChatByStream(String message, String chatId) {

        // 确保 ChatClient 已初始化

        if (chatClient == null) {

            initChatClient();

        }



        return chatClient

                .prompt()

                .user(message)

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))

                .stream()

                .content();

    }



    /**

     * 恋爱报告结构化输出

     */

    record LoveReport(String title, List<String> suggestions) {

    }



    /**

     * AI 恋爱报告功能（实战结构化输出）

     *

     * @param message 用户消息

     * @param chatId  会话ID

     * @return 恋爱报告

     */

    public LoveReport doChatWithReport(String message, String chatId) {

        // 确保 ChatClient 已初始化

        if (chatClient == null) {

            initChatClient();

        }



        LoveReport loveReport = chatClient

                .prompt()

                // 临时覆盖系统提示词，要求生成报告

                .system(SYSTEM_PROMPT + "每次对话后都要生成恋爱结果，标题为{用户名}的恋爱报告，内容为建议列表")

                .user(message)

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))

                .call()

                // 关键：使用 .entity() 方法实现结构化输出

                .entity(LoveReport.class);



        log.info("loveReport: {}", loveReport);

        return loveReport;

    }



    // ==============================================

    // 第三部分：使用示例

    // ==============================================



    /**

     * 【示例1】基础对话测试

     */

    public void example_BasicChat() {

        String chatId = "test-session-001";



        // 第1轮对话

        String response1 = doChat("你好，我是小明", chatId);

        log.info("第1轮: {}", response1);



        // 第2轮对话（AI 应该记住"小明"）

        String response2 = doChat("我叫什么名字？", chatId);

        log.info("第2轮: {}", response2);

    }



    /**

     * 【示例2】结构化输出测试

     */

    public void example_StructuredOutput() {

        String chatId = "test-session-002";



        LoveReport report = doChatWithReport(

                "我是程序员，喜欢一个女生但不知道怎么表白",

                chatId

        );



        log.info("报告标题: {}", report.title());

        log.info("建议列表: {}", report.suggestions());

    }



    /**

     * 【示例3】仅使用自定义 Advisor

     */

    public String example_CustomAdvisorOnly(String message) {

        // 直接创建新的 ChatClient，仅使用指定的 Advisor

        ChatClient customClient = ChatClient.builder(dashscopeChatModel)

                .defaultSystem("你是一个编程助手")

                .defaultAdvisors(

                        // 只使用日志 Advisor

                        new MyLoggerAdvisor(),

                        // 使用 Re2 推理增强

                        new ReReadingAdvisor()

                )

                .build();



        return customClient

                .prompt()

                .user(message)

                .call()

                .content();

    }



    /**

     * 【示例4】动态添加 Advisor

     */

    public String example_DynamicAdvisor(String message, String chatId, boolean enableRe2) {

        // 确保 ChatClient 已初始化

        if (chatClient == null) {

            initChatClient();

        }



        // 根据条件选择是否添加 Re2 Advisor

        if (enableRe2) {

            return chatClient

                    .prompt()

                    .user(message)

                    .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))

                    .advisors(new ReReadingAdvisor())  // 动态添加 Re2 Advisor

                    .call()

                    .content();

        } else {

            return chatClient

                    .prompt()

                    .user(message)

                    .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))

                    .call()

                    .content();

        }

    }

}

