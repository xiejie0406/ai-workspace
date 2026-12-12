package com.yupi.yuaiagent.agent;



import com.yupi.yuaiagent.advisor.MyLoggerAdvisor;

import cn.knowflow.vendor.springai.chat.client.ChatClient;

import cn.knowflow.vendor.springai.chat.model.ChatModel;

import cn.knowflow.vendor.springai.tool.ToolCallback;

import org.springframework.stereotype.Component;



/**

 * YuManus AI 超级智能体 - 生产级自主规划 Agent

 * <p>

 * 具备自主规划能力的 AI 智能体，可以理解用户任务、自动分解步骤、选择合适的工具、并逐步完成复杂任务。

 * 继承自 ToolCallAgent，配置了系统提示词、工具集和最大执行步数。

 *

 * TODO 提示词配置化：将提示词提取到配置文件或数据库

 * TODO 工具动态注册：支持运行时添加/移除工具

 * TODO 任务模板：为常见任务提供预设模板

 * TODO 执行历史：记录任务执行历史，支持回溯和分析

 * TODO 中文提示词：考虑使用中文提示词提升中文任务效果

 *

 * @author yupi

 * @see ToolCallAgent 父类，实现工具调用逻辑

 * @see BaseAgent 基类，定义执行框架

 */

@Component

public class YuManus extends ToolCallAgent {



    /**

     * 系统提示词 - 定义 YuManus 的角色和能力

     */

    private static final String SYSTEM_PROMPT = """

            You are YuManus, an all-capable AI assistant, aimed at solving any task presented by the user.

            You have various tools at your disposal that you can call upon to efficiently complete complex requests.

            """;



    /**

     * 下一步引导提示词 - 每步执行前添加到上下文

     */

    private static final String NEXT_STEP_PROMPT = """

            Based on user needs, proactively select the most appropriate tool or combination of tools.

            For complex tasks, you can break down the problem and use different tools step by step to solve it.

            After using each tool, clearly explain the execution results and suggest the next steps.

            If you want to stop the interaction at any point, use the `terminate` tool/function call.

            """;



    /**

     * 构造函数 - 初始化 YuManus 智能体

     *

     * @param allTools           所有可用的工具（通过 Spring 依赖注入）

     * @param dashscopeChatModel DashScope 聊天模型（阿里云 qwen-plus）

     */

    public YuManus(ToolCallback[] allTools, ChatModel dashscopeChatModel) {

        super(allTools);



        this.setName("yuManus");

        this.setSystemPrompt(SYSTEM_PROMPT);

        this.setNextStepPrompt(NEXT_STEP_PROMPT);

        this.setMaxSteps(20);



        ChatClient chatClient = ChatClient.builder(dashscopeChatModel)

                .defaultAdvisors(new MyLoggerAdvisor())

                .build();

        this.setChatClient(chatClient);

    }

}

