package com.yupi.yuaiagent.demo.chatclient;



import jakarta.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.chat.client.ChatClient;

import cn.knowflow.vendor.springai.chat.model.ChatModel;

import cn.knowflow.vendor.springai.support.ToolCallbacks;

import cn.knowflow.vendor.springai.tool.ToolCallback;

import org.springframework.stereotype.Service;



/**

 * ChatClient 工具调用示例

 * 

 * 演示如何让 AI 调用 Java 方法（Function Calling）

 * 

 * @author yupi

 */

@Service

@Slf4j

public class ChatClientToolsDemo {



    @Resource

    private ChatModel dashscopeChatModel;



    // 创建工具实例

    private final DemoTools demoTools = new DemoTools();



    // ==================== 1. 基础工具调用 ====================



    /**

     * 示例1：调用时间工具

     */

    public String demo01_GetTime(String message) {

        ToolCallback[] tools = ToolCallbacks.from(demoTools);

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        String response = chatClient

                .prompt()

                .user(message)

                .toolCallbacks(tools)

                .call()

                .content();

        

        log.info("工具调用示例1 - {}", response);

        return response;

    }



    /**

     * 示例2：调用计算工具

     */

    public String demo02_Calculate(String message) {

        ToolCallback[] tools = ToolCallbacks.from(demoTools);

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        String response = chatClient

                .prompt()

                .user(message)

                .toolCallbacks(tools)

                .call()

                .content();

        

        log.info("工具调用示例2 - {}", response);

        return response;

    }



    /**

     * 示例3：调用天气工具

     */

    public String demo03_Weather(String message) {

        ToolCallback[] tools = ToolCallbacks.from(demoTools);

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        String response = chatClient

                .prompt()

                .user(message)

                .toolCallbacks(tools)

                .call()

                .content();

        

        log.info("工具调用示例3 - {}", response);

        return response;

    }



    /**

     * 示例4：调用商品工具

     */

    public String demo04_Product(String message) {

        ToolCallback[] tools = ToolCallbacks.from(demoTools);

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        String response = chatClient

                .prompt()

                .user(message)

                .toolCallbacks(tools)

                .call()

                .content();

        

        log.info("工具调用示例4 - {}", response);

        return response;

    }



    // ==================== 2. 工具 + 系统提示词 ====================



    /**

     * 示例5：天气助手（工具 + 角色）

     */

    public String demo05_WeatherAssistant(String message) {

        ToolCallback[] tools = ToolCallbacks.from(demoTools);

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultSystem("""

                    你是一个专业的天气助手 🌤️

                    使用提供的工具查询天气信息。

                    回答时请：

                    1. 友好、简洁

                    2. 给出穿衣/出行建议

                    3. 使用适当的 emoji

                    """)

                .build();

        

        String response = chatClient

                .prompt()

                .user(message)

                .toolCallbacks(tools)

                .call()

                .content();

        

        log.info("天气助手 - {}", response);

        return response;

    }



    /**

     * 示例6：购物助手（工具 + 角色）

     */

    public String demo06_ShoppingAssistant(String message) {

        ToolCallback[] tools = ToolCallbacks.from(demoTools);

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultSystem("""

                    你是一个热情的购物助手 🛒

                    使用提供的工具查询商品信息和计算价格。

                    回答时请：

                    1. 提供详细的商品信息

                    2. 主动计算总价

                    3. 给出购买建议

                    """)

                .build();

        

        String response = chatClient

                .prompt()

                .user(message)

                .toolCallbacks(tools)

                .call()

                .content();

        

        log.info("购物助手 - {}", response);

        return response;

    }



    // ==================== 3. 通用工具调用 ====================



    /**

     * 示例7：通用工具调用（所有工具可用）

     */

    public String demo07_AllTools(String message) {

        ToolCallback[] tools = ToolCallbacks.from(demoTools);

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultSystem("""

                    你是一个全能助手，拥有以下能力：

                    - 查询时间

                    - 数学计算（加减乘）

                    - 文本处理（大小写转换）

                    - 天气查询和比较

                    - 商品查询和价格计算

                    

                    根据用户需求，选择合适的工具来帮助完成任务。

                    """)

                .build();

        

        String response = chatClient

                .prompt()

                .user(message)

                .toolCallbacks(tools)

                .call()

                .content();

        

        log.info("通用工具调用 - {}", response);

        return response;

    }

}

