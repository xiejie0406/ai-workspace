import { onScopeDispose, ref, watch } from 'vue'
import { executeWorkflowStream, getLatestExecution, getExecutionSnapshots, getExecutionVariables, resumeWorkflowExecution,
 type ExecutionEvent, type ExecutionResponse, type ExecutionSnapshot, type ExecutionVariable } from '@/api/paiagent/workflow'
import { restoreExecutionInput } from '../utils/outputValue'

/** 调试面板的请求归属于当前流程；迟到响应不能覆盖新流程或新运行。 */
export function useExecutionDebug(source: { workflowId: () => number | undefined; open: () => boolean }) {
 const input=ref(''),running=ref(false),error=ref(''),result=ref<ExecutionResponse>(),snapshots=ref<ExecutionSnapshot[]>([]),variables=ref<ExecutionVariable[]>([])
 const events=ref<ExecutionEvent[]>([]),nodes=ref<Record<string,any>>({}),startNode=ref(''),modified=ref('{}'),resuming=ref(false)
 let stream:{close:()=>void}|undefined, request=0, runGeneration=0
 function reset() {
  request++;runGeneration++;stream?.close();stream=undefined
  input.value='';running.value=false;error.value='';result.value=undefined;snapshots.value=[];variables.value=[]
  events.value=[];nodes.value={};startNode.value='';modified.value='{}';resuming.value=false
 }
 async function latest() {
  const id=source.workflowId();if(!id)return
  const sequence=++request;error.value=''
  const current=()=>sequence===request && id===source.workflowId()
  try {
   const history=(await getLatestExecution(id)).data
   if(!current())return
   result.value=history || undefined;snapshots.value=[];variables.value=[]
   if(!running.value){nodes.value={};input.value=restoreExecutionInput(history?.inputData)}
   if(!history?.executionId)return
   const records=await Promise.allSettled([getExecutionSnapshots(id,history.executionId),getExecutionVariables(id,history.executionId)])
   if(!current())return
   if(records[0].status==='fulfilled')snapshots.value=records[0].value.data
   if(records[1].status==='fulfilled')variables.value=records[1].value.data
   const failed=records.flatMap((record,index)=>record.status==='rejected'?[index===0?'节点快照':'执行变量']:[])
   if(failed.length)error.value=`${failed.join('、')}加载失败，请查询最近执行重试。`
  } catch(failure) {if(current())error.value=String(failure)}
 }
 function event(event:ExecutionEvent) {
  events.value.push(event);if(events.value.length>2000)events.value.shift()
  if(event.eventType==='WORKFLOW_START')result.value={executionId:Number(event.data),status:'RUNNING',nodeResults:[],outputData:null,duration:0}
  if(event.nodeId) {
   const node=nodes.value[event.nodeId] ||= {nodeId:event.nodeId,nodeName:event.nodeName}
   if(event.eventType==='NODE_START')Object.assign(node,{status:'RUNNING'})
   if(event.eventType==='NODE_SUCCESS')Object.assign(node,{status:'SUCCESS',input:event.data?.input,output:event.data?.output ?? event.data})
   if(event.eventType==='NODE_ERROR')Object.assign(node,{status:'FAILED',error:event.message})
   if(event.eventType==='NODE_PROGRESS') {
    node.progress=(node.progress || '')+(event.message || '')+'\n'
    if(typeof event.data?.accumulated==='string')node.output=event.data.accumulated
    else if(typeof event.data?.chunk==='string')node.output=String(node.output || '')+event.data.chunk
   }
  }
  if(event.eventType==='WORKFLOW_COMPLETE') {
   running.value=false
   if(result.value){result.value.status=event.status as ExecutionResponse['status'];result.value.outputData=event.data}
  }
 }
 async function run() {
  const id=source.workflowId();if(!id || running.value || resuming.value)return
  request++;const generation=++runGeneration;stream?.close()
  events.value=[];nodes.value={};snapshots.value=[];variables.value=[];result.value=undefined;error.value='';running.value=true
  const current=()=>generation===runGeneration && id===source.workflowId()
  const subscription=await executeWorkflowStream(id,input.value,
   item=>{if(current())event(item)},
   ()=>{if(current()){running.value=false;void latest()}},
   failure=>{if(current()){error.value=failure.message;running.value=false}})
  if(current())stream=subscription;else subscription.close()
 }
 function disconnect() {runGeneration++;stream?.close();running.value=false;error.value='订阅已断开，后台任务可能仍在运行，请查询执行记录。'}
 async function resume() {
  const id=source.workflowId(),execution=result.value;if(!id || !execution || running.value || resuming.value)return
  let changes:Record<string,unknown>
  try {changes=JSON.parse(modified.value);if(!changes || Array.isArray(changes) || typeof changes!=='object')throw new Error()}
  catch {error.value='修改变量必须是 JSON 对象';return}
  const generation=runGeneration;resuming.value=true;error.value='';nodes.value={}
  try {
   const response=await resumeWorkflowExecution(id,execution.executionId,{startNodeId:startNode.value || undefined,modifiedVariables:changes,skipSuccessNodes:true,useSnapshotVariables:true})
   if(id!==source.workflowId() || generation!==runGeneration)return
   result.value=response.data;await latest()
  } catch(failure) {if(id===source.workflowId() && generation===runGeneration)error.value=String(failure)}
  finally {if(id===source.workflowId() && generation===runGeneration)resuming.value=false}
 }
 watch([source.open,source.workflowId],([open,id],[,oldId])=>{if(id!==oldId)reset();if(open)void latest()},{immediate:true})
 onScopeDispose(()=>{request++;runGeneration++;stream?.close()})
 return {input,running,error,result,snapshots,variables,events,nodes,startNode,modified,resuming,latest,run,resume,disconnect}
}
