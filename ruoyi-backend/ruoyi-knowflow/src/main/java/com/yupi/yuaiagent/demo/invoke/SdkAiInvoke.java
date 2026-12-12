// 建议 dashscope SDK 的版本 >= 2.12.0

package com.yupi.yuaiagent.demo.invoke;



import java.util.Arrays;



import com.alibaba.dashscope.aigc.generation.Generation;

import com.alibaba.dashscope.aigc.generation.GenerationParam;

import com.alibaba.dashscope.aigc.generation.GenerationResult;

import com.alibaba.dashscope.common.Message;

import com.alibaba.dashscope.common.Role;

import com.alibaba.dashscope.exception.ApiException;

import com.alibaba.dashscope.exception.InputRequiredException;

import com.alibaba.dashscope.exception.NoApiKeyException;

import com.alibaba.dashscope.utils.JsonUtils;



/**

 * 阿里云灵积（DashScope）官方 SDK 调用示例

 *

 * 使用阿里云官方提供的 dashscope-sdk-java 调用通义千问大模型。

 * 官方 SDK 提供了类型安全、功能完整的 API 封装。

 *

 * 【官方 SDK 优势】

 * - 类型安全 - 编译期检查参数，减少运行时错误

 * - 功能完整 - 支持所有 API 特性（流式、Function Call、多模态等）

 * - 内置错误处理 - 提供明确的异常类型

 * - 及时更新 - 官方维护，第一时间支持新功能

 *

 * 【Maven 依赖】

 * {@code

 * <dependency>

 *     <groupId>com.alibaba</groupId>

 *     <artifactId>dashscope-sdk-java</artifactId>

 *     <version>2.12.0</version>

 * </dependency>

 * }

 *

 * 【消息角色说明】

 * - SYSTEM - 系统消息，设定 AI 的角色、行为规范和背景知识

 * - USER - 用户消息，用户输入的问题或指令

 * - ASSISTANT - 助手消息，AI 的历史回复（用于多轮对话）

 *

 * 【优化建议】

 * 1. 第1行注释应独立一行，不要与 package 声明同行

 * 2. 移除不必要的 System.exit(0)，main 方法正常结束即可

 * 3. 细化异常处理，针对不同异常类型给出不同提示

 * 4. 抽取常量（模型名称等），便于统一管理

 * 5. 使用日志框架替代 System.out/System.err

 * 6. 分离消息构建和 API 调用逻辑，提高代码复用性

 *

 * @author 程序员鱼皮

 * @see <a href="https://help.aliyun.com/zh/model-studio/">阿里云模型服务文档</a>

 * @see <a href="https://help.aliyun.com/zh/model-studio/getting-started/models">模型列表</a>

 */

public class SdkAiInvoke {



    // 【优化建议】提取常量，便于统一管理

    private static final String MODEL_NAME = "qwen-plus";



    /**

     * 调用通义千问进行对话

     *

     * <p>构建消息列表并调用 Generation API 获取 AI 回复。

     * 支持多轮对话，只需在 messages 列表中添加历史消息即可。</p>

     *

     * @return GenerationResult 包含 AI 回复的完整响应对象

     * @throws ApiException           API 调用异常（网络错误、服务端错误等）

     * @throws NoApiKeyException      API Key 未配置或无效

     * @throws InputRequiredException 必填参数缺失

     */

    public static GenerationResult callWithMessage()

