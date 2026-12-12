package com.yupi.yuaiagent.agent;



import cn.hutool.core.collection.CollUtil;

import cn.hutool.core.util.StrUtil;

import cn.knowflow.vendor.alibabaai.dashscope.chat.DashScopeChatOptions;

import com.yupi.yuaiagent.agent.model.AgentState;

import lombok.Data;

import lombok.EqualsAndHashCode;

import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.chat.messages.AssistantMessage;

import cn.knowflow.vendor.springai.chat.messages.Message;

import cn.knowflow.vendor.springai.chat.messages.ToolResponseMessage;

import cn.knowflow.vendor.springai.chat.messages.UserMessage;

import cn.knowflow.vendor.springai.chat.model.ChatResponse;

import cn.knowflow.vendor.springai.chat.prompt.ChatOptions;

import cn.knowflow.vendor.springai.chat.prompt.Prompt;

import cn.knowflow.vendor.springai.model.tool.ToolCallingManager;

import cn.knowflow.vendor.springai.model.tool.ToolExecutionResult;

import cn.knowflow.vendor.springai.tool.ToolCallback;



import java.util.List;

import java.util.stream.Collectors;



/**

 * 工具调用 Agent - 实现 ReAct 模式的 think/act 方法

 *

 * 继承 ReActAgent，实现了与 LLM 交互和工具调用的具体逻辑。

 * 禁用 Spring AI 内置的自动工具执行，手动控制工具调用流程和消息上下文管理。

 *

 * TODO: 为工具调用添加超时控制

 * TODO: 工具调用失败时自动重试

 * TODO: 支持同时执行多个独立工具

 * TODO: 验证工具返回结果的有效性

 * TODO: 记录工具调用次数和耗时

 *

 * @author yupi

 * @see ReActAgent

 * @see YuManus

 */

@EqualsAndHashCode(callSuper = true)

@Data

@Slf4j

public class ToolCallAgent extends ReActAgent {



    /**

     * 可用工具列表，在调用 LLM 时传入

     */

    private final ToolCallback[] availableTools;



    /**

     * 暂存 LLM 返回的工具调用信息，在 think() 阶段保存，在 act() 阶段使用

     */

    private ChatResponse toolCallChatResponse;



    /**

     * 工具调用管理器，负责解析参数、执行工具、收集结果

     */

    private final ToolCallingManager toolCallingManager;



    /**

     * 聊天选项配置，禁用自动工具执行（internalToolExecutionEnabled = false）

     */

    private final ChatOptions chatOptions;



    /**

     * 构造函数 - 初始化工具调用 Agent

     *

     * @param availableTools 可用工具数组

     */

    public ToolCallAgent(ToolCallback[] availableTools) {

        super();

        this.availableTools = availableTools;

        this.toolCallingManager = ToolCallingManager.builder().build();

        // 禁用 Spring AI 内置的工具调用机制

        this.chatOptions = DashScopeChatOptions.builder()

                .withInternalToolExecutionEnabled(false)

                .build();

    }



    /**

     * 思考阶段 - 调用 LLM 决定下一步行动

     *

     * 如果有 nextStepPrompt，添加到消息列表；

     * 调用 LLM 获取工具调用意图；

     * 无工具调用时手动添加 AssistantMessage，有工具调用时由 act() 阶段处理。

     *

     * @return true - 需要执行工具调用，false - 无需行动

     */

    @Override

    public boolean think() {

        // 添加下一步引导提示词

        if (StrUtil.isNotBlank(getNextStepPrompt())) {

            UserMessage userMessage = new UserMessage(getNextStepPrompt());

            getMessageList().add(userMessage);

        }



        // 构造 Prompt 并调用 LLM

        List<Message> messageList = getMessageList();

        Prompt prompt = new Prompt(messageList, this.chatOptions);



        try {

            ChatResponse chatResponse = getChatClient().prompt(prompt)

                    .system(getSystemPrompt())

                    .tools(availableTools)

                    .call()

                    .chatResponse();



            this.toolCallChatResponse = chatResponse;



            // 解析 LLM 响应

            AssistantMessage assistantMessage = chatResponse.getResult().getOutput();

            List<AssistantMessage.ToolCall> toolCallList = assistantMessage.getToolCalls();



            // 输出思考过程日志

            String thought = assistantMessage.getText();

            log.info("{}的思考：{}", getName(), thought);

            log.info("{}选择了 {} 个工具来使用", getName(), toolCallList.size());



            if (!toolCallList.isEmpty()) {

                String toolCallInfo = toolCallList.stream()

                        .map(toolCall -> String.format("  - 工具名称：%s，参数：%s",

                                toolCall.name(), toolCall.arguments()))

                        .collect(Collectors.joining("\n"));

                log.info("工具调用计划:\n{}", toolCallInfo);

            }



            // 根据是否有工具调用决定返回值

            if (toolCallList.isEmpty()) {

                // 无工具调用：手动记录 AssistantMessage

                getMessageList().add(assistantMessage);

                return false;

            } else {

                // 有工具调用：不需要手动记录消息（ToolCallingManager 会自动添加）

                return true;

            }



        } catch (Exception e) {

            log.error("{}的思考过程遇到了问题：{}", getName(), e.getMessage(), e);

            getMessageList().add(new AssistantMessage("处理时遇到了错误：" + e.getMessage()));

            return false;

        }

    }



    /**

     * 行动阶段 - 执行工具调用并处理结果

     *

     * 使用 ToolCallingManager 执行工具，更新消息历史。

     * 检测到调用 doTerminate 工具时，将 Agent 状态设为 FINISHED。

     *

     * @return 工具执行结果的格式化字符串

     */

    @Override

    public String act() {

        if (!toolCallChatResponse.hasToolCalls()) {

            return "没有工具需要调用";

        }



        // 执行工具调用

        Prompt prompt = new Prompt(getMessageList(), this.chatOptions);

        ToolExecutionResult toolExecutionResult = toolCallingManager

                .executeToolCalls(prompt, toolCallChatResponse);



        // 更新消息上下文（包含 AssistantMessage 和 ToolResponseMessage）

        setMessageList(toolExecutionResult.conversationHistory());



        // 获取工具响应消息

        ToolResponseMessage toolResponseMessage = (ToolResponseMessage)

                CollUtil.getLast(toolExecutionResult.conversationHistory());



        // 检查是否调用了终止工具

        boolean terminateToolCalled = toolResponseMessage.getResponses().stream()

                .anyMatch(response -> response.name().equals("doTerminate"));



        if (terminateToolCalled) {

            log.info("{}调用了终止工具，任务结束", getName());

            setState(AgentState.FINISHED);

        }



        // 格式化并返回结果

        String results = toolResponseMessage.getResponses().stream()

                .map(response -> String.format("工具 %s 返回的结果：%s",

                        response.name(), response.responseData()))

                .collect(Collectors.joining("\n"));



        log.info("工具执行结果:\n{}", results);

        return results;

    }

}