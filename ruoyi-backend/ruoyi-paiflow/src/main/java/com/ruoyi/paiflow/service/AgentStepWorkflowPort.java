package com.ruoyi.paiflow.service;
/** 仅067可信步骤的中心内部子流程端口；执行事实复用043父子Run关系。 */
public interface AgentStepWorkflowPort {
 void submit(AgentStepPorts.Snapshot snapshot,AgentStepPorts.Step step,AgentStepPorts.Sink sink);
 AgentStepPorts.StopResult stop(AgentStepPorts.Snapshot snapshot,AgentStepPorts.Step step);
}
