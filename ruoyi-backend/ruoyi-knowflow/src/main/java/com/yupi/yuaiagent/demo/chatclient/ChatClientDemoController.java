package com.yupi.yuaiagent.demo.chatclient;



import jakarta.annotation.Resource;

import org.springframework.http.MediaType;

import org.springframework.web.bind.annotation.*;

import reactor.core.publisher.Flux;



import java.util.List;



/**

 * ChatClient 学习示例接口

 * 

 * 提供 HTTP 接口用于测试 ChatClient 的各种功能

 * 

 * 访问方式：

 * - Swagger UI: http://localhost:8123/api/doc.html

 * - 直接调用: http://localhost:8123/api/demo/chatclient/...

 * 

 * @author yupi

 */

@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('knowflow:access')")
@RestController

@RequestMapping("/knowflow/demo/chatclient")

public class ChatClientDemoController {



    @Resource

    private ChatClientBasicDemo basicDemo;



    @Resource

    private ChatClientAdvancedDemo advancedDemo;



    @Resource

    private ChatClientToolsDemo toolsDemo;



    // ==================== 基础用法接口 ====================



    /**

     * 用户提示词示例

     * 

     * 演示 .user() 方法的使用

     * 测试: GET /api/demo/chatclient/basic/user?message=你好

     */

    @GetMapping("/basic/user")

    public String userPromptDemo(@RequestParam(defaultValue = "你好，请介绍一下你自己") String message) {

        return basicDemo.userPromptDemo(message);

    }



    /**

     * 系统提示词示例

     * 

     * 演示 .system() 方法的使用（恋爱专家角色）

     * 测试: GET /api/demo/chatclient/basic/system?message=我不知道怎么追女生

     */

    @GetMapping("/basic/system")

    public String systemPromptDemo(@RequestParam(defaultValue = "我是程序员，不知道怎么和女生聊天") String message) {

        return basicDemo.systemPromptDemo(message);

    }





    // ==================== 进阶用法接口 ===================

    /**

     * 带记忆的对话

     * 

     * 测试步骤:

     * 1. GET /api/demo/chatclient/advanced/session/new 获取 chatId

     * 2. GET /api/demo/chatclient/advanced/memory?chatId=xxx&message=我叫小明

     * 3. GET /api/demo/chatclient/advanced/memory?chatId=xxx&message=我叫什么

     */

    @GetMapping("/advanced/memory")

    public String chatWithMemory(

            @RequestParam String chatId,

            @RequestParam String message) {

        return advancedDemo.demo01_ChatWithMemory(chatId, message);

    }



    /**

     * 清空会话记忆

     * 

     * 测试: DELETE /api/demo/chatclient/advanced/session/clear?chatId=xxx

     */

    @DeleteMapping("/advanced/session/clear")

    public String clearSession(@RequestParam String chatId) {

        return advancedDemo.demo03_ClearMemory(chatId);

    }





    /**

     * 流式输出（SSE）

     * 

     * 测试: GET /api/demo/chatclient/advanced/stream?message=讲个笑话

     */

