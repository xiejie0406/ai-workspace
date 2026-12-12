package com.yupi.yuaiagent.demo.invoke;



import dev.langchain4j.community.model.dashscope.QwenChatModel;

import dev.langchain4j.model.chat.ChatLanguageModel;



/**

 * LangChain4j 框架调用 AI

 *

 * 使用 LangChain4j 社区提供的 DashScope 集成调用阿里云通义千问模型。

 * LangChain4j 是 LangChain（Python）的 Java 实现，提供统一的 LLM 调用抽象。

 *

 * 【LangChain4j 核心特性】

 * - 统一的 ChatLanguageModel 接口，支持 OpenAI、DashScope 等多种 LLM

 * - 简洁的 Builder 模式配置，代码优雅

 * - 支持 AI Services（声明式 AI 服务）、RAG、Agent 等高级特性

 * - 内置重试、超时、日志等功能

 *

 * 【Maven 依赖】

 * {@code

 * <dependency>

 *     <groupId>dev.langchain4j</groupId>

 *     <artifactId>langchain4j-community-dashscope</artifactId>

 *     <version>1.0.0-beta1</version>

 * </dependency>

 * }

 *

 * 【与其他调用方式对比】

 * - 比 HTTP 原生调用更简洁，无需手动构建 JSON

 * - 比官方 SDK 更通用，切换模型提供商只需更换 Builder

 * - 比 Spring AI 更轻量，不依赖 Spring 容器

 *

 * 【优化建议】

 * 1. 添加超时配置（timeout），避免长时间阻塞

 * 2. 配置重试次数（maxRetries），提高调用成功率

 * 3. 使用日志框架替代 System.out

 * 4. 可扩展为流式调用（StreamingChatLanguageModel）提升用户体验

 * 5. 添加异常处理，捕获 API 调用失败的情况

 *

 * @author 程序员鱼皮

 * @see <a href="https://docs.langchain4j.dev/">LangChain4j 官方文档</a>

 * @see <a href="https://github.com/langchain4j/langchain4j-community">LangChain4j 社区模块</a>

 */

public class LangChainAiInvoke {



    public static void main(String[] args) {

        // ==================== 构建 ChatModel ====================



        // 使用 Builder 模式构建 QwenChatModel

        // QwenChatModel 是 LangChain4j 社区提供的阿里云通义千问模型实现

        ChatLanguageModel qwenChatModel = QwenChatModel.builder()

                // API 密钥，从配置类获取

                // 【安全提示】生产环境应使用环境变量: System.getenv("DASHSCOPE_API_KEY")

                .apiKey(TestApiKey.API_KEY)

                // 模型名称，可选值：

                // - qwen-turbo: 速度快，成本低

                // - qwen-plus: 平衡性能和成本（推荐）

                // - qwen-max: 效果最好，成本最高

                .modelName("qwen-max")

                // 【优化建议】添加以下配置：

                // .timeout(Duration.ofSeconds(60))  // 设置超时时间

                // .maxRetries(3)                     // 失败重试次数

                // .temperature(0.7)                  // 回复随机性（0-1）

                // .topP(0.8)                         // 核采样参数

                .build();



        // ==================== 发送对话请求 ====================



        // 【优化建议】添加 try-catch 处理异常

        try {

            // chat() 方法是最简单的单轮对话调用

            // 输入用户消息字符串，返回 AI 回复字符串

            String answer = qwenChatModel.chat(

                    "我是程序员鱼皮，这是编程导航 codefather.cn 的 AI 超级智能体原创项目"

            );



            // 输出 AI 回复

            // 【优化建议】使用日志框架: log.info("AI 回复: {}", answer);

            System.out.println("AI 回复: " + answer);



        } catch (Exception e) {

            System.err.println("LangChain4j 调用失败: " + e.getMessage());

            e.printStackTrace();

        }



        // ==================== 扩展用法示例（注释） ====================



        /*

         * 【扩展】多轮对话示例：

         *

         * import dev.langchain4j.data.message.*;

         *

         * List<ChatMessage> messages = new ArrayList<>();

         * messages.add(new SystemMessage("你是一个编程助手"));

         * messages.add(new UserMessage("什么是 Spring Boot?"));

         *

         * Response<AiMessage> response = qwenChatModel.generate(messages);

         * String content = response.content().text();

         */



        /*

         * 【扩展】流式输出示例：

         *

         * StreamingChatLanguageModel streamingModel = QwenStreamingChatModel.builder()

         *         .apiKey(TestApiKey.API_KEY)

         *         .modelName("qwen-plus")

         *         .build();

         *

         * streamingModel.generate("你好", new StreamingResponseHandler<AiMessage>() {

         *     @Override

         *     public void onNext(String token) {

         *         System.out.print(token);  // 逐字输出

         *     }

         *     @Override

         *     public void onComplete(Response<AiMessage> response) {

         *         System.out.println("\n[完成]");

         *     }

         *     @Override

         *     public void onError(Throwable error) {

         *         error.printStackTrace();

         *     }

         * });

         */

    }

}

