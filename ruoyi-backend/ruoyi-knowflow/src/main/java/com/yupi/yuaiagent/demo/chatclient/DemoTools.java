package com.yupi.yuaiagent.demo.chatclient;



import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.tool.annotation.Tool;

import cn.knowflow.vendor.springai.tool.annotation.ToolParam;



import java.time.LocalDateTime;

import java.time.format.DateTimeFormatter;



/**

 * 示例工具类

 * 

 * 定义可被 AI 调用的工具方法

 * 使用 @Tool 注解标记工具，使用 @ToolParam 描述参数

 * 

 * @author yupi

 */

@Slf4j

public class DemoTools {



    // ==================== 1. 基础工具 ====================



    /**

     * 获取当前时间

     */

    @Tool(description = "获取当前的日期和时间")

    public String getCurrentTime() {

        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        log.info("工具调用 - 获取时间：{}", time);

        return time;

    }



    /**

     * 计算两数之和

     */

    @Tool(description = "计算两个数字的和")

    public int addNumbers(

            @ToolParam(description = "第一个数字") int a,

            @ToolParam(description = "第二个数字") int b) {

        int result = a + b;

        log.info("工具调用 - 计算 {} + {} = {}", a, b, result);

        return result;

    }



    /**

     * 计算两数之差

     */

    @Tool(description = "计算两个数字的差")

    public int subtractNumbers(

            @ToolParam(description = "被减数") int a,

            @ToolParam(description = "减数") int b) {

        int result = a - b;

        log.info("工具调用 - 计算 {} - {} = {}", a, b, result);

        return result;

    }



    /**

     * 计算两数之积

     */

    @Tool(description = "计算两个数字的乘积")

    public int multiplyNumbers(

            @ToolParam(description = "第一个数字") int a,

            @ToolParam(description = "第二个数字") int b) {

        int result = a * b;

        log.info("工具调用 - 计算 {} × {} = {}", a, b, result);

        return result;

    }



    /**

     * 文本转大写

     */

    @Tool(description = "将文本转换为大写")

    public String toUpperCase(

            @ToolParam(description = "要转换的文本") String text) {

        String result = text.toUpperCase();

        log.info("工具调用 - 转大写：{} -> {}", text, result);

        return result;

    }



    /**

     * 文本转小写

     */

    @Tool(description = "将文本转换为小写")

    public String toLowerCase(

            @ToolParam(description = "要转换的文本") String text) {

        String result = text.toLowerCase();

        log.info("工具调用 - 转小写：{} -> {}", text, result);

        return result;

    }



    // ==================== 2. 天气工具（模拟） ====================



    /**

     * 查询城市天气

     */

    @Tool(description = "查询指定城市的天气信息")

    public String getWeather(

            @ToolParam(description = "城市名称，如：北京、上海、广州") String city) {

        // 模拟天气数据

        String weather = switch (city) {

            case "北京" -> "北京：晴天 ☀️，温度 25°C，湿度 40%，空气质量良好";

            case "上海" -> "上海：多云 ⛅，温度 28°C，湿度 65%，适合外出";

            case "广州" -> "广州：小雨 🌧️，温度 30°C，湿度 80%，记得带伞";

            case "深圳" -> "深圳：晴天 ☀️，温度 32°C，湿度 70%，注意防晒";

            case "杭州" -> "杭州：阴天 ☁️，温度 26°C，湿度 60%，适合出行";

            default -> city + "：暂无天气数据，请尝试其他城市";

        };

        log.info("工具调用 - 查询天气[{}]：{}", city, weather);

        return weather;

    }



    /**

     * 比较两城市温度

     */

    @Tool(description = "比较两个城市的温度高低")

    public String compareTemperature(

            @ToolParam(description = "第一个城市") String city1,

            @ToolParam(description = "第二个城市") String city2) {

        int temp1 = getCityTemperature(city1);

        int temp2 = getCityTemperature(city2);

        

        String result;

        if (temp1 > temp2) {

            result = city1 + "(" + temp1 + "°C) 比 " + city2 + "(" + temp2 + "°C) 温度高 " + (temp1 - temp2) + "°C";

        } else if (temp1 < temp2) {

            result = city2 + "(" + temp2 + "°C) 比 " + city1 + "(" + temp1 + "°C) 温度高 " + (temp2 - temp1) + "°C";

        } else {

            result = city1 + " 和 " + city2 + " 温度相同，都是 " + temp1 + "°C";

        }

        

        log.info("工具调用 - 比较温度：{}", result);

        return result;

    }



    private int getCityTemperature(String city) {

        return switch (city) {

            case "北京" -> 25;

            case "上海" -> 28;

            case "广州" -> 30;

            case "深圳" -> 32;

            case "杭州" -> 26;

            case "哈尔滨" -> 15;

            case "三亚" -> 35;

            default -> 20;

        };

    }



    // ==================== 3. 商品工具（模拟） ====================



    /**

     * 商品信息记录

     */

    public record Product(String name, double price, int stock, String description) {}



    /**

     * 查询商品信息

     */

    @Tool(description = "查询商品的价格和库存信息")

    public Product getProduct(

            @ToolParam(description = "商品名称，如：手机、电脑、耳机") String name) {

        Product product = switch (name.toLowerCase()) {

            case "手机", "iphone" -> new Product("iPhone 15", 5999.0, 100, "最新款苹果手机");

            case "电脑", "macbook" -> new Product("MacBook Pro", 12999.0, 50, "专业级笔记本电脑");

            case "耳机", "airpods" -> new Product("AirPods Pro", 1899.0, 200, "主动降噪耳机");

            case "手表", "watch" -> new Product("Apple Watch", 2999.0, 80, "智能运动手表");

            case "平板", "ipad" -> new Product("iPad Pro", 6999.0, 60, "专业级平板电脑");

            default -> new Product(name, 0.0, 0, "暂无该商品信息");

        };

        log.info("工具调用 - 查询商品[{}]：{}", name, product);

        return product;

    }



    /**

     * 计算商品总价

     */

    @Tool(description = "计算购买商品的总价格")

    public String calculateTotal(

            @ToolParam(description = "商品单价") double price,

            @ToolParam(description = "购买数量") int quantity) {

        double total = price * quantity;

        String result = String.format("单价 %.2f 元 × %d 件 = 总价 %.2f 元", price, quantity, total);

        log.info("工具调用 - 计算总价：{}", result);

        return result;

    }



    // ==================== 4. 翻译工具（模拟） ====================



    /**

     * 简单翻译

     */

    @Tool(description = "将中文翻译为英文，或将英文翻译为中文")

    public String translate(

            @ToolParam(description = "要翻译的文本") String text,

            @ToolParam(description = "目标语言：中文 或 英文") String targetLanguage) {

        // 简单模拟翻译

        String result;

        if ("英文".equals(targetLanguage) || "english".equalsIgnoreCase(targetLanguage)) {

            result = "Translation: [" + text + "] -> (English translation simulated)";

        } else {

            result = "翻译：[" + text + "] -> (中文翻译模拟)";

        }

        log.info("工具调用 - 翻译[{}->{}]：{}", text, targetLanguage, result);

        return result;

    }

}

