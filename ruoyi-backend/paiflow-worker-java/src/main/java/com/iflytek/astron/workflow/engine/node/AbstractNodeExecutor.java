package com.iflytek.astron.workflow.engine.node;

import com.ruoyi.paiflow.worker.service.ExecutionScope;
import com.ruoyi.paiflow.worker.service.JavaNodeAttemptScope;
import com.ruoyi.paiflow.worker.service.WorkerException;

import cn.hutool.core.util.BooleanUtil;
import com.alibaba.fastjson2.JSON;
import com.iflytek.astron.workflow.engine.VariablePool;
import com.iflytek.astron.workflow.engine.constants.ErrorStrategyEnum;
import com.iflytek.astron.workflow.engine.constants.NodeExecStatusEnum;
import com.iflytek.astron.workflow.engine.constants.NodeTypeEnum;
import com.iflytek.astron.workflow.engine.domain.NodeRunResult;
import com.iflytek.astron.workflow.engine.domain.NodeState;
import com.iflytek.astron.workflow.engine.domain.chain.InputItem;
import com.iflytek.astron.workflow.engine.domain.chain.Node;
import com.iflytek.astron.workflow.engine.domain.chain.RetryConfig;
import com.iflytek.astron.workflow.engine.domain.chain.Value;
import com.iflytek.astron.workflow.engine.node.callback.WorkflowMsgCallback;
import com.iflytek.astron.workflow.engine.util.AsyncUtil;
import com.iflytek.astron.workflow.engine.util.FlowUtil;
import com.iflytek.astron.workflow.exception.ErrorCode;
import com.iflytek.astron.workflow.exception.NodeCustomException;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Abstract base class for node executors
 * Provides common functionality for all node types
 */
@Slf4j
public abstract class AbstractNodeExecutor implements NodeExecutor {

    @Override
    public NodeRunResult execute(NodeState nodeState) {
        ExecutionScope.current();
        Node node = nodeState.node();

        RetryConfig retryConfig = node.getData().getRetryConfig();
        int maxRetries=retryConfig!=null&&BooleanUtil.isTrue(retryConfig.getShouldRetry())&&retryConfig.getMaxRetries()!=null?retryConfig.getMaxRetries():0;
        if(maxRetries<0)throw new WorkerException("VERSION_CONFLICT","固定重试次数不能为负数");
        while (true) {
            ExecutionScope.current();
            int ordinal=node.getExecutedCount().getAndIncrement();
            NodeRunResult res;
            try(var attempt=JavaNodeAttemptScope.open(node.getId(),ordinal)) {
                res=retryConfig==null?doExecute(nodeState):doExecuteWithTimeout(nodeState,retryConfig);
            }
            if(res.getStatus()==null||res.getStatus().isSuccess())return res;
            // 真实操作已登记但未停止时，不允许重派或以customOutput继续下游。
            ExecutionScope.current().requireNodeFailureStopped(node.getId(),ordinal);
            if(ordinal>=maxRetries)try(var attempt=JavaNodeAttemptScope.open(node.getId(),ordinal)){return finalErrorResponse(nodeState,res);}
            this.handleRetryWait(retryConfig,ordinal+1);
        }
    }

