package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.domain.RunRecord;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 正式V2历史来自同一会话已接受的消息Run；客户端不提供历史内容或用户身份。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class PythonHistoryV2Source {
 private SubworkflowMapper childRelations;
 @org.springframework.beans.factory.annotation.Autowired public void useChildRelations(SubworkflowMapper mapper){childRelations=mapper;}
 private final ConversationMapper chats;private final ConversationMessageMapper messages;private final RunMapper runs;private final CheckpointMapper checkpoints;private final RunHistoryMapper histories;
 public PythonHistoryV2Source(ConversationMapper chats,ConversationMessageMapper messages,RunMapper runs,CheckpointMapper checkpoints,RunHistoryMapper histories){this.chats=chats;this.messages=messages;this.runs=runs;this.checkpoints=checkpoints;this.histories=histories;}
 public JSONArray read(RunRecord run,Map<String,Object> context){
  String chat=(String)context.get("chatId"),app=(String)context.get("appId");
  if(app.startsWith("child:"))return childHistory(run,context);
  // 单节点/画布调试没有先前正式消息，沿原History空窗口。
  if(app.startsWith("debug:"))return new JSONArray();
  long id=DataResourceService.id(chat);var scope=chats.find(id);
  if(scope==null||ConversationService.number(scope,"spaceId")!=run.getSpaceId()||ConversationService.number(scope,"ownerUserId")!=run.getOwnerUserId()||ConversationService.number(scope,"deleted")!=0)throw error("V2正式会话归属或状态已失效",403);
  var rows=messages.list(id,run.getSpaceId(),run.getOwnerUserId());if(rows.size()>1000)throw error("V2会话消息超过读取预算",413);
  var current=rows.stream().filter(row->run.getId().equals(row.get("runId"))).toList();
  if(current.size()!=1||!Objects.equals(app,current.get(0).get("applicationId")))throw error("V2运行没有唯一正式消息与应用绑定",409);
  long upper=ConversationService.number(current.get(0),"id");var result=new JSONArray();long used=0;
  for(var row:rows){if(ConversationService.number(row,"id")>=upper)break;if(!Objects.equals(app,row.get("applicationId")))continue;
   var old=runs.find((String)row.get("runId"));if(old==null)throw error("V2先前消息运行来源缺失",409);
   if(!"COMPLETED".equals(old.getState()))continue;
   var cost=histories.pythonRunCost(old.getId());if(cost==null||!(cost.get("bytes") instanceof Number bytes)||!(cost.get("count") instanceof Number count)||bytes.longValue()<0||count.longValue()<0||count.longValue()>1000)throw error("V2历史读取预算来源无效",413);
   try{used=Math.addExact(used,bytes.longValue());}catch(ArithmeticException overflow){throw error("V2历史源预算溢出",413);}if(used>128L*1024*1024)throw error("V2历史源读取超过128MiB",413);
   var accepted=AcceptedRunFrames.read(runs,checkpoints,old.getId(),run.getOwnerUserId(),run.getSpaceId(),ConversationService.number(row,"workflowVersionId"));
   var input=accepted.assignment().getJSONObject("input");Object question=input==null?null:input.get("AGENT_USER_INPUT");
   if(!(question instanceof String text)||!Objects.equals(row.get("questionHash"),RunJsonBoundary.hashFull(JSONObject.of("text",text))))throw error("V2问题与正式请求来源不一致",409);
   var answer=new StringBuilder();var thinking=new StringBuilder();for(var frame:accepted.frames())ConversationMessageService.append(frame.data(),answer,thinking);
   result.add(JSONObject.of("role","user","content",text,"content_type","text"));result.add(JSONObject.of("role","assistant","content",answer.toString(),"content_type","text"));
   RunJsonBoundary.check(result,1800*1024);
  }
  return result;
 }
 private JSONArray childHistory(RunRecord child,Map<String,Object> context){
  if(childRelations==null)throw error("子流程V2历史关系端口未装配",503);var relation=childRelations.parentOf(child.getId());
  if(relation==null||!Objects.equals(relation.get("childRunId"),child.getId())||ConversationService.number(relation,"childVersionId")!=child.getWorkflowVersionId()||!Objects.equals(context.get("appId"),"child:"+child.getId())||!"".equals(context.get("chatId")))throw error("子流程V2历史没有真实关系",403);
  var parent=runs.find((String)relation.get("parentRunId"));if(parent==null||!Objects.equals(parent.getSpaceId(),child.getSpaceId())||!Objects.equals(parent.getOwnerUserId(),child.getOwnerUserId())||!Objects.equals(parent.getLeaseId(),relation.get("parentLeaseId"))||parent.getAttempt()!=ConversationService.number(relation,"parentAttempt"))throw error("子流程V2历史父作用域已变化",409);
  var task=ModelMessageSources.sourceObject(parent.getAssignmentJson());var binding=JSON.parseObject((String)relation.get("bindingJson"));var node=DataWorkerOperationService.find(task.getJSONObject("dsl"),(String)relation.get("nodeId"));boolean inherits=node!=null&&"flow".equals(ModelNodeSemantics.type(node))&&PythonModelHistorySemantics.v2(node);var proof=binding.getJSONObject("historyV2Source");
  if(!inherits){if(proof!=null)throw error("未启用原Flow历史不能附加历史来源",409);return new JSONArray();}
  if(proof==null||!Objects.equals(proof.get("parentRunId"),parent.getId())||!Objects.equals(proof.get("parentLeaseId"),parent.getLeaseId())||proof.getIntValue("parentAttempt")!=parent.getAttempt()||!Objects.equals(proof.get("nodeId"),node.get("id")))throw error("子流程V2缺少原父节点固定历史",409);
  var row=histories.pythonSnapshot(parent.getId(),parent.getAttempt());if(row==null||!Objects.equals(row.get("historyRef"),proof.get("historyRef"))||!Objects.equals(row.get("snapshotHash"),proof.get("historyHash"))||!Objects.equals(row.get("leaseId"),parent.getLeaseId()))throw error("子流程V2父历史窗口已变化",409);
  var snapshot=JSON.parseObject((String)row.get("snapshotJson"));if(snapshot==null||!Objects.equals(RunJsonBoundary.hashFull(snapshot),row.get("snapshotHash"))||!Objects.equals(snapshot.get("runId"),parent.getId())||snapshot.getLongValue("ownerUserId")!=child.getOwnerUserId()||snapshot.getLongValue("spaceId")!=child.getSpaceId()||snapshot.getLongValue("workflowVersionId")!=parent.getWorkflowVersionId()||!Objects.equals(snapshot.get("dslHash"),task.get("dslHash"))||!Objects.equals(snapshot.get("inputHash"),RunJsonBoundary.hashFull(task.getJSONObject("input")))||!(snapshot.get("historyV2") instanceof JSONArray history))throw error("子流程V2父历史快照失真",409);
  RunJsonBoundary.check(history,1800*1024);return JSON.parseArray(history.toJSONString(JSONWriter.Feature.WriteMapNullValue));
 }

}
