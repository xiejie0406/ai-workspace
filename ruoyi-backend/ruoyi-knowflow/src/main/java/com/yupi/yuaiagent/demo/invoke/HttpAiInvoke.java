package com.yupi.yuaiagent.demo.invoke;



import cn.hutool.http.HttpRequest;

import cn.hutool.json.JSONObject;

import cn.hutool.json.JSONUtil;



/**

 * HTTP 方式调用 AI - 最基础的调用方式

 *

 * 通过原生 HTTP 请求直接调用阿里云 DashScope API，不依赖任何 AI 框架。

 * 这是最底层的调用方式，适合理解 API 原理和进行深度定制。

 *

 * 【调用流程】

 * 1. 构建符合 DashScope API 规范的 JSON 请求体

 * 2. 设置 Authorization 头部携带 Bearer Token

 * 3. 发送 POST 请求到文本生成接口

 * 4. 解析 JSON 响应获取 AI 回复内容

 *

 * 【优点】

 * - 不依赖第三方 SDK，减少依赖冲突风险

 * - 完全可控，可自定义请求/响应处理逻辑

 * - 适合学习和理解 API 通信原理

 *

 * 【缺点】

 * - 代码繁琐，需手动处理 JSON 序列化/反序列化

 * - 需自行实现重试、超时、错误处理等机制

 * - 不支持流式输出等高级特性（需额外开发）

 *

 * 【优化建议】

 * 1. 添加 try-catch 处理网络异常和 JSON 解析异常

 * 2. 将 API URL 提取为常量，便于统一管理

 * 3. 添加请求超时配置（连接超时 + 读取超时）

 * 4. 解析响应 JSON 提取有效内容，而非直接输出原始响应

 * 5. 使用日志框架（如 SLF4J）替代 System.out

 * 6. 可封装为工具类，支持不同模型和参数配置

 *

 * @author 程序员鱼皮

 * @see <a href="https://help.aliyun.com/zh/model-studio/developer-reference/api-details">DashScope API 文档</a>

 */

public class HttpAiInvoke {



    // 【优化建议】将 URL 提取为常量，便于统一管理和修改

    private static final String DASHSCOPE_API_URL =

            "https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation";



    // 【优化建议】添加超时配置常量

    private static final int TIMEOUT_MS = 30000; // 30秒超时



    public static void main(String[] args) {

        // 从配置类获取 API 密钥

        // 【安全提示】生产环境应使用环境变量或配置中心，避免硬编码

        String apiKey = TestApiKey.API_KEY;



        // ==================== 构建请求体 ====================



        // 1. 构建系统消息 - 设定 AI 的角色和行为规范

        JSONObject systemMessage = new JSONObject();

        systemMessage.set("role", "system");

        systemMessage.set("content", "You are a helpful assistant.");



        // 2. 构建用户消息 - 用户的输入问题

        JSONObject userMessage = new JSONObject();

        userMessage.set("role", "user");

        userMessage.set("content", "你是谁？");



        // 3. 组装 messages 数组到 input 对象中

        // DashScope API 要求消息列表放在 input.messages 中

        JSONObject inputJson = new JSONObject();

        inputJson.set("messages", JSONUtil.createArray().set(systemMessage).set(userMessage));



        // 4. 构建请求参数

        // result_format: "message" 表示返回标准消息格式

        JSONObject parametersJson = new JSONObject();

        parametersJson.set("result_format", "message");



        // 5. 构建完整请求体

        JSONObject requestJson = new JSONObject();

        requestJson.set("model", "qwen-plus");      // 模型名称，可选: qwen-turbo, qwen-plus, qwen-max

        requestJson.set("input", inputJson);         // 输入消息

        requestJson.set("parameters", parametersJson); // 请求参数



        // ==================== 发送请求 ====================



        // 【优化建议】添加 try-catch 处理异常

        try {

            String result = HttpRequest.post(DASHSCOPE_API_URL)

                    // Authorization 头部格式: Bearer <API_KEY>

                    .header("Authorization", "Bearer " + apiKey)

                    .header("Content-Type", "application/json")

                    .body(requestJson.toString())

                    // 【优化建议】添加超时配置

                    .timeout(TIMEOUT_MS)

                    .execute()

                    .body();



            // ==================== 解析响应 ====================



            // 【优化建议】解析 JSON 提取有效内容

            JSONObject response = JSONUtil.parseObj(result);



            // 检查是否有错误

            if (response.containsKey("code")) {

                System.err.println("API 调用失败: " + response.getStr("message"));

                return;

            }



            // 提取 AI 回复内容

            // 响应结构: output.choices[0].message.content

            String content = response.getByPath("output.choices[0].message.content", String.class);

            System.out.println("AI 回复: " + content);



            // 如需查看完整响应，可打印原始结果

            // System.out.println("完整响应: " + result);



        } catch (Exception e) {

            // 【优化建议】使用日志框架记录异常

            System.err.println("请求失败: " + e.getMessage());

            e.printStackTrace();

        }

    }

}

