package com.yupi.yuaiagent.agent;



import cn.hutool.core.util.StrUtil;

import com.yupi.yuaiagent.agent.model.AgentState;

import lombok.Data;

import lombok.extern.slf4j.Slf4j;

import cn.knowflow.vendor.springai.chat.client.ChatClient;

import cn.knowflow.vendor.springai.chat.messages.Message;

import cn.knowflow.vendor.springai.chat.messages.UserMessage;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;



import java.io.IOException;

import java.util.ArrayList;

import java.util.List;

import java.util.concurrent.CompletableFuture;



/**

 * AI Agent 抽象基类 - 自主智能体的核心骨架

 * 提供状态管理、消息历史、步骤控制等基础功能，子类实现具体的 step() 逻辑。

 *

 * @author yupi

 * @see ReActAgent ReAct 模式实现

 * @see AgentState Agent 状态枚举

 */

@Data

@Slf4j

public abstract class BaseAgent {



    private String name;



    private String systemPrompt;



    private String nextStepPrompt;



    private AgentState state = AgentState.IDLE;



    private int currentStep = 0;



    private int maxSteps = 10;



    private ChatClient chatClient;



    /**

     * 消息历史列表

     * 包含 UserMessage、AssistantMessage、ToolResponseMessage 等完整对话上下文

     */

    private List<Message> messageList = new ArrayList<>();



    /**

     * 同步运行 Agent

     * @param userPrompt 用户输入的任务描述

     * @return 所有步骤的执行结果

     * @throws RuntimeException 如果状态不是 IDLE 或 userPrompt 为空

     */

    public String run(String userPrompt) {

        if (this.state != AgentState.IDLE) {

            throw new RuntimeException("Cannot run agent from state: " + this.state);

        }

        if (StrUtil.isBlank(userPrompt)) {

            throw new RuntimeException("Cannot run agent with empty user prompt");

        }



        this.state = AgentState.RUNNING;



        messageList.add(new UserMessage(userPrompt));



        List<String> results = new ArrayList<>();

        try {

            for (int i = 0; i < maxSteps && state != AgentState.FINISHED; i++) {

                int stepNumber = i + 1;

                currentStep = stepNumber;



                log.info("Executing step {}/{}", stepNumber, maxSteps);



                String stepResult = step();

                String result = "Step " + stepNumber + ": " + stepResult;

                results.add(result);

            }



            if (currentStep >= maxSteps && state != AgentState.FINISHED) {

                state = AgentState.FINISHED;

                results.add("Terminated: Reached max steps (" + maxSteps + ")");

                log.warn("Agent {} reached max steps limit: {}", name, maxSteps);

            }



            return String.join("\n", results);



        } catch (Exception e) {

            state = AgentState.ERROR;

            log.error("Error executing agent {}: {}", name, e.getMessage(), e);

            return "执行错误: " + e.getMessage();



        } finally {

            this.cleanup();

        }

    }



    /**

     * 流式运行 Agent（SSE 方式）

     * 使用 Server-Sent Events 实时推送每一步的执行结果

     * @param userPrompt 用户输入的任务描述

     * @return SseEmitter 对象

     */

    public SseEmitter runStream(String userPrompt) {

        SseEmitter sseEmitter = new SseEmitter(300000L);



        com.ruoyi.knowflow.KnowFlowExecution.runAsync(() -> {

            try {

                if (this.state != AgentState.IDLE) {

                    sseEmitter.send("错误：无法从状态 " + this.state + " 运行代理");

                    sseEmitter.complete();

                    return;

                }

                if (StrUtil.isBlank(userPrompt)) {

                    sseEmitter.send("错误：不能使用空提示词运行代理");

                    sseEmitter.complete();

                    return;

                }

            } catch (Exception e) {

                sseEmitter.completeWithError(e);

                return;

            }



            this.state = AgentState.RUNNING;

            messageList.add(new UserMessage(userPrompt));

            List<String> results = new ArrayList<>();



            try {

                for (int i = 0; i < maxSteps && state != AgentState.FINISHED; i++) {

                    int stepNumber = i + 1;

                    currentStep = stepNumber;



                    log.info("Executing step {}/{}", stepNumber, maxSteps);



                    String stepResult = step();

                    String result = "Step " + stepNumber + ": " + stepResult;

                    results.add(result);



                    sseEmitter.send(result);

                }



                if (currentStep >= maxSteps && state != AgentState.FINISHED) {

                    state = AgentState.FINISHED;

                    String terminateMsg = "执行结束：达到最大步骤（" + maxSteps + "）";

                    results.add(terminateMsg);

                    sseEmitter.send(terminateMsg);

                }



                sseEmitter.complete();



            } catch (Exception e) {

                state = AgentState.ERROR;

                log.error("Error executing agent {}: {}", name, e.getMessage(), e);

                try {

                    sseEmitter.send("执行错误：" + e.getMessage());

                    sseEmitter.complete();

                } catch (IOException ex) {

                    sseEmitter.completeWithError(ex);

                }

            } finally {

                this.cleanup();

            }

        });



        sseEmitter.onTimeout(() -> {

            this.state = AgentState.ERROR;

            this.cleanup();

            log.warn("SSE connection timeout for agent {}", name);

        });



        sseEmitter.onError(throwable -> {

            this.state = AgentState.ERROR;

            this.cleanup();

            log.error("SSE error for agent {}: {}", name, throwable.getMessage());

        });



        sseEmitter.onCompletion(() -> {

            if (this.state == AgentState.RUNNING) {

                this.state = AgentState.FINISHED;

            }

            this.cleanup();

            log.info("SSE connection completed for agent {}", name);

        });



        return sseEmitter;

    }



    /**

     * 执行单个步骤

     * @return 本步骤的执行结果描述

     */

    public abstract String step();



    /**

     * 清理资源

     */

    protected void cleanup() {

    }

}

