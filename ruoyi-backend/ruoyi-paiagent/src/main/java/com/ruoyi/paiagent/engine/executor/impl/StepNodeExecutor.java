package com.ruoyi.paiagent.engine.executor.impl;

import org.springframework.stereotype.Component;

/**
 * 阶跃星辰(Step) 节点执行器
 * 基于 OpenAI 兼容接口实现
 */
@Component("paiagentStepNodeExecutor")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="paiagent", name="enabled", havingValue="true")
public class StepNodeExecutor extends AbstractLLMNodeExecutor {

    @Override
    protected String getNodeType() {
        return "step";
    }
}
