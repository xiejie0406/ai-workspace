package com.yupi.yuaiagent.chatclient;



import com.yupi.yuaiagent.advisor.MyLoggerAdvisor;

import jakarta.annotation.Resource;

import org.junit.jupiter.api.Test;

import cn.knowflow.vendor.springai.chat.client.ChatClient;

import cn.knowflow.vendor.springai.chat.client.advisor.MessageChatMemoryAdvisor;

import cn.knowflow.vendor.springai.chat.memory.ChatMemory;

import cn.knowflow.vendor.springai.chat.memory.InMemoryChatMemoryRepository;

import cn.knowflow.vendor.springai.chat.memory.MessageWindowChatMemory;

import cn.knowflow.vendor.springai.chat.model.ChatModel;

import cn.knowflow.vendor.springai.chat.model.ChatResponse;

import org.springframework.boot.test.context.SpringBootTest;

import reactor.core.publisher.Flux;



import java.util.List;

import java.util.UUID;

import java.util.concurrent.CountDownLatch;

import java.util.concurrent.TimeUnit;



/**

 * ChatClient 进阶用法测试

 * 

 * 本测试类演示 ChatClient 的高级特性：

 * - 对话记忆

 * - 流式输出

 * - 结构化输出

 * - Advisor 机制

 * 

 * @author yupi

 */

@SpringBootTest

public class ChatClientAdvancedTest {



    @Resource

    private ChatModel dashscopeChatModel;



    // ==================== 1. 对话记忆（多轮对话） ====================



    /**

     * 示例1：使用对话记忆实现多轮对话

     * 

     * MessageChatMemoryAdvisor 会自动管理对话历史

     */

    @Test

