"""中心已重建输出的原VariablePool失败投影；不实例化业务节点或访问外部服务。"""
from types import SimpleNamespace


def compile_node_failure(document):
    from workflow.engine.entities.workflow_dsl import Node
    from workflow.engine.entities.variable_pool import VariablePool
    from workflow.engine.node import NodeExecutionTemplate
    from workflow.engine.nodes.entities.node_run_result import NodeRunResult, WorkflowNodeExecutionStatus
    from workflow.exception.e import CustomException
    from workflow.extensions.otlp.trace.span import Span

    if set(document) != {'protocol', 'node', 'outputs'} or document['protocol'] != 'paiflow.node-failure-semantics.v1':
        raise ValueError('fixed node failure fields')
    if not isinstance(document['outputs'], dict) or len(document['outputs']) > 256:
        raise ValueError('fixed node output budget')
    node = Node.model_validate(document['node'])
    pool = VariablePool([node])
    template = NodeExecutionTemplate.__new__(NodeExecutionTemplate)
    template.node = SimpleNamespace(node_id=node.id)
    result = NodeRunResult(node_id=node.id, alias_name=node.id, node_type=node.id.split('::')[0],
                           status=WorkflowNodeExecutionStatus.SUCCEEDED, outputs=document['outputs'])
    try:
        template._add_default_node_variables(result, pool, Span())
        failure = None
    except CustomException as error:
        failure = {'code': error.code, 'message': error.message, 'cause': None}
    return {'protocol': 'paiflow.node-failure-semantics.v1', 'state': 'COMPLETE', 'failure': failure}