    @GetMapping(value = "/advanced/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)

    public Flux<String> streamOutput(@RequestParam(defaultValue = "用3句话介绍 Java") String message) {

        return advancedDemo.demo04_StreamOutput(message);

    }



    /**

     * 流式输出 + 记忆

     * 

     * 测试: GET /api/demo/chatclient/advanced/stream/memory?chatId=xxx&message=你好

     */

    @GetMapping(value = "/advanced/stream/memory", produces = MediaType.TEXT_EVENT_STREAM_VALUE)

    public Flux<String> streamWithMemory(

            @RequestParam String chatId,

            @RequestParam String message) {

        return advancedDemo.demo05_StreamWithMemory(chatId, message);

    }



    /**

     * 结构化输出 - 书籍推荐

     * 

     * 测试: GET /api/demo/chatclient/advanced/structured/book?topic=Java编程

     */

    @GetMapping("/advanced/structured/book")

    public ChatClientAdvancedDemo.BookInfo structuredBook(

            @RequestParam(defaultValue = "Java 编程") String topic) {

        return advancedDemo.demo06_StructuredOutput(topic);

    }



    /**

     * 结构化输出 - 编程语言列表

     * 

     * 测试: GET /api/demo/chatclient/advanced/structured/languages?count=3

     */

    @GetMapping("/advanced/structured/languages")

    public List<ChatClientAdvancedDemo.LanguageInfo> structuredLanguages(

            @RequestParam(defaultValue = "3") int count) {

        return advancedDemo.demo07_StructuredOutputList(count);

    }



    /**

     * 结构化输出 - 恋爱建议

     * 

     * 测试: GET /api/demo/chatclient/advanced/structured/love?problem=不知道怎么追女生

     */

    @GetMapping("/advanced/structured/love")

    public ChatClientAdvancedDemo.LoveAdvice structuredLoveAdvice(

            @RequestParam(defaultValue = "我是程序员，不知道怎么和女生聊天") String problem) {

        return advancedDemo.demo08_LoveAdviceReport(problem);

    }



    /**

     * 多 Advisor 组合

     * 

     * 测试: GET /api/demo/chatclient/advanced/advisors?chatId=xxx&message=你好

     */

    @GetMapping("/advanced/advisors")

    public String multipleAdvisors(

            @RequestParam String chatId,

            @RequestParam String message) {

        return advancedDemo.demo09_MultipleAdvisors(chatId, message);

    }



    // ==================== 工具调用接口 ====================



    /**

     * 工具调用 - 获取时间

     * 

     * 测试: GET /api/demo/chatclient/tools/time?message=现在几点了

     */

    @GetMapping("/tools/time")

    public String toolsTime(@RequestParam(defaultValue = "现在几点了？") String message) {

        return toolsDemo.demo01_GetTime(message);

    }



    /**

     * 工具调用 - 计算

     * 

     * 测试: GET /api/demo/chatclient/tools/calc?message=123+456等于多少

     */

    @GetMapping("/tools/calc")

    public String toolsCalculate(@RequestParam(defaultValue = "123 + 456 等于多少？") String message) {

        return toolsDemo.demo02_Calculate(message);

    }



    /**

     * 工具调用 - 天气查询

     * 

     * 测试: GET /api/demo/chatclient/tools/weather?message=北京天气怎么样

     */

    @GetMapping("/tools/weather")

    public String toolsWeather(@RequestParam(defaultValue = "北京今天天气怎么样？") String message) {

        return toolsDemo.demo03_Weather(message);

    }



    /**

     * 工具调用 - 商品查询

     * 

     * 测试: GET /api/demo/chatclient/tools/product?message=手机多少钱

     */

    @GetMapping("/tools/product")

    public String toolsProduct(@RequestParam(defaultValue = "手机多少钱？") String message) {

        return toolsDemo.demo04_Product(message);

    }



    /**

     * 天气助手（工具 + 角色）

     * 

     * 测试: GET /api/demo/chatclient/tools/weather-assistant?message=我要去上海出差需要带什么

     */

    @GetMapping("/tools/weather-assistant")

    public String weatherAssistant(

            @RequestParam(defaultValue = "我要去上海出差，需要带什么衣服？") String message) {

        return toolsDemo.demo05_WeatherAssistant(message);

    }



    /**

     * 购物助手（工具 + 角色）

     * 

     * 测试: GET /api/demo/chatclient/tools/shopping-assistant?message=我想买3部手机

     */

    @GetMapping("/tools/shopping-assistant")

    public String shoppingAssistant(

            @RequestParam(defaultValue = "我想买 3 部手机，总共多少钱？") String message) {

        return toolsDemo.demo06_ShoppingAssistant(message);

    }



    /**

     * 全能助手（所有工具）

     * 

     * 测试: GET /api/demo/chatclient/tools/all?message=现在几点了北京天气怎么样

     */

    @GetMapping("/tools/all")

    public String allTools(@RequestParam(defaultValue = "现在几点了？北京天气怎么样？") String message) {

        return toolsDemo.demo07_AllTools(message);

    }

}