    void test01_ChatWithMemory() {

        // 1️⃣ 创建对话记忆存储（基于内存）

        MessageWindowChatMemory chatMemory = MessageWindowChatMemory.builder()

                .chatMemoryRepository(new InMemoryChatMemoryRepository())

                .maxMessages(10)  // 最多保留 10 条消息

                .build();

        

        // 2️⃣ 构建带记忆功能的 ChatClient

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultAdvisors(

                        MessageChatMemoryAdvisor.builder(chatMemory).build()

                )

                .build();

        

        // 3️⃣ 生成唯一的会话 ID

        String chatId = UUID.randomUUID().toString();

        

        // 第一轮：自我介绍

        String response1 = chatClient

                .prompt()

                .user("你好，我叫小明，我是一个程序员")

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))

                .call()

                .content();

        System.out.println("第一轮: " + response1);

        

        // 第二轮：询问另一半

        String response2 = chatClient

                .prompt()

                .user("我的另一半叫小红，她是设计师")

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))

                .call()

                .content();

        System.out.println("第二轮: " + response2);

        

        // 第三轮：测试记忆 - AI 应该记得之前的信息

        String response3 = chatClient

                .prompt()

                .user("请问我叫什么？我的另一半叫什么？")

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))

                .call()

                .content();

        System.out.println("第三轮（测试记忆）: " + response3);

        // 预期：AI 会回答 "你叫小明，你的另一半叫小红"

    }



    /**

     * 示例2：不同会话 ID 的对话是隔离的

     */

    @Test

    void test02_IsolatedConversations() {

        MessageWindowChatMemory chatMemory = MessageWindowChatMemory.builder()

                .chatMemoryRepository(new InMemoryChatMemoryRepository())

                .maxMessages(10)

                .build();

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())

                .build();

        

        // 会话 A

        String chatIdA = "conversation-A";

        chatClient.prompt()

                .user("我叫张三")

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatIdA))

                .call()

                .content();

        

        // 会话 B（不同的会话 ID）

        String chatIdB = "conversation-B";

        chatClient.prompt()

                .user("我叫李四")

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatIdB))

                .call()

                .content();

        

        // 在会话 A 中询问姓名

        String responseA = chatClient.prompt()

                .user("我叫什么名字？")

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatIdA))

                .call()

                .content();

        System.out.println("会话 A: " + responseA);  // 应该回答：张三

        

        // 在会话 B 中询问姓名

        String responseB = chatClient.prompt()

                .user("我叫什么名字？")

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatIdB))

                .call()

                .content();

        System.out.println("会话 B: " + responseB);  // 应该回答：李四

    }



    // ==================== 2. 流式输出（SSE） ====================



    /**

     * 示例3：基本的流式输出

     * 

     * 模拟打字机效果，内容逐字输出

     */

    @Test

    void test03_StreamOutput() throws InterruptedException {

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        // 使用 CountDownLatch 等待流完成

        CountDownLatch latch = new CountDownLatch(1);

        

        System.out.println("=== 流式输出开始 ===");

        

        // 使用 stream() 方法获取响应式流

        Flux<String> flux = chatClient

                .prompt()

                .user("用 3 句话介绍 Java 编程语言")

                .stream()           // 流式调用

                .content();         // 获取内容流

        

        // 订阅流，处理每个片段

        flux.subscribe(

                chunk -> System.out.print(chunk),        // 每收到一个片段就输出

                error -> {

                    System.err.println("错误: " + error.getMessage());

                    latch.countDown();

                },

                () -> {

                    System.out.println("\n=== 流式输出结束 ===");

                    latch.countDown();

                }

        );

        

        // 等待流完成（最多 60 秒）

        latch.await(60, TimeUnit.SECONDS);

    }



    /**

     * 示例4：流式输出 + 收集完整内容

     */

    @Test

    void test04_StreamAndCollect() throws InterruptedException {

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        CountDownLatch latch = new CountDownLatch(1);

        StringBuilder fullContent = new StringBuilder();

        

        chatClient

                .prompt()

                .user("用一句话解释什么是人工智能")

                .stream()

                .content()

                .subscribe(

                        chunk -> {

                            System.out.print(chunk);  // 实时输出

                            fullContent.append(chunk); // 同时收集

                        },

                        error -> latch.countDown(),

                        () -> {

                            System.out.println("\n\n完整内容: " + fullContent);

                            latch.countDown();

                        }

                );

        

        latch.await(60, TimeUnit.SECONDS);

    }



    // ==================== 3. 结构化输出 ====================



    /**

     * 示例5：返回单个 Java 对象

     */

    @Test

    void test05_StructuredOutputSingle() {

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        // 定义返回结构（使用内部 record）

        record BookInfo(String title, String author, int year) {}

        

        BookInfo book = chatClient

                .prompt()

                .user("推荐一本经典的 Java 编程书籍，返回书名、作者和出版年份")

                .call()

                .entity(BookInfo.class);  // 关键：指定返回类型

        

        System.out.println("书名: " + book.title());

        System.out.println("作者: " + book.author());

        System.out.println("年份: " + book.year());

    }



    /**

     * 示例6：返回列表对象

     */

    @Test

    void test06_StructuredOutputList() {

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        // 定义单个项目的结构

        record ProgrammingLanguage(String name, String description, String useCase) {}

        

        // 使用 ParameterizedTypeReference 获取列表

        List<ProgrammingLanguage> languages = chatClient

                .prompt()

                .system("返回 JSON 数组格式")

                .user("列出 3 种流行的编程语言，包含名称、简介和应用场景")

                .call()

                .entity(new org.springframework.core.ParameterizedTypeReference<List<ProgrammingLanguage>>() {});

        

        System.out.println("共获取到 " + languages.size() + " 种语言:");

        for (ProgrammingLanguage lang : languages) {

            System.out.println("- " + lang.name() + ": " + lang.description());

        }

    }



    /**

     * 示例7：复杂嵌套结构

     */

    @Test

    void test07_NestedStructuredOutput() {

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        // 定义嵌套结构

        record Address(String city, String country) {}

        record Person(String name, int age, Address address) {}

        

        Person person = chatClient

                .prompt()

                .user("虚构一个程序员的信息，包含姓名、年龄和地址（城市和国家）")

                .call()

                .entity(Person.class);

        

        System.out.println("姓名: " + person.name());

        System.out.println("年龄: " + person.age());

        System.out.println("城市: " + person.address().city());

        System.out.println("国家: " + person.address().country());

    }



    // ==================== 4. 自定义 Advisor ====================



    /**

     * 示例8：使用自定义日志 Advisor

     */

    @Test

    void test08_CustomAdvisor() {

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultAdvisors(new MyLoggerAdvisor())  // 添加自定义日志 Advisor

                .build();

        

        String response = chatClient

                .prompt()

                .user("你好")

                .call()

                .content();

        

        System.out.println("最终响应: " + response);

        // 查看控制台，MyLoggerAdvisor 会打印请求和响应日志

    }



    /**

     * 示例9：组合多个 Advisor

     */

    @Test

    void test09_MultipleAdvisors() {

        // 创建记忆

        MessageWindowChatMemory chatMemory = MessageWindowChatMemory.builder()

                .chatMemoryRepository(new InMemoryChatMemoryRepository())

                .maxMessages(10)

                .build();

        

        // 组合多个 Advisor

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultAdvisors(

                        MessageChatMemoryAdvisor.builder(chatMemory).build(), // 记忆

                        new MyLoggerAdvisor()  // 日志

                )

                .build();

        

        String chatId = UUID.randomUUID().toString();

        

        String response = chatClient

                .prompt()

                .user("我叫测试用户")

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))

                .call()

                .content();

        

        System.out.println("响应: " + response);

    }



    // ==================== 5. Advisor 参数传递 ====================



    /**

     * 示例10：通过 Advisor 传递参数

     */

    @Test

    void test10_AdvisorParams() {

        MessageWindowChatMemory chatMemory = MessageWindowChatMemory.builder()

                .chatMemoryRepository(new InMemoryChatMemoryRepository())

                .maxMessages(10)

                .build();

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())

                .build();

        

        // 使用 Lambda 表达式传递 Advisor 参数

        String response = chatClient

                .prompt()

                .user("你好")

                .advisors(spec -> spec

                        .param(ChatMemory.CONVERSATION_ID, "my-session-123")

                        // 可以传递更多自定义参数

                        .param("customParam", "customValue")

                )

                .call()

                .content();

        

        System.out.println("响应: " + response);

    }



    // ==================== 6. 流式 + 记忆 组合 ====================



    /**

     * 示例11：流式输出 + 对话记忆

     */

    @Test

    void test11_StreamWithMemory() throws InterruptedException {

        MessageWindowChatMemory chatMemory = MessageWindowChatMemory.builder()

                .chatMemoryRepository(new InMemoryChatMemoryRepository())

                .maxMessages(10)

                .build();

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())

                .build();

        

        String chatId = UUID.randomUUID().toString();

        CountDownLatch latch = new CountDownLatch(1);

        

        // 第一轮：流式输出

        System.out.println("=== 第一轮 ===");

        chatClient

                .prompt()

                .user("我叫小明，记住我的名字")

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))

                .stream()

                .content()

                .doOnComplete(() -> System.out.println())

                .blockLast();  // 阻塞等待完成

        

        // 第二轮：测试记忆

        System.out.println("\n=== 第二轮（测试记忆） ===");

        chatClient

                .prompt()

                .user("我叫什么名字？")

                .advisors(spec -> spec.param(ChatMemory.CONVERSATION_ID, chatId))

                .stream()

                .content()

                .doOnNext(System.out::print)

                .doOnComplete(() -> {

                    System.out.println();

                    latch.countDown();

                })

                .subscribe();

        

        latch.await(60, TimeUnit.SECONDS);

    }

}