    private void handleRetryWait(RetryConfig retryConfig, int retryCount) {
        if (retryConfig.getRetryInterval() == null || retryConfig.getRetryInterval() <= 0) {
            return;
        }
        if(!Float.isFinite(retryConfig.getRetryInterval()))throw new WorkerException("VERSION_CONFLICT","固定退避间隔须有限");

        long intervalMillis = (long) (retryConfig.getRetryInterval() * 1000);
        long waitTime;

        Integer strategy = retryConfig.getRetryStrategy();
        if (strategy == null) {
            strategy = 0; // Default to fixed
        }

        switch (strategy) {
            case 0: // 固定间隔
                waitTime = intervalMillis;
                break;
            case 1: // 线性退避
                try{waitTime = Math.multiplyExact(intervalMillis,retryCount);}catch(ArithmeticException overflow){throw new WorkerException("VERSION_CONFLICT","线性退避溢出",overflow);}
                break;
            case 2: // 指数退避
                double exponential=intervalMillis * Math.pow(2, retryCount - 1);
                if(!Double.isFinite(exponential)||exponential>Long.MAX_VALUE)throw new WorkerException("VERSION_CONFLICT","指数退避溢出");
                waitTime = (long) exponential;
                break;
            default:
                waitTime = intervalMillis;
        }

        if (waitTime > 0) {
            try {
                while(waitTime>0){ExecutionScope.current();long slice=Math.min(50,waitTime);long started=System.nanoTime();Thread.sleep(slice);waitTime-=Math.max(1,TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-started));}
            } catch (InterruptedException e) {
                log.warn("Retry wait interrupted", e);
                Thread.currentThread().interrupt();
                throw new WorkerException("RUN_CANCELLED","重试退避已中断",e);
            }
        }
    }

    protected NodeRunResult doExecuteWithTimeout(NodeState nodeState, RetryConfig retryConfig) {
        if (retryConfig.timeOutEnabled()) {
            // 设置了超时时间的场景
            try {
                return AsyncUtil.callWithTimeLimit(retryConfig.toMillis(), TimeUnit.MILLISECONDS,
                        JavaNodeAttemptScope.capture(() -> this.doExecute(nodeState)));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();throw new WorkerException("RUN_CANCELLED","节点等待已中断",e);
            } catch (TimeoutException e) {
                ExecutionScope scope=ExecutionScope.current();
                int ordinal=JavaNodeAttemptScope.ordinal(nodeState.node().getId());
                JavaNodeAttemptScope.invalidate();
                scope.stopNodeAttempt(nodeState.node().getId(),ordinal);
                // 返回超时异常
                NodeRunResult result = new NodeRunResult();
                result.setError(new NodeCustomException(ErrorCode.TIMEOUT_ERROR));
                return errorResponse(nodeState, result);
            } catch (Exception e) {
                rethrowControlled(e);
                // 节点执行出现了非预期的异常
                NodeRunResult result = new NodeRunResult();
                result.setError(new NodeCustomException(ErrorCode.NODE_RUN_ERROR, e.getMessage()));
                return errorResponse(nodeState, result);
            }
        } else {
            return this.doExecute(nodeState);
        }
    }

    protected NodeRunResult doExecute(NodeState nodeStage) {
        Node node = nodeStage.node();
        WorkflowMsgCallback callback = nodeStage.callback();
        VariablePool variablePool = nodeStage.variablePool();
        String nodeId = node.getId();
        NodeTypeEnum nodeType = node.getNodeType();

        log.info("Executing node: {} (type: {})", nodeId, nodeType);

        // 开始执行节点
        callback.onNodeStart(0, node.getId(), node.getData().getNodeMeta().getAliasName());

        // Resolve inputs
        Map<String, Object> resolvedInputs = node.getNodeType() == NodeTypeEnum.START ? variablePool.get(node.getId()) : resolveInputs(node, variablePool);
        try {
            // Execute node
            if (log.isDebugEnabled()) {
                log.debug("Executing start nodeId: {}, inputCount: {}", node.getId(), resolvedInputs.size());
            }
            NodeRunResult executeRes = executeNode(nodeStage, resolvedInputs);

            // Store outputs to variable pool
            JavaNodeAttemptScope.write(()->storeOutputs(node, executeRes.getOutputs(), variablePool));

            // Node 执行结束，结果回传
            if (executeRes.getStatus() == null || executeRes.getStatus().isSuccess()) {
                successResponse(nodeStage, executeRes);
            } else {
                errorResponse(nodeStage, executeRes);
            }
            return executeRes;
        } catch (NodeCustomException e) {
            log.error("NodeCustomException executing node {}: {}", nodeId, e.getMessage(), e);
            NodeRunResult result = new NodeRunResult();
            result.setInputs(resolvedInputs);
            result.setError(e);
            return errorResponse(nodeStage, result);
        } catch (Exception e) {
            rethrowControlled(e);
            log.error("Exception executing node {}: {}", nodeId, e.getMessage(), e);
            NodeRunResult result = new NodeRunResult();
            result.setInputs(resolvedInputs);
            result.setError(new NodeCustomException(ErrorCode.NODE_RUN_ERROR, e.getMessage()));
            return errorResponse(nodeStage, result);
        }
    }


    /**
     * Execute the node-specific logic
     * Subclasses must implement this method
     *
     * @param nodeState workflow nodeState
     * @param inputs    input values
     * @throws Exception if execution fails
     */
    protected abstract NodeRunResult executeNode(NodeState nodeState, Map<String, Object> inputs) throws Exception;

    /**
     * Resolve all inputs for this node
     * Handles both literal values and variable references
     *
     * @param node         workflow node
     * @param variablePool variable pool
     * @return map of resolved input values
     */
    protected Map<String, Object> resolveInputs(Node node, VariablePool variablePool) {
        Map<String, Object> resolvedInputs = new HashMap<>();
        if (node.getNodeType() == NodeTypeEnum.START) resolvedInputs.putAll(variablePool.get(node.getId()));

        if (node.getData().getInputs() == null || node.getData().getInputs().isEmpty()) {
            log.debug("No inputs defined for node {}", node.getId());
            return resolvedInputs;
        }

        for (InputItem input : node.getData().getInputs()) {
            String inputName = input.getName();
            if (node.getNodeType() == NodeTypeEnum.START && resolvedInputs.containsKey(inputName)) continue;

            if (input.getSchema() == null || input.getSchema().getValue() == null) {
                log.warn("Input '{}' has no schema or value", inputName);
                continue;
            }

            Value value = input.getSchema().getValue();

            if (value.isReference()) {
                // 引用其他节点的输出作为这个节点的输入
                if (value.getContent() instanceof java.util.Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, String> refMap = (Map<String, String>) value.getContent();
                    String refNodeId = refMap.get("nodeId");
                    String refName = refMap.get("name");

                    if (refNodeId != null && refName != null) {
                        // 说明 refName 可以是形如 xxx.yyy 的格式，其中 xxx 为 node的输出，yyy 为输出对象的某一个属性
                        Object refValue = variablePool.get(refNodeId, refName);
                        resolvedInputs.put(inputName, refValue);
                        if (log.isDebugEnabled()) {
                            log.debug("Resolved input '{}' from reference {}.{}", inputName, refNodeId, refName);
                        }
                    }
                } else {
                    log.warn("Reference content is not a Map for input '{}'", inputName);
                }
            } else {
                // 直接将value作为输入参数
                resolvedInputs.put(inputName, value.getContent());
                if (log.isDebugEnabled()) {
                    log.debug("Resolved literal input '{}'", inputName);
                }
            }
        }

        return resolvedInputs;
    }

    /**
     * 将node的输出结果，保存到变量池，用于初始化其他node启动的输入参数
     *
     * @param node         workflow node
     * @param outputs      output values produced by the node
     * @param variablePool variable pool
     */
    protected void storeOutputs(Node node, Map<String, Object> outputs, VariablePool variablePool) {
        String nodeId = node.getId();

        for (Map.Entry<String, Object> entry : outputs.entrySet()) {
            String outputName = entry.getKey();
            Object outputValue = entry.getValue();

            if (outputValue == null) {
                continue;
            }

            variablePool.set(nodeId, outputName, outputValue);

            if (log.isDebugEnabled()) {
                log.debug("Stored output: {}.{}", nodeId, outputName);
            }
        }
    }


    /**
     * 构建节点执行的成功状态
     *
     * @param nodeState 节点状态
     * @param result    节点运行结果
     * @return 节点执行状态枚举值
     */
    protected void successResponse(NodeState nodeState, NodeRunResult result) {
        ExecutionScope.current();
        Node node = nodeState.node();
        WorkflowMsgCallback callback = nodeState.callback();
        switch (nodeState.node().getNodeType()) {
            case START ->
                    callback.onStartNodeExecuted(node.getId(), node.getData().getNodeMeta().getAliasName(), result);
            case END -> callback.onEndNodeExecuted(node.getId(), node.getData().getNodeMeta().getAliasName(), result);
            default -> callback.onNodeEnd(node.getId(), node.getData().getNodeMeta().getAliasName(), result);
        }
    }


    /**
     * 构建节点执行的错误状态
     *
     * @param nodeState 节点状态
     * @param result    节点运行结果
     * @return 节点执行状态枚举值
     */
    private NodeRunResult errorResponse(NodeState nodeState, NodeRunResult result) {
        if(JavaNodeAttemptScope.bound()) {
            // 中间轮只保留失败，不提前写customOutput或发最终错误分支事件。
            result.setStatus(NodeExecStatusEnum.ERR_RETRY);
            return result;
        }
        return finalErrorResponse(nodeState,result);
    }
    private NodeRunResult finalErrorResponse(NodeState nodeState,NodeRunResult result) {
        ExecutionScope.current();
        Node node = nodeState.node();
        RetryConfig retryConfig = node.getData().getRetryConfig();
        VariablePool variablePool = nodeState.variablePool();
        NodeCustomException e = result.getError();
        if (e == null) e = new NodeCustomException(ErrorCode.NODE_RUN_ERROR);
        WorkflowMsgCallback callback = nodeState.callback();
        log.warn("节点执行异常，进入异常分支流程: {}", node.getId(), e);
        if (retryConfig == null) {
            // 直接进入中断流程
            result.setError(e);
            result.setStatus(NodeExecStatusEnum.ERR_INTERUPT);
            callback.onNodeInterrupt(FlowUtil.genInterruptEventId(), Map.of(), node.getId(), node.getData().getNodeMeta().getAliasName(), e.getCode(), "interrupt", false);
            return result;
        }

        ErrorStrategyEnum errorStrategy = ErrorStrategyEnum.fromCode(retryConfig.getErrorStrategy()==null?0:retryConfig.getErrorStrategy());
        Map<String, Object> customOutput = retryConfig.getCustomOutput();
        if (errorStrategy == ErrorStrategyEnum.ERR_CODE) {
            // 错误码的场景
            storeOutputs(node, customOutput, variablePool);
            result.setOutputs(customOutput);
            result.setError(e);
            result.setErrorOutputs(customOutput);
            result.setStatus(NodeExecStatusEnum.ERR_CODE_MSG);
            callback.onNodeEnd(node.getId(), node.getData().getNodeMeta().getAliasName(), result);
            return result;
        } else if (errorStrategy == ErrorStrategyEnum.ERR_CONDITION) {
            // 错误分支
            result.setError(e);
            result.setErrorOutputs(customOutput);
            result.setStatus(NodeExecStatusEnum.ERR_FAIL_CONDITION);
            callback.onNodeEnd(node.getId(), node.getData().getNodeMeta().getAliasName(), result);
            return result;
        } else {
            // 异常中断流程
            result.setError(e);
            result.setErrorOutputs(customOutput);
            result.setStatus(NodeExecStatusEnum.ERR_INTERUPT);
            callback.onNodeInterrupt(FlowUtil.genInterruptEventId(), customOutput, node.getId(), node.getData().getNodeMeta().getAliasName(), e.getCode(), "interrupt", false);
            return result;
        }
    }
    private static void rethrowControlled(Throwable failure) {
        Throwable current=failure;
        for(int depth=0;current!=null&&depth<32;depth++,current=current.getCause()) {
            if(current instanceof WorkerException controlled) {
                if(!"NODE_EXECUTION_FAILED".equals(controlled.getCode()))throw controlled;
                return;
            }
        }
    }
}