            throws ApiException, NoApiKeyException, InputRequiredException {



        // 创建 Generation 实例，用于调用文本生成 API

        Generation gen = new Generation();



        // ==================== 构建消息列表 ====================



        // 1. 系统消息 - 设定 AI 的角色和行为规范

        // 系统消息对 AI 的回复风格和内容有重要影响

        Message systemMsg = Message.builder()

                .role(Role.SYSTEM.getValue())  // 角色: system

                .content("You are a helpful assistant.")

                .build();



        // 2. 用户消息 - 用户输入的问题或指令

        Message userMsg = Message.builder()

                .role(Role.USER.getValue())  // 角色: user

                .content("你好，我是程序员鱼皮，正在带大家开发编程导航 codefather.cn 最新的原创项目 - AI 超级智能体")

                .build();



        // ==================== 构建请求参数 ====================



        GenerationParam param = GenerationParam.builder()

                // API Key 配置

                // 【安全提示】生产环境推荐使用环境变量: System.getenv("DASHSCOPE_API_KEY")

                .apiKey(TestApiKey.API_KEY)

                // 模型名称，可选值：

                // - qwen-turbo: 速度快，成本低，适合简单任务

                // - qwen-plus: 效果和成本平衡（推荐）

                // - qwen-max: 效果最好，成本最高，适合复杂任务

                // 完整模型列表: https://help.aliyun.com/zh/model-studio/getting-started/models

                .model(MODEL_NAME)

                // 消息列表（支持多轮对话）

                .messages(Arrays.asList(systemMsg, userMsg))

                // 返回格式: MESSAGE 格式便于解析

                .resultFormat(GenerationParam.ResultFormat.MESSAGE)

                // 【优化建议】可添加以下可选参数：

                // .temperature(0.7f)      // 回复随机性（0-2），默认 1.0

                // .topP(0.8f)             // 核采样参数（0-1），默认 0.8

                // .maxTokens(2000)        // 最大生成 token 数

                // .enableSearch(true)     // 启用互联网搜索增强

                .build();



        // ==================== 发送请求并返回结果 ====================



        return gen.call(param);

    }



    /**

     * 主方法 - 演示 SDK 调用

     *

     * @param args 命令行参数（未使用）

     */

    public static void main(String[] args) {

        // 【优化建议】细化异常处理

        try {

            // 调用 API 获取结果

            GenerationResult result = callWithMessage();



            // 输出完整的 JSON 响应（用于调试）

            System.out.println("完整响应: " + JsonUtils.toJson(result));



            // 【优化建议】提取有效内容

            // 响应结构: output.choices[0].message.content

            String content = result.getOutput()

                    .getChoices()

                    .get(0)

                    .getMessage()

                    .getContent();

            System.out.println("AI 回复: " + content);



            // 输出 Token 使用情况（用于成本监控）

            System.out.println("Token 使用: 输入=" + result.getUsage().getInputTokens()

                    + ", 输出=" + result.getUsage().getOutputTokens());



        } catch (NoApiKeyException e) {

            // API Key 未配置或无效

            System.err.println("API Key 错误: 请检查 TestApiKey.API_KEY 配置是否正确");

            System.err.println("获取 API Key: https://dashscope.console.aliyun.com/");

        } catch (InputRequiredException e) {

            // 必填参数缺失

            System.err.println("参数错误: " + e.getMessage());

        } catch (ApiException e) {

            // API 调用异常（网络错误、服务端错误等）

            System.err.println("API 调用异常: " + e.getMessage());

            // 【优化建议】可根据错误码进行重试或降级处理

        }



        // 【优化建议】移除 System.exit(0)，main 方法正常结束即可

        // 保留此行仅为了确保在某些环境下程序正常退出

        // System.exit(0);

    }



    // ==================== 扩展用法示例（注释） ====================



    /*

     * 【扩展】流式输出示例：

     *

     * import io.reactivex.Flowable;

     * import com.alibaba.dashscope.aigc.generation.GenerationOutput;

     *

     * GenerationParam param = GenerationParam.builder()

     *         .apiKey(TestApiKey.API_KEY)

     *         .model("qwen-plus")

     *         .messages(Arrays.asList(systemMsg, userMsg))

     *         .resultFormat(GenerationParam.ResultFormat.MESSAGE)

     *         .incrementalOutput(true)  // 启用增量输出

     *         .build();

     *

     * Flowable<GenerationResult> stream = gen.streamCall(param);

     * stream.blockingForEach(result -> {

     *     String content = result.getOutput().getChoices().get(0).getMessage().getContent();

     *     System.out.print(content);  // 逐字输出

     * });

     */



    /*

     * 【扩展】多轮对话示例：

     *

     * List<Message> messages = new ArrayList<>();

     * messages.add(Message.builder().role(Role.SYSTEM.getValue()).content("你是编程助手").build());

     * messages.add(Message.builder().role(Role.USER.getValue()).content("什么是 Java?").build());

     * messages.add(Message.builder().role(Role.ASSISTANT.getValue()).content("Java 是一种...").build());

     * messages.add(Message.builder().role(Role.USER.getValue()).content("它和 Python 有什么区别?").build());

     *

     * // 使用完整的 messages 列表调用

     */

}

