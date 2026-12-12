package com.yupi.yuaiagent.demo.chatclient;



import jakarta.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.chat.client.ChatClient;

import cn.knowflow.vendor.springai.chat.model.ChatModel;

import org.springframework.stereotype.Service;



/**

 * ChatClient 基础用法示例

 * 

 * 演示 Spring AI ChatClient 的两种核心提示词用法：

 * 1. 用户提示词（User Prompt）- 用户输入的问题或指令

 * 2. 系统提示词（System Prompt）- 定义 AI 的角色、行为和约束

 * 

 * @author yupi

 */

@Service

@Slf4j

public class ChatClientBasicDemo {



    @Resource

    private ChatModel dashscopeChatModel;



    // ==================== 用户提示词示例 ====================



    /**

     * 【用户提示词 User Prompt】

     * 

     * ▶ 功能特点：

     *   - 用户提示词是用户向 AI 发送的消息/问题

     *   - 是每次对话的主要输入内容

     *   - 通过 .user() 方法设置

     * 

     * ▶ 作用：

     *   - 向 AI 提出问题或发送指令

     *   - AI 会根据用户提示词生成相应的回复

     *   - 可以是问题、任务描述、需要处理的文本等

     * 

     * ▶ 使用场景：

     *   - 问答对话："什么是 Spring Boot？"

     *   - 文本生成："写一首关于春天的诗"

     *   - 代码生成："用 Java 写一个冒泡排序"

     *   - 翻译任务："把以下内容翻译成英文：你好世界"

     * 

     * @param userMessage 用户输入的消息

     * @return AI 的回复

     */

    public String userPromptDemo(String userMessage) {

        // 1️⃣ 构建 ChatClient

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        // 2️⃣ 设置用户提示词并调用

        String response = chatClient

                .prompt()                   // 开始构建 Prompt

                .user(userMessage)          // 【核心】设置用户提示词

                .call()                     // 执行同步调用

                .content();                 // 获取文本内容

        

        log.info("【用户提示词示例】");

        log.info("用户输入: {}", userMessage);

        log.info("AI 回复: {}", response);

        

        return response;

    }



    // ==================== 系统提示词示例 ====================



    /**

     * 【系统提示词 System Prompt】

     * 

     * ▶ 功能特点：

     *   - 系统提示词用于定义 AI 的角色、行为规范和约束条件

     *   - 在对话开始前设置，影响整个对话过程

     *   - 通过 .system() 方法设置

     *   - 用户不可见，但会影响 AI 的回复风格和内容

     * 

     * ▶ 作用：

     *   - 定义 AI 角色：让 AI 扮演特定专家（如：恋爱专家、Java工程师）

     *   - 规范回复风格：控制语气（专业/幽默）、长度（简洁/详细）

     *   - 设置行为约束：限制回答范围、要求特定格式

     *   - 提供背景信息：告知 AI 当前场景或上下文

     * 

     * ▶ 使用场景：

     *   - 智能客服："你是 XX 公司的客服，只回答产品相关问题"

     *   - 代码助手："你是资深 Java 开发者，代码要有中文注释"

     *   - 角色扮演："你是一个恋爱专家，擅长分析感情问题"

     *   - 内容审核："只输出安全、正面的内容"

     * 

     * @param userMessage 用户输入的消息

     * @return AI 以恋爱专家身份的回复

     */

    public String systemPromptDemo(String userMessage) {

        // 1️⃣ 构建 ChatClient

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        // 2️⃣ 定义系统提示词（定义 AI 的角色和行为）

        String systemPrompt = """

                你是一位深耕恋爱心理领域的专家，名叫"恋爱大师"。

                

                【角色设定】

                - 拥有10年恋爱咨询经验

                - 擅长分析感情问题并给出实用建议

                - 语气温和、有同理心

                

                【行为规范】

                1. 开场先表明身份，让用户感到被理解

                2. 分析用户的情感状态（单身/恋爱/已婚）

                3. 针对性地给出3-5条具体可行的建议

                4. 建议要具体、可操作，避免空洞的鸡汤

                

                【回复格式】

                - 使用 emoji 让回答更生动

                - 重点内容用【】标注

                - 条理清晰，分点列出

                """;

        

        // 3️⃣ 同时设置系统提示词和用户提示词

        String response = chatClient

                .prompt()

                .system(systemPrompt)       // 【核心】设置系统提示词（定义角色）

                .user(userMessage)          // 设置用户提示词（用户问题）

                .call()

                .content();

        

        log.info("【系统提示词示例】");

        log.info("系统提示词: 恋爱专家角色");

        log.info("用户输入: {}", userMessage);

        log.info("AI 回复: {}", response);

        

        return response;

    }



    // ==================== 两者对比 ====================



    /**

     * 【对比演示】同一问题，有无系统提示词的区别

     * 

     * 演示系统提示词如何影响 AI 的回复风格和内容

     * 

     * @param userMessage 用户输入的消息

     */

    public void compareDemo(String userMessage) {

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        // 方式1：仅用户提示词（AI 以默认角色回复）

        String responseWithoutSystem = chatClient

                .prompt()

                .user(userMessage)          // 只有用户提示词

                .call()

                .content();

        

        // 方式2：系统提示词 + 用户提示词（AI 以专家角色回复）

        String responseWithSystem = chatClient

                .prompt()

                .system("你是一个幽默的程序员，喜欢用编程梗来解释问题")  // 系统提示词

                .user(userMessage)          // 用户提示词

                .call()

                .content();

        

        log.info("========== 对比演示 ==========");

        log.info("用户问题: {}", userMessage);

        log.info("");

        log.info("【无系统提示词】AI 回复:");

        log.info("{}", responseWithoutSystem);

        log.info("");

        log.info("【有系统提示词-幽默程序员】AI 回复:");

        log.info("{}", responseWithSystem);

        log.info("==============================");

    }

}

