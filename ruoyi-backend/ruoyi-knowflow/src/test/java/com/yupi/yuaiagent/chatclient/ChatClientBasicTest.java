package com.yupi.yuaiagent.chatclient;



import jakarta.annotation.Resource;

import org.junit.jupiter.api.Test;

import cn.knowflow.vendor.springai.chat.client.ChatClient;

import cn.knowflow.vendor.springai.chat.model.ChatModel;

import cn.knowflow.vendor.springai.chat.model.ChatResponse;

import org.springframework.boot.test.context.SpringBootTest;



/**

 * ChatClient 基础用法测试

 * 

 * 本测试类演示 ChatClient 的基本使用方式，适合初学者学习

 * 

 * @author yupi

 */

@SpringBootTest

public class ChatClientBasicTest {



    @Resource

    private ChatModel dashscopeChatModel;



    // ==================== 1. 最简单的调用方式 ====================



    /**

     * 示例1：最简单的 ChatClient 调用

     * 

     * 流程：创建 ChatClient -> 发送消息 -> 获取响应

     */

    @Test

    void test01_SimpleCall() {

        // 1️⃣ 通过 ChatModel 构建 ChatClient

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        // 2️⃣ 发送消息并获取响应（最简形式）

        String response = chatClient

                .prompt()           // 开始构建 Prompt

                .user("你好，请用一句话介绍你自己")  // 设置用户消息

                .call()             // 执行调用

                .content();         // 直接获取文本内容

        

        System.out.println("AI 回复: " + response);

    }



    /**

     * 示例2：获取完整的 ChatResponse 对象

     * 

     * ChatResponse 包含更多信息，如 token 使用量、模型信息等

     */

    @Test

    void test02_GetChatResponse() {

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        // 获取完整的 ChatResponse 对象

        ChatResponse chatResponse = chatClient

                .prompt()

                .user("1 + 1 等于多少？")

                .call()

                .chatResponse();  // 获取完整响应对象

        

        // 从 ChatResponse 中提取信息

        String content = chatResponse.getResult().getOutput().getText();

        System.out.println("AI 回复内容: " + content);

        

        // 获取元数据（如 token 使用量）

        if (chatResponse.getMetadata() != null) {

            System.out.println("响应元数据: " + chatResponse.getMetadata());

        }

    }



    // ==================== 2. 设置系统提示词 ====================



    /**

     * 示例3：设置系统提示词（System Prompt）

     * 

     * 系统提示词用于定义 AI 的角色和行为

     */

    @Test

    void test03_WithSystemPrompt() {

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        String response = chatClient

                .prompt()

                .system("你是一个专业的 Java 程序员，回答要简洁专业，代码用中文注释")

                .user("什么是 Spring Boot？")

                .call()

                .content();

        

        System.out.println("AI 回复: " + response);

    }



    /**

     * 示例4：多行系统提示词（使用 Text Block）

     */

    @Test

    void test04_MultiLineSystemPrompt() {

        // 定义详细的系统提示词

        String systemPrompt = """

                你是一个友好的编程助手，需要遵循以下规则：

                1. 回答要简洁明了

                2. 代码示例要有中文注释

                3. 如果不确定，要诚实说明

                4. 适当使用 emoji 让回答更生动

                """;

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        String response = chatClient

                .prompt()

                .system(systemPrompt)

                .user("如何用 Java 写一个 Hello World？")

                .call()

                .content();

        

        System.out.println("AI 回复: " + response);

    }



    // ==================== 3. 默认配置 ====================



    /**

     * 示例5：使用默认系统提示词

     * 

     * 在构建 ChatClient 时设置默认值，后续调用自动应用

     */

    @Test

    void test05_DefaultSystemPrompt() {

        // 构建时设置默认系统提示词

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultSystem("你是一个古诗词专家，擅长解读古诗词的含义")

                .build();

        

        // 调用时无需再设置系统提示词

        String response1 = chatClient

                .prompt()

                .user("解读一下'床前明月光'")

                .call()

                .content();

        System.out.println("第一次调用: " + response1);

        

        // 再次调用，默认系统提示词仍然生效

        String response2 = chatClient

                .prompt()

                .user("再解读一下'举头望明月'")

                .call()

                .content();

        System.out.println("第二次调用: " + response2);

    }



    /**

     * 示例6：覆盖默认系统提示词

     * 

     * 调用时可以临时覆盖默认配置

     */

    @Test

    void test06_OverrideDefaultSystem() {

        // 设置默认为古诗词专家

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultSystem("你是一个古诗词专家")

                .build();

        

        // 临时覆盖为数学老师

        String response = chatClient

                .prompt()

                .system("你是一个数学老师，只回答数学问题")  // 覆盖默认系统提示词

                .user("1 + 1 等于多少？")

                .call()

                .content();

        

        System.out.println("AI 回复: " + response);

    }



    // ==================== 4. 多轮对话基础 ====================



    /**

     * 示例7：模拟多轮对话（无记忆）

     * 

     * 注意：这个例子中 AI 不会记住之前的对话

     */

    @Test

    void test07_MultiTurnWithoutMemory() {

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        // 第一轮对话

        String response1 = chatClient

                .prompt()

                .user("我叫小明")

                .call()

                .content();

        System.out.println("第一轮: " + response1);

        

        // 第二轮对话 - AI 不会记住你叫小明

        String response2 = chatClient

                .prompt()

                .user("我叫什么名字？")  // AI 无法回答，因为没有记忆

                .call()

                .content();

        System.out.println("第二轮: " + response2);

        // AI 会回答：不知道你的名字

    }



}

