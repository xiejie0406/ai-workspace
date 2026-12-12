// @vitest-environment node
import { effectScope, nextTick, reactive } from 'vue'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { useExecutionDebug } from '@/views/paiagent/composables/useExecutionDebug'
import { getLatestExecution, getExecutionSnapshots, getExecutionVariables, executeWorkflowStream } from '@/api/paiagent/workflow'
vi.mock('@/api/paiagent/workflow',()=>({getLatestExecution:vi.fn(),getExecutionSnapshots:vi.fn(),getExecutionVariables:vi.fn(),executeWorkflowStream:vi.fn(),resumeWorkflowExecution:vi.fn()}))
const scopes:ReturnType<typeof effectScope>[]=[]
afterEach(()=>{scopes.splice(0).forEach(scope=>scope.stop());vi.resetAllMocks()})
const settle=async()=>{for(let i=0;i<8;i++)await Promise.resolve()}
function setup(id=1,open=true) {const source=reactive({id,open});const scope=effectScope();scopes.push(scope);const debug=scope.run(()=>useExecutionDebug({workflowId:()=>source.id,open:()=>source.open}))!;return {source,debug}}
const history=(executionId:number,input='历史问题')=>({executionId,status:'SUCCESS' as const,inputData:JSON.stringify({input}),nodeResults:[],outputData:'{}',duration:1})

describe('调试请求与运行归属',()=>{
 it('重开恢复历史输入并查询同一次执行快照和变量',async()=>{
  vi.mocked(getLatestExecution).mockResolvedValue({code:200,message:'ok',data:history(11)})
  vi.mocked(getExecutionSnapshots).mockResolvedValue({code:200,message:'ok',data:[]})
  vi.mocked(getExecutionVariables).mockResolvedValue({code:200,message:'ok',data:[{id:1,executionId:11,variableName:'answer',variableType:'string',variableValue:'value',isModified:false}]})
  const {debug}=setup();await settle()
  expect(debug.input.value).toBe('历史问题');expect(debug.result.value?.executionId).toBe(11)
  expect(getExecutionSnapshots).toHaveBeenCalledWith(1,11);expect(getExecutionVariables).toHaveBeenCalledWith(1,11)
  expect(debug.variables.value[0]?.variableName).toBe('answer')
 })
 it('迟到的旧流程历史不能覆盖切换后的流程，空历史清空旧快照',async()=>{
  let oldResolve!:(value:any)=>void
  vi.mocked(getLatestExecution).mockImplementation(id=>id===1?new Promise(resolve=>oldResolve=resolve):Promise.resolve({code:200,message:'ok',data:null}))
  const {source,debug}=setup();debug.snapshots.value=[{id:9} as any];debug.nodes.value={old:{status:'SUCCESS'}}
  source.id=2;await nextTick();await settle();oldResolve({data:history(1)});await settle()
  expect(debug.result.value).toBeUndefined();expect(debug.snapshots.value).toEqual([]);expect(debug.nodes.value).toEqual({});expect(debug.input.value).toBe('')
 })
 it('展示流式累积正文，切换流程后忽略旧流并关闭订阅',async()=>{
  const close=vi.fn();let onEvent!:(value:any)=>void
  vi.mocked(executeWorkflowStream).mockImplementation(async(_id,_input,event)=>{onEvent=event;return {close}})
  const {source,debug}=setup(1,false);debug.input.value='问题';await debug.run()
  onEvent({eventType:'WORKFLOW_START',data:12});onEvent({eventType:'NODE_PROGRESS',nodeId:'llm',message:'生成中...',data:{chunk:'一',accumulated:'第一段'}})
  onEvent({eventType:'NODE_PROGRESS',nodeId:'llm',message:'生成中...',data:{chunk:'。'}})
  expect(debug.nodes.value.llm.output).toBe('第一段。')
  source.id=2;await nextTick();onEvent({eventType:'NODE_SUCCESS',nodeId:'old',data:{output:'旧输出'}})
  expect(close).toHaveBeenCalled();expect(debug.nodes.value).toEqual({});expect(debug.running.value).toBe(false)
 })
})
