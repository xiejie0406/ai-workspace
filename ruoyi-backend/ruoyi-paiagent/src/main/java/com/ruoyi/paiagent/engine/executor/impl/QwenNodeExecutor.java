package com.ruoyi.paiagent.engine.executor.impl;

import org.springframework.stereotype.Component;

/**
 * 通义千问(Qwen) 节点执行器
 * 基于Spring AI Alibaba实现
 */
@Component("paiagentQwenNodeExecutor")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="paiagent", name="enabled", havingValue="true")
public class QwenNodeExecutor extends AbstractLLMNodeExecutor {
    
    @Override
    protected String getNodeType() {
        return "qwen";
    }
}
