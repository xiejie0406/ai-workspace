"""中心私有原Agent策略重放。只消费真实账本，不调用网络、数据库或用户代码。"""
from __future__ import annotations

import asyncio
import copy
import hashlib
import json
import sys
from contextlib import contextmanager, ExitStack
from unittest.mock import patch

if not __package__:
    # -I固定文件入口：不依赖cwd/PYTHONPATH，也不读取Worker提供的模块路径。
    from pathlib import Path
    sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
    __package__ = 'worker'

MAX_BYTES = 8 * 1024 * 1024


def canonical(value):
    return json.dumps(value, ensure_ascii=False, sort_keys=True, separators=(',', ':'), allow_nan=False)


def digest(value):
    return hashlib.sha256(canonical(value).encode()).hexdigest()


class NextCapability(BaseException):
    """不能被原算法的供应商Exception处理吞掉的私有控制信号。"""
    def __init__(self, decision):
        self.decision = decision

class ReplayInvalid(BaseException):
    """账本不符直接拒绝，不让原供应商异常转换器吞掉根因。"""
    pass


class Tape:
    def __init__(self, entries):
        if not isinstance(entries, list) or len(entries) > 256:
            raise ValueError('invalid transcript')
        self.entries, self.index = copy.deepcopy(entries), 0

    def call(self, kind, resource, request):
        decision = {'kind': kind, 'resourceId': resource, 'request': request}
        decision['requestHash'] = digest(request)
        decision['requestCanonical'] = canonical(request)
        if self.index == len(self.entries):
            raise NextCapability(decision)
        entry = self.entries[self.index]
        if (not isinstance(entry, dict) or set(entry) != {'kind', 'resourceId', 'requestHash', 'result'}
                or any(entry[key] != decision[key] for key in ('kind', 'resourceId', 'requestHash'))):
            raise ReplayInvalid('transcript does not match original next capability')
        self.index += 1
        return copy.deepcopy(entry['result'])


@contextmanager
def no_effects(epoch, agent_clock=True):
    # 原库仅读取时间用于提示/trace。进程是单次调用，全部补丁在退出时恢复。
    from datetime import datetime, timezone
    import socket
    text = datetime.fromtimestamp(epoch, timezone.utc).strftime('%Y-%m-%d %H:%M:%S')
    def denied(*args, **kwargs):
        raise RuntimeError('private replay forbids side effects')
    with ExitStack() as guards:
        if agent_clock:
            from agent.engine.nodes.base import RunnerBase
            guards.enter_context(patch.object(RunnerBase, 'cur_time', staticmethod(lambda: text)))
        for guard in (patch('time.time', lambda: epoch), patch.object(socket.socket, 'connect', denied),
                      patch.object(socket.socket, 'connect_ex', denied), patch('socket.create_connection', denied),
                      patch('socket.getaddrinfo', denied), patch('subprocess.Popen', denied), patch('os.system', denied)):
            guards.enter_context(guard)
        yield


