package com.yupi.yuaiagent.demo.invoke;



import jakarta.annotation.Resource;

import cn.knowflow.vendor.springai.chat.messages.AssistantMessage;

import cn.knowflow.vendor.springai.chat.model.ChatModel;

import cn.knowflow.vendor.springai.chat.prompt.Prompt;

import org.springframework.boot.CommandLineRunner;

import org.springframework.stereotype.Component;



/**

 * Spring AI 框架调用阿里云大模型（DashScope）

 *

 * 使用 Spring AI 框架调用阿里云 DashScope 服务，这是本项目推荐的主要调用方式。

 * Spring AI 是 Spring 官方推出的 AI 集成框架，与 Spring 生态无缝融合。

 *

 * 【Spring AI 核心优势】

 * - Spring 原生集成 - 自动配置、依赖注入、AOP 等特性开箱即用

 * - 统一抽象层 - ChatModel 接口抽象，切换 AI 提供商无需改业务代码

 * - Advisor 模式 - 支持日志、记忆、RAG 等功能的链式扩展

 * - 流式支持 - 原生支持 SSE 流式响应

 * - 生态丰富 - 支持 OpenAI、Azure、DashScope 等多种提供商

 *

 * 【配置方式（application.yml）】

 * {@code

 * spring:

 *   ai:

 *     dashscope:

 *       api-key: ${DASHSCOPE_API_KEY}

 *       chat:

 *         options:

 *           model: qwen-plus

 *           temperature: 0.7

 * }

 *

 * 【Maven 依赖】

 * {@code

 * <dependency>

 *     <groupId>cn.knowflow.vendor.alibabaai</groupId>

 *     <artifactId>spring-ai-alibaba-starter</artifactId>

 *     <version>1.0.0.2</version>

 * </dependency>

 * }

 *

 * 【与其他调用方式对比】

 * 特性对比：

 * - Spring 集成: Spring AI(原生支持) vs 官方 SDK(需手动) vs LangChain4j(需适配)

 * - 依赖注入: Spring AI(自动) vs 官方 SDK(手动) vs LangChain4j(手动)

 * - 切换提供商: Spring AI(改配置) vs 官方 SDK(改代码) vs LangChain4j(改 Builder)

 * - Advisor 扩展: Spring AI(支持) vs 官方 SDK(不支持) vs LangChain4j(部分)

 *

 * 【优化建议】

 * 1. 使用 @Qualifier("dashscopeChatModel") 明确指定 Bean，避免多 ChatModel 冲突

 * 2. throws Exception 范围过大，建议捕获具体异常类型

 * 3. 使用日志框架替代 System.out

 * 4. 可与其他 Invoke 类抽取公共基类，减少代码重复

 * 5. 添加 @ConditionalOnProperty 控制是否启用

 *

 * @author 程序员鱼皮

 * @see <a href="https://docs.spring.io/spring-ai/reference/">Spring AI 官方文档</a>

 * @see <a href="https://github.com/alibaba/spring-ai-alibaba">Spring AI Alibaba</a>

 */

// 取消 @Component 注释后，Spring Boot 启动时会自动执行 run 方法

// 【优化建议】使用 @ConditionalOnProperty 控制是否启用

// @ConditionalOnProperty(name = "demo.dashscope.enabled", havingValue = "true")

//@Component

public class SpringAiAiInvoke implements CommandLineRunner {



    /**

     * DashScope ChatModel Bean

     *

     * <p>由 Spring AI Alibaba Starter 自动配置注入。

     * Bean 名称为 "dashscopeChatModel"，通过 application.yml 中的配置初始化。</p>

     *

     * <p>如果项目中存在多个 ChatModel 实现，需要使用 @Qualifier 注解明确指定要注入的 Bean。</p>

     *

     * 【优化建议】添加 @Qualifier 明确指定 Bean

     * @Qualifier("dashscopeChatModel")

     */

    @Resource

    private ChatModel dashscopeChatModel;



    /**

     * Spring Boot 启动后自动执行的方法

     *

     * <p>实现 CommandLineRunner 接口，在 Spring 容器初始化完成后自动调用。

     * 执行顺序可通过 @Order 注解控制。</p>

     *

     * @param args 命令行参数

     * @throws Exception 调用过程中的异常（【优化建议】应捕获具体异常类型）

     */

