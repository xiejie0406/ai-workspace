package com.yupi.yuaiagent.agent;



import lombok.Data;

import lombok.EqualsAndHashCode;

import lombok.extern.slf4j.Slf4j;



/**

 * ReAct Agent 抽象类 - 实现推理与行动的循环模式

 * <p>

 * ReAct (Reasoning + Acting) 是一种让 LLM 交替进行推理和行动的范式。

 * 通过循环执行"思考-行动-观察"三阶段，实现复杂任务的自主分解与执行。

 *

 * TODO: 记录完整的思考链，便于调试和分析

 * TODO: 当行动失败时，自动进行反思和重试

 * TODO: 限制单次思考的复杂度，避免过度思考

 *

 * @author yupi

 * @see BaseAgent

 * @see ToolCallAgent

 * @see <a href="https://arxiv.org/abs/2210.03629">ReAct Paper</a>

 */

@EqualsAndHashCode(callSuper = true)

@Data

@Slf4j

public abstract class ReActAgent extends BaseAgent {



    /**

     * 思考阶段 - 分析当前状态，决定下一步行动

     * <p>

     * 分析用户需求、回顾已执行步骤、评估目标差距，决定是否需要调用工具。

     *

     * @return true 表示需要执行行动（调用 act()），false 表示无需行动

     */

    public abstract boolean think();



    /**

     * 行动阶段 - 执行决定的行动（通常是工具调用）

     * <p>

     * 执行工具、处理结果、更新消息历史、检查是否调用终止工具。

     *

     * @return 行动执行结果的描述

     */

    public abstract String act();



    /**

     * 执行单个步骤：思考 -> 行动

     * <p>

     * 先调用 think() 进行思考，如果需要行动则调用 act() 执行。

     * 异常会被捕获并返回错误信息，由 BaseAgent.run() 统一处理状态变更。

     *

     * @return 步骤执行结果

     */

    @Override

    public String step() {

        try {

            // 思考阶段

            log.debug("Agent {} entering think phase", getName());

            boolean shouldAct = think();



            // 判断是否需要行动

            if (!shouldAct) {

                log.debug("Agent {} decided no action needed", getName());

                return "思考完成 - 无需行动";

            }



            // 行动阶段

            log.debug("Agent {} entering act phase", getName());

            return act();



        } catch (Exception e) {

            log.error("Agent {} step execution failed: {}", getName(), e.getMessage(), e);

            return "步骤执行失败：" + e.getMessage();

        }

    }

}

