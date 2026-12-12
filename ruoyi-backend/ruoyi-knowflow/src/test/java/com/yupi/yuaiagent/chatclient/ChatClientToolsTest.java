package com.yupi.yuaiagent.chatclient;



import jakarta.annotation.Resource;

import org.junit.jupiter.api.Test;

import cn.knowflow.vendor.springai.chat.client.ChatClient;

import cn.knowflow.vendor.springai.chat.model.ChatModel;

import cn.knowflow.vendor.springai.tool.ToolCallback;

import cn.knowflow.vendor.springai.tool.annotation.Tool;

import cn.knowflow.vendor.springai.tool.annotation.ToolParam;

import cn.knowflow.vendor.springai.support.ToolCallbacks;

import org.springframework.boot.test.context.SpringBootTest;



import java.time.LocalDateTime;

import java.time.format.DateTimeFormatter;



/**

 * ChatClient 工具调用（Function Calling）测试

 * 

 * 本测试类演示如何让 AI 调用 Java 方法

 * 

 * @author yupi

 */

@SpringBootTest

public class ChatClientToolsTest {



    @Resource

    private ChatModel dashscopeChatModel;



    // ==================== 1. 简单工具定义和调用 ====================



    /**

     * 示例1：定义一个简单的工具类

     * 

     * 使用 @Tool 注解标记可被 AI 调用的方法

     */

    static class SimpleTools {

        

        @Tool(description = "获取当前的日期和时间")

        public String getCurrentTime() {

            return LocalDateTime.now()

                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        }

        

        @Tool(description = "计算两个数字的和")

        public int addNumbers(

                @ToolParam(description = "第一个数字") int a,

                @ToolParam(description = "第二个数字") int b) {

            return a + b;

        }

        

        @Tool(description = "将文本转换为大写")

        public String toUpperCase(

                @ToolParam(description = "要转换的文本") String text) {

            return text.toUpperCase();

        }

    }



    /**

     * 示例2：使用工具 - 获取时间

     */

    @Test

    void test01_GetCurrentTime() {

        // 创建工具实例

        SimpleTools tools = new SimpleTools();

        

        // 将工具转换为 ToolCallback 数组

        ToolCallback[] toolCallbacks = ToolCallbacks.from(tools);

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        String response = chatClient

                .prompt()

                .user("现在几点了？")

                .toolCallbacks(toolCallbacks)  // 注册工具

                .call()

                .content();

        

        System.out.println("AI 回复: " + response);

        // AI 会调用 getCurrentTime() 方法，然后用结果回答

    }



    /**

     * 示例3：使用工具 - 数学计算

     */

    @Test

    void test02_MathCalculation() {

        SimpleTools tools = new SimpleTools();

        ToolCallback[] toolCallbacks = ToolCallbacks.from(tools);

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        String response = chatClient

                .prompt()

                .user("请计算 123 + 456 等于多少？")

                .toolCallbacks(toolCallbacks)

                .call()

                .content();

        

        System.out.println("AI 回复: " + response);

        // AI 会调用 addNumbers(123, 456) 方法

    }



    /**

     * 示例4：使用工具 - 文本处理

     */

    @Test

    void test03_TextProcessing() {

        SimpleTools tools = new SimpleTools();

        ToolCallback[] toolCallbacks = ToolCallbacks.from(tools);

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        String response = chatClient

                .prompt()

                .user("请将 'hello world' 转换为大写")

                .toolCallbacks(toolCallbacks)

                .call()

                .content();

        

        System.out.println("AI 回复: " + response);

        // AI 会调用 toUpperCase("hello world") 方法

    }



    // ==================== 2. 复杂工具示例 ====================



    /**

     * 示例5：天气查询工具（模拟）

     */

    static class WeatherTools {

        

        @Tool(description = "查询指定城市的天气信息")

        public String getWeather(

                @ToolParam(description = "城市名称，如：北京、上海") String city) {

            // 模拟天气数据

            return switch (city) {

                case "北京" -> "北京：晴天，温度 25°C，湿度 40%";

                case "上海" -> "上海：多云，温度 28°C，湿度 65%";

                case "广州" -> "广州：雨天，温度 30°C，湿度 80%";

                default -> city + "：暂无天气数据";

            };

        }

        

        @Tool(description = "比较两个城市的温度")

