package com.ruoyi.paiflow.service;
import java.util.function.Function;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
/** 067只借用063真实Run/lease与父操作事务，绝不维护第二套父任务状态。 */
@Component @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class AgentStepParentAdapter implements AgentStepPorts.ParentPort {
 private final ObjectProvider<AgentWorkerOperationService> operations;public AgentStepParentAdapter(ObjectProvider<AgentWorkerOperationService> operations){this.operations=operations;}
 private AgentWorkerOperationService service(){var value=operations.getIfAvailable();if(value==null)throw ModelOperationJson.error("Agent父执行账本未装配",503);return value;}
 public <T>T authorized(AgentStepPorts.Command command,Function<AgentStepPorts.Snapshot,T> action){return service().authorizedStep(command,action);}
 public <T>T current(String operationId,Function<AgentStepPorts.Snapshot,T> action){return service().currentStep(operationId,action);}
 public void complete(AgentStepPorts.Snapshot snapshot,String completionJson){service().completeSteps(snapshot,completionJson);}
}