async def replay(document):
    from agent.common_imports import Span, NodeTrace
    from agent.domain.models.base import BaseLLMModel
    from agent.service.plugin.base import PluginResponse
    from agent.service.plugin.workflow import ResponseContext
    from openai.types.chat.chat_completion_chunk import ChatCompletionChunk
    from .agent_factory import build_original_agent

    required = {'protocol', 'payload', 'resources', 'context', 'modelResourceId', 'fixedClockEpoch', 'transcript'}
    if not isinstance(document, dict) or set(document) != required or document['protocol'] != 'paiflow.agent-replay.v1':
        raise ValueError('invalid private replay protocol')
    payload, resources, context = document['payload'], document['resources'], document['context']
    descriptor = resources[context['agentResourceId']]
    selected = descriptor['dependencySelections']
    tape = Tape(document['transcript'])
    model_id = document['modelResourceId']
    frames = []
    epoch = document['fixedClockEpoch']
    if type(epoch) not in (int, float) or not 0 <= epoch <= 4102444800:
        raise ValueError('invalid fixed clock')

    class ReplayModel(BaseLLMModel):
        llm: object = None
        async def create_completion(self, messages, stream):
            if stream is not True:
                raise ValueError('original model must stream')
            result = tape.call('MODEL', model_id, {'model': self.name, 'messages': messages, 'stream': True})
            if not isinstance(result, dict) or set(result) != {'frames'} or not isinstance(result['frames'], list):
                raise ValueError('invalid persisted model receipt')
            async def chunks():
                for frame in result['frames']:
                    yield ChatCompletionChunk.model_validate(frame)
            return chunks()

    async def model_factory(name):
        if name != payload['model_config']['domain']:
            raise ValueError('model changed')
        return ReplayModel(name=name)

    # 使用每个tool operation的固定schema；原factory负责真实名称/参数解析和x-from组装。
    tools, servers, workflows = [], [], []
    groups = descriptor.get('dependencyGroups', {})
    for selection, identifier in selected.items():
        fixed = resources[identifier]
        if selection.startswith('tool:'):
            for item in groups.get(selection, [identifier]):
                fixed = resources[item]
                schema = copy.deepcopy(fixed['openApiSchema'])
                schema['paths'] = {path: allowed for path, methods in schema['paths'].items()
                    if (allowed := {method: value for method, value in methods.items()
                        if isinstance(value, dict) and value.get('operationId') == fixed['operationId']})}
                if sum(map(len, schema['paths'].values())) != 1:
                    raise ValueError('tool operation not unique')
                tools.append({'id': fixed['pluginId'], 'version': fixed['legacyVersion'], 'schema': canonical(schema)})
        elif selection.startswith('mcp:'):
            servers.append({'server_id': fixed['legacyServerId'], 'server_url': '', 'server_status': 0, 'tools': fixed['tools']})
        elif selection.startswith('workflow:'):
            workflows.append(fixed['workflowSchema'])

    def resource_for_tool(runner):
        key = f'tool:{runner.tool_id}:{runner.version}'
        matches = [item for item in groups.get(key, [selected.get(key)]) if item in resources
                   and resources[item].get('operationId') == runner.operation_id]
        if len(matches) != 1:
            raise ValueError('tool not uniquely pinned')
        return matches[0]

    async def tool_executor(runner, inputs, span):
        identifier = resource_for_tool(runner)
        body_schema = runner.method_schema.get('requestBody', {}).get('content', {}).get('application/json', {}).get('schema', {})
        header, query = runner.assemble_parameters(inputs, {})
        body = runner.assemble_body(body_schema, inputs, {})
        message = {key: runner.dumps(value) for key, value in {'header': header, 'query': query, 'body': body}.items() if value}
        request = {'actionInput': inputs, 'legacyPayload': {'header': {'app_id': runner.app_id, 'uid': runner.uid},
            'parameter': {'tool_id': runner.tool_id, 'version': runner.version, 'operation_id': runner.operation_id},
            'payload': {'message': message}}}
        result = tape.call('TOOL', identifier, request)
        return PluginResponse(code=result['header']['code'], sid=span.sid, start_time=int(epoch*1000), end_time=int(epoch*1000), result=result)

    async def mcp_executor(runner, inputs, span):
        identifier = selected[f'mcp:{runner.server_id}']
        if runner.server_url or runner.name not in {item['name'] for item in resources[identifier]['tools']}:
            raise ValueError('MCP not pinned')
        result = tape.call('MCP', identifier, {'mcp_server_id': runner.server_id, 'tool_name': runner.name, 'tool_args': inputs, 'sid': context['runId']})
        return PluginResponse(code=result['code'], sid=span.sid, start_time=int(epoch*1000), end_time=int(epoch*1000), result=result)

    async def workflow_executor(runner, inputs, span):
        identifier = selected[f'workflow:{runner.flow_id}']
        result = tape.call('WORKFLOW', identifier, {'flowId': runner.flow_id, 'inputs': inputs})
        for frame in result['frames']:
            ctx = ResponseContext(code=frame.get('code', 0), sid=span.sid, start_time=int(epoch*1000), end_time=int(epoch*1000), action_input=inputs)
            if ctx.code:
                yield runner._create_error_response(ctx, frame)
            elif frame.get('choices'):
                delta = frame['choices'][0]['delta']
                yield runner._create_success_response(ctx, delta.get('content', ''), delta.get('reasoning_content', ''))

    async def knowledge_executor(params, query, span):
        matches = [identifier for selection, identifier in selected.items() if selection.startswith('knowledge:')
                   and resources[identifier].get('provider') == params.rag_type
                   and resources[identifier].get('repoIds') == params.repo_ids
                   and (resources[identifier].get('docIds') or []) == params.doc_ids]
        if len(matches) != 1:
            raise ValueError('knowledge not uniquely pinned')
        request = {'query': query, 'topN': params.top_k, 'scoreThreshold': params.score_threshold,
                   'ragType': params.rag_type, 'match': {'repo_ids': params.repo_ids, 'doc_ids': params.doc_ids}}
        return tape.call('KNOWLEDGE', matches[0], request)

    with no_effects(epoch):
        span = Span(app_id=context.get('appId', ''), uid=context.get('userId', ''), chat_id=context.get('chatId', ''), sid=context['runId'])
        trace = NodeTrace(service_id=context['operationId'], sid=context['runId'], sub='agent')
        try:
            runner = await build_original_agent(payload, span=span, model_factory=model_factory, tool_schemas=tools,
                tool_executor=tool_executor, mcp_servers=servers, mcp_executor=mcp_executor,
                workflow_schemas=workflows, workflow_executor=workflow_executor, knowledge_executor=knowledge_executor,
                app_id=context.get('appId', ''), uid=context.get('userId', ''))
            async for chunk in runner.run(span, trace):
                frames.append(chunk.model_dump(mode='json'))
                if len(frames) > 10000 or len(canonical(frames).encode()) > MAX_BYTES:
                    raise ValueError('original Agent output budget exceeded')
        except NextCapability as next_call:
            if tape.index != len(tape.entries):
                raise ValueError('unconsumed transcript')
            return {'protocol': 'paiflow.agent-replay.v1', 'state': 'NEXT', 'ordinal': tape.index, 'next': next_call.decision}
        if tape.index != len(tape.entries):
            raise ValueError('unconsumed transcript')
        trace.set_end()
        frames.append({'code': 0, 'message': 'success', 'choices': [{'index': 0, 'delta': {}, 'finish_reason': 'stop'}],
                       'usage': trace.usage.model_dump()})
        # 原Node首choice与工具Markdown纯算法复用；具体输出标识只能来自中心固定节点。
        from workflow.engine.nodes.util.frame_processor import extract_tool_calls_content
        answer, reasoning = [], []
        for frame in frames:
            choices = frame.get('choices', [{}])
            if not choices:
                break
            choice = choices[0]
            delta = choice.get('delta') or {}
            if delta.get('content'):
                answer.append(delta['content'])
            if delta.get('reasoning_content'):
                reasoning.append(delta['reasoning_content'])
            if delta.get('tool_calls'):
                reasoning.append(extract_tool_calls_content(delta['tool_calls']))
            if choice.get('finish_reason') == 'stop':
                break
        names = context.get('outputIdentifiers', [])
        if (not isinstance(names, list) or len(names) > 100 or len(names) != len(set(names))
                or any(not isinstance(name, str) or not name for name in names)):
            raise ValueError('invalid fixed output identifiers')
        outputs = {name: ''.join(reasoning if name == 'REASONING_CONTENT' else answer) for name in names}
        # 063再以AgentFramePolicy/OriginalVariablePool裁决，绝不采信Worker自报outputs。
        result = {'protocol': 'paiflow.agent-replay.v1', 'state': 'COMPLETE', 'ordinal': tape.index, 'frames': frames}
        if 'outputIdentifiers' in context:
            result['outputs'] = outputs
        return result


def main():
    try:
        raw = sys.stdin.buffer.read(MAX_BYTES + 1)
        if len(raw) > MAX_BYTES:
            raise ValueError('input budget exceeded')
        document = json.loads(raw, parse_constant=lambda _: (_ for _ in ()).throw(ValueError('nonfinite JSON')))
        if document.get('protocol') == 'paiflow.node-failure-semantics.v1':
            from worker.node_failure_compiler import compile_node_failure
            with no_effects(0, agent_clock=False):
                result = compile_node_failure(document)
        elif document.get('protocol') == 'paiflow.history-semantics.v1':
            from worker.model_history_compiler import compile_history
            with no_effects(0):
                result = compile_history(document)
        else:
            result = asyncio.run(replay(document))
        encoded = canonical(result).encode()
        if len(encoded) > MAX_BYTES:
            raise ValueError('output budget exceeded')
        sys.stdout.buffer.write(encoded)
    except (Exception, NextCapability, ReplayInvalid):
        # stdout协议不反射供应商输出、路径、请求或凭据，stderr也不输出原异常。
        sys.stdout.buffer.write(b'{"protocol":"paiflow.agent-replay.v1","state":"INVALID"}')
        raise SystemExit(2)


if __name__ == '__main__':
    main()