        public String compareTemperature(

                @ToolParam(description = "第一个城市") String city1,

                @ToolParam(description = "第二个城市") String city2) {

            // 模拟温度数据

            int temp1 = getTemperature(city1);

            int temp2 = getTemperature(city2);

            

            if (temp1 > temp2) {

                return city1 + "(" + temp1 + "°C) 比 " + city2 + "(" + temp2 + "°C) 温度高";

            } else if (temp1 < temp2) {

                return city2 + "(" + temp2 + "°C) 比 " + city1 + "(" + temp1 + "°C) 温度高";

            } else {

                return city1 + " 和 " + city2 + " 温度相同 (" + temp1 + "°C)";

            }

        }

        

        private int getTemperature(String city) {

            return switch (city) {

                case "北京" -> 25;

                case "上海" -> 28;

                case "广州" -> 30;

                case "哈尔滨" -> 15;

                default -> 20;

            };

        }

    }



    @Test

    void test04_WeatherQuery() {

        WeatherTools tools = new WeatherTools();

        ToolCallback[] toolCallbacks = ToolCallbacks.from(tools);

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        // 单个城市天气

        String response1 = chatClient

                .prompt()

                .user("北京今天天气怎么样？")

                .toolCallbacks(toolCallbacks)

                .call()

                .content();

        System.out.println("查询结果: " + response1);

        

        // 比较两个城市

        String response2 = chatClient

                .prompt()

                .user("北京和广州哪个更热？")

                .toolCallbacks(toolCallbacks)

                .call()

                .content();

        System.out.println("比较结果: " + response2);

    }



    // ==================== 3. 多工具组合使用 ====================



    /**

     * 示例6：组合多个工具类

     */

    @Test

    void test05_MultipleToolClasses() {

        // 创建多个工具实例

        SimpleTools simpleTools = new SimpleTools();

        WeatherTools weatherTools = new WeatherTools();

        

        // 合并所有工具

        ToolCallback[] allTools = ToolCallbacks.from(simpleTools, weatherTools);

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        // AI 可以选择使用任意工具

        String response = chatClient

                .prompt()

                .user("现在几点了？另外北京天气怎么样？")

                .toolCallbacks(allTools)

                .call()

                .content();

        

        System.out.println("AI 回复: " + response);

    }



    // ==================== 4. 工具 + 系统提示词 ====================



    /**

     * 示例7：结合系统提示词使用工具

     */

    @Test

    void test06_ToolsWithSystemPrompt() {

        WeatherTools tools = new WeatherTools();

        ToolCallback[] toolCallbacks = ToolCallbacks.from(tools);

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultSystem("""

                    你是一个天气助手，专门回答天气相关问题。

                    使用提供的工具查询天气信息。

                    回答时请友好、简洁，并给出穿衣建议。

                    """)

                .build();

        

        String response = chatClient

                .prompt()

                .user("我要去上海出差，需要带什么衣服？")

                .toolCallbacks(toolCallbacks)

                .call()

                .content();

        

        System.out.println("AI 回复: " + response);

    }



    // ==================== 5. 返回对象的工具 ====================



    /**

     * 示例8：返回复杂对象的工具

     */

    static class ProductTools {

        

        record Product(String name, double price, int stock) {}

        

        @Tool(description = "查询商品信息")

        public Product getProduct(

                @ToolParam(description = "商品名称") String name) {

            return switch (name.toLowerCase()) {

                case "手机" -> new Product("iPhone 15", 5999.0, 100);

                case "电脑" -> new Product("MacBook Pro", 12999.0, 50);

                case "耳机" -> new Product("AirPods Pro", 1899.0, 200);

                default -> new Product(name, 0.0, 0);

            };

        }

        

        @Tool(description = "计算商品总价")

        public double calculateTotal(

                @ToolParam(description = "商品单价") double price,

                @ToolParam(description = "购买数量") int quantity) {

            return price * quantity;

        }

    }



    @Test

    void test07_ComplexToolReturn() {

        ProductTools tools = new ProductTools();

        ToolCallback[] toolCallbacks = ToolCallbacks.from(tools);

        

        ChatClient chatClient = ChatClient.builder(dashscopeChatModel).build();

        

        String response = chatClient

                .prompt()

                .user("我想买 3 部手机，总共多少钱？")

                .toolCallbacks(toolCallbacks)

                .call()

                .content();

        

        System.out.println("AI 回复: " + response);

        // AI 会先调用 getProduct("手机") 获取价格，然后调用 calculateTotal 计算总价

    }

}