    @Override

    public void run(String... args) throws Exception {

        // 【优化建议】添加 try-catch 处理异常

        try {

            // ==================== 发送对话请求 ====================



            // 使用 Prompt 封装用户输入

            // Prompt 是 Spring AI 的核心类，支持：

            // - 单条消息（如本例）

            // - 多条消息（系统消息 + 用户消息）

            // - 自定义参数（temperature、topP 等）

            Prompt prompt = new Prompt("你好，我是鱼皮");



            // 调用 DashScope 模型

            // call() - 同步调用，等待完整响应

            // stream() - 流式调用，返回 Flux<ChatResponse>

            AssistantMessage assistantMessage = dashscopeChatModel.call(prompt)

                    .getResult()   // 获取第一个生成结果（通常只有一个）

                    .getOutput();  // 获取输出的 AssistantMessage



            // 输出 AI 回复

            // getText() 获取纯文本内容

            // 【优化建议】使用日志框架: log.info("DashScope 回复: {}", assistantMessage.getText());

            System.out.println("DashScope 回复: " + assistantMessage.getText());



        } catch (Exception e) {

            // 【优化建议】细化异常处理

            // - WebClientResponseException: API 错误响应

            // - ResourceAccessException: 网络连接问题

            System.err.println("DashScope 调用失败: " + e.getMessage());

            System.err.println("请检查：");

            System.err.println("  1. API Key 是否正确配置");

            System.err.println("  2. 网络是否可访问 DashScope 服务");

            e.printStackTrace();

        }

    }



    // ==================== 扩展用法示例（注释） ====================



    /*

     * 【扩展】带系统提示词的对话：

     *

     * import cn.knowflow.vendor.springai.chat.messages.*;

     *

     * List<Message> messages = List.of(

     *     new SystemMessage("你是一个专业的 Java 编程助手，请用简洁专业的语言回答问题"),

     *     new UserMessage("什么是 Spring Boot?")

     * );

     * Prompt prompt = new Prompt(messages);

     * String response = dashscopeChatModel.call(prompt).getResult().getOutput().getText();

     */



    /*

     * 【扩展】使用 ChatClient（推荐的高级 API）：

     *

     * import cn.knowflow.vendor.springai.chat.client.ChatClient;

     *

     * @Resource

     * private ChatClient.Builder chatClientBuilder;

     *

     * ChatClient chatClient = chatClientBuilder

     *     .defaultSystem("你是一个编程助手")

     *     .build();

     *

     * String response = chatClient.prompt()

     *     .user("什么是 Spring AI?")

     *     .call()

     *     .content();

     */



    /*

     * 【扩展】流式输出（SSE）：

     *

     * import reactor.core.publisher.Flux;

     * import cn.knowflow.vendor.springai.chat.model.ChatResponse;

     *

     * Flux<ChatResponse> stream = dashscopeChatModel.stream(new Prompt("你好"));

     * stream.subscribe(response -> {

     *     String content = response.getResult().getOutput().getText();

     *     System.out.print(content);  // 逐字输出

     * });

     */



    /*

     * 【扩展】使用 Advisor 增强功能：

     *

     * import cn.knowflow.vendor.springai.chat.client.ChatClient;

     * import cn.knowflow.vendor.springai.chat.client.advisor.*;

     *

     * ChatClient chatClient = chatClientBuilder

     *     .defaultAdvisors(

     *         new MessageChatMemoryAdvisor(chatMemory),  // 对话记忆

     *         new QuestionAnswerAdvisor(vectorStore)     // RAG 增强

     *     )

     *     .build();

     */



    /*

     * 【扩展】自定义模型参数：

     *

     * import cn.knowflow.vendor.alibabaai.dashscope.chat.DashScopeChatOptions;

     *

     * DashScopeChatOptions options = DashScopeChatOptions.builder()

     *     .withModel("qwen-max")

     *     .withTemperature(0.7)

     *     .withTopP(0.8)

     *     .build();

     * Prompt prompt = new Prompt("你好", options);

     */

}

