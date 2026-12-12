package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.adapter.legacy.LegacyDebugStreamService;
import com.ruoyi.paiflow.adapter.legacy.LegacyWorkflowStreamCodec;
import com.ruoyi.paiflow.domain.RunRecord;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.transaction.annotation.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 正式消息保存同一固定应用Run的来源绑定；展示文本从已接受原帧重建，永不采用浏览器历史。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ConversationMessageService {
    private ConversationAttachmentService files;
    private org.springframework.beans.factory.ObjectProvider<CheckpointService> checkpointServices;
    @org.springframework.beans.factory.annotation.Autowired public void useCheckpointServices(org.springframework.beans.factory.ObjectProvider<CheckpointService> value){checkpointServices=value;}
    private CheckpointService checkpointService(){var value=checkpointServices==null?null:checkpointServices.getIfAvailable();if(value==null)throw error("正式会话问答恢复端口未装配",503);return value;}

    @org.springframework.beans.factory.annotation.Autowired public void useAttachments(ConversationAttachmentService files){this.files=files;}
    private static final Set<String> TERMINAL=Set.of("COMPLETED","FAILED","CANCELLED","EFFECT_UNKNOWN");
    private final ConversationService conversations;
    private final ConversationMessageMapper messages;
    private final ApplicationService applications;
    private final WorkflowService workflows;
    private final RunService runs;
    private final RunMapper runMapper;
    private final CheckpointMapper checkpoints;
    public ConversationMessageService(ConversationService conversations,ConversationMessageMapper messages,ApplicationService applications,WorkflowService workflows,RunService runs,RunMapper runMapper,CheckpointMapper checkpoints){
        this.conversations=conversations;this.messages=messages;this.applications=applications;this.workflows=workflows;this.runs=runs;this.runMapper=runMapper;this.checkpoints=checkpoints;
    }
    public record Attachment(long messageId,long chatId,String runId) {}
    private record Projection(RunRecord run,String question,String answer,String thinking,List<LegacyDebugStreamService.StreamFrame> frames,JSONArray chatFiles) {}

    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public Attachment start(String header,long chatId,String key,String applicationId,long applicationRevision,String text,String workflowVersion,String operation,String fileUrl,String cursor){
        return startInside(header,chatId,key,applicationId,applicationRevision,text,workflowVersion,operation,fileUrl,null,cursor);
    }
    private Attachment startInside(String header,long chatId,String key,String applicationId,long applicationRevision,String text,String workflowVersion,String operation,String fileUrl,Long reanswer,String cursor){
        if(key==null||!key.matches("[A-Za-z0-9_-]{8,128}")||applicationRevision<0||applicationId==null||applicationId.isBlank()||applicationId.length()>64)throw error("正式消息需要准确应用版本与幂等编号",400);
        if(text==null||text.isBlank())throw error("消息不能为空",400);
        if(operation!=null&&!operation.isEmpty())throw error("正式会话问答恢复须先接通准确检查点与回复来源",503);
        var conversation=conversations.authorizedRecord(header,chatId,"run",true);
        var input=JSONObject.of("AGENT_USER_INPUT",text);RunJsonBoundary.check(input,RunProtocolLimits.INPUT_BYTES);
        var request=JSONObject.of("applicationId",applicationId,"applicationRevision",applicationRevision,"text",text,"workflowVersion",workflowVersion,"reanswerOf",reanswer);
        if(fileUrl!=null&&!fileUrl.isEmpty())request.put("fileRef",ModelImageSources.checked(fileUrl));
        String hash=RunJsonBoundary.hashFull(request);var previous=messages.request(chatId,key);
        if(previous!=null){
            if(!hash.equals(previous.get("requestHash")))throw error("正式消息幂等请求正文冲突",409);
            var projection=projection(header,previous);return attachment(previous,projection.run());
        }
        if(cursor!=null&&!cursor.isBlank())throw error("新消息不能携带另一运行的续读游标",400);
        var application=applications.detail(applicationId);
        if(!"READY".equals(application.get("state"))||application.getLongValue("botId")!=ConversationService.number(conversation,"agentId")||application.getLongValue("spaceId")!=ConversationService.number(conversation,"spaceId")||application.getLongValue("revision")!=applicationRevision)throw error("正式消息应用已变化或不属于当前会话",409);
        long version=application.getLongValue("workflowVersionId");
        if(workflowVersion!=null&&!Set.of("","undefined","null").contains(workflowVersion)&&!Long.toString(version).equals(workflowVersion))throw error("请求版本与页面先前读取的固定应用版本不一致",409);
        var snapshot=workflows.runtimeSnapshot(version);
        if(fileUrl!=null&&!fileUrl.isEmpty()){if(files==null)throw error("正式会话图片对象端口未装配",503);input.putAll(files.conversationImageInput(header,chatId,ConversationService.number(conversation,"spaceId"),ConversationService.number(conversation,"ownerUserId"),version,snapshot.execution(),fileUrl));}
        // 先证明原页能消费该固定图，避免派发后才发现消息通道不支持。
        LegacyWorkflowStreamCodec.requireSupportedExecution(snapshot.execution(),snapshot.resourceSnapshots(),input,snapshot.engineProfile());
        if(hasQuestionAnswer(snapshot.execution()))checkpointService();
        var run=conversations.invoke(header,chatId,applicationId,key,JSONObject.of("applicationRevision",applicationRevision,"input",input));
        var row=new LinkedHashMap<String,Object>();row.put("chatId",chatId);row.put("spaceId",conversation.get("spaceId"));row.put("ownerUserId",conversation.get("ownerUserId"));row.put("applicationId",applicationId);row.put("applicationRevision",applicationRevision);row.put("workflowVersionId",run.workflowVersionId());row.put("runId",run.runId());row.put("requestKey",key);row.put("requestHash",hash);row.put("questionHash",questionHash(text));row.put("reanswerOf",reanswer);
        if(messages.insert(row)!=1)throw error("正式消息来源绑定保存失败",500);
        return new Attachment(ConversationService.number(row,"id"),chatId,run.runId());
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public Attachment reanswer(String header,long chatId,long requestId,String key,String applicationId,long revision,String cursor){
        var source=requireMessage(header,requestId);var current=conversations.authorizedRecord(header,chatId,"run",true);
        var sourceChat=conversations.authorizedRecord(header,ConversationService.number(source,"chatId"),"query",false);
        if(ConversationService.number(current,"rootChatId")!=ConversationService.number(sourceChat,"rootChatId"))throw error("重新回答来源不属于当前会话树",404);
        var original=projection(header,source);
        if(!TERMINAL.contains(original.run().getState())||"EFFECT_UNKNOWN".equals(original.run().getState()))throw error("原运行尚未结束或执行结果待核对，不能重新派发",409);
        return startInside(header,chatId,key,applicationId,revision,original.question(),Long.toString(ConversationService.number(source,"workflowVersionId")),null,original.chatFiles().isEmpty()?null:original.chatFiles().getJSONObject(0).getString("fileRef"),requestId,cursor);
    }
    public record Resumed(Attachment attachment,String cursor){}
    /** 回复只恢复同一正式消息Run；不创建新的应用运行或相信浏览器event历史。 */
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public Resumed resume(String header,long chatId,long messageId,String app,long appRevision,String checkpointId,long revision,String action,String content,String key,String cursor){
        var row=requireMessage(header,messageId);conversations.authorizedRecord(header,chatId,"run",true);
        if(ConversationService.number(row,"chatId")!=chatId||!Objects.equals(app,row.get("applicationId"))||ConversationService.number(row,"applicationRevision")!=appRevision)throw error("问答恢复的正式消息/应用绑定不一致",409);
        var accepted=projection(header,row);var run=accepted.run();long seq=checkpointSequence(accepted,checkpointId);
        if(seq<1)throw error("回复的检查点没有同一正式运行的已接受事件",409);
        String operation=action==null||action.isBlank()?"resume":action;
        if(!Set.of("resume","ignore","abort").contains(operation)||content==null)throw error("问答回复操作或文本无效",400);
        var attachment=attachment(row,run);long after=cursor==null||cursor.isBlank()?seq:cursor(header,attachment,cursor);
        if(after<seq)throw error("恢复游标早于此检查点的正式事件",409);
        var checkpoint=checkpoints.find(checkpointId);var question=JSON.parseObject(checkpoint.getQuestionJson());
        // 原正式会话对选项回复先读取JSON.id，无法解析时保留原文本。
        if("resume".equals(operation)&&"option".equals(question.getString("type"))){try{var choice=JSON.parseObject(content);if(choice!=null&&choice.get("id") instanceof String id)content=id;}catch(JSONException ignored){}}
        var body=JSONObject.of("expectedRevision",revision,"idempotencyKey",key,"event_type",operation,"content",content);
        checkpointService().reply(run.getId(),checkpointId,body);
        return new Resumed(attachment,run.getId()+":"+after);
    }
    private long checkpointSequence(Projection value,String id){long found=0;for(var frame:value.frames()){var data=frame.data().getJSONObject("event_data");if(data!=null&&Objects.equals(id,data.get("event_id"))){var cp=checkpoints.find(id);if(cp==null||!value.run().getId().equals(cp.getRunId())||!value.run().getLeaseId().equals(cp.getLeaseId())||!value.run().getAttempt().equals(cp.getAttempt()))throw error("会话检查点固定租约已变化",409);if(found!=0)throw error("会话检查点事件不唯一",409);found=Long.parseLong(frame.id().substring((value.run().getId()+":").length()));}}return found;}
    private JSONObject pendingQuestion(Projection value,Map<String,Object> row){JSONObject pending=null;for(var frame:value.frames()){var event=frame.data().getJSONObject("event_data");if(event==null||!(event.get("event_id") instanceof String id))continue;var cp=checkpoints.find(id);if(cp==null||!"WAITING".equals(cp.getState())||!"RUNNING".equals(value.run().getState()))continue;if(!value.run().getId().equals(cp.getRunId())||!value.run().getLeaseId().equals(cp.getLeaseId())||!value.run().getAttempt().equals(cp.getAttempt()))throw error("会话问答等待来源已变化",409);if(pending!=null)throw error("此会话存在多个等待问题，须明确处理检查点",409);pending=JSONObject.of("messageId",row.get("id"),"runId",value.run().getId(),"applicationId",row.get("applicationId"),"applicationRevision",row.get("applicationRevision"),"workflowVersionId",row.get("workflowVersionId"),"checkpointId",id,"revision",cp.getRevision(),"needReply",cp.getNeedReply()==1,"question",JSON.parseObject(cp.getQuestionJson()),"cursor",frame.id());}return pending;}
    public JSONObject stop(String header,String streamId){
        if(streamId==null||!streamId.matches("chat-message:[1-9][0-9]{0,18}"))throw error("正式消息流编号无效",400);
        long id;try{id=Long.parseLong(streamId.substring(13));}catch(NumberFormatException ex){throw error("正式消息流编号无效",400);}
        var row=requireMessage(header,id);var result=runs.cancel((String)row.get("runId"));
        // 只呈现中心实际状态；取消请求不冒称供应商或Worker已停止。
        return JSONObject.of("streamId",streamId,"runId",result.runId(),"state",result.state(),"stopped",false);
    }
    public long cursor(String header,Attachment attachment,String eventId){
        var row=requireMessage(header,attachment.messageId());var projection=projection(header,row);
        if(!Objects.equals(attachment.runId(),projection.run().getId())||attachment.chatId()!=ConversationService.number(row,"chatId"))throw error("消息流绑定已变化",409);
        if(eventId==null||eventId.isBlank())return 0;
        String prefix=projection.run().getId()+":";if(!eventId.startsWith(prefix)||!eventId.substring(prefix.length()).matches("0|[1-9][0-9]{0,18}"))throw error("消息续读游标不属于当前运行",400);
        try{long after=Long.parseLong(eventId.substring(prefix.length()));if(after>projection.run().getLastEventSeq())throw error("消息续读游标超过实际事件水位",409);return after;}catch(NumberFormatException ex){throw error("消息续读游标无效",400);}
    }
    public LegacyDebugStreamService.StreamPage page(String header,Attachment attachment,long after,boolean first){
        var row=requireMessage(header,attachment.messageId());var value=projection(header,row);var run=value.run();
        if(!Objects.equals(run.getId(),attachment.runId())||attachment.chatId()!=ConversationService.number(row,"chatId")||after<0||after>run.getLastEventSeq())throw error("消息流绑定或事件水位无效",409);
        var frames=new ArrayList<LegacyDebugStreamService.StreamFrame>();
        if(first)frames.add(new LegacyDebugStreamService.StreamFrame(run.getId()+":"+after,JSONObject.of("code",0,"type","start","sseId",stream(attachment.messageId()),"reqId",attachment.messageId(),"chatId",attachment.chatId())));
        var pending=pendingQuestion(value,row);boolean terminal=TERMINAL.contains(run.getState());
        long through=pending==null?run.getLastEventSeq():Long.parseLong(pending.getString("cursor").substring((run.getId()+":").length()));
        if(pending!=null&&after>through)throw error("续读游标越过尚待回复的问题",409);
        var beforeQuestion=new StringBuilder();var beforeThinking=new StringBuilder();
        for(var frame:value.frames()){
            long seq=Long.parseLong(frame.id().substring((run.getId()+":").length()));if(seq>through)break;
            append(frame.data(),beforeQuestion,beforeThinking);
            if(seq>after){var packet=JSON.parseObject(frame.data().toJSONString(JSONWriter.Feature.WriteMapNullValue));packet.put("sseId",stream(attachment.messageId()));packet.put("reqId",attachment.messageId());if(terminal&&seq==run.getLastEventSeq()){packet.put("runState",run.getState());if(!"COMPLETED".equals(run.getState()))packet.put("error",true);}frames.add(new LegacyDebugStreamService.StreamFrame(frame.id(),packet));}
            if(frame.data().getJSONObject("event_data")!=null&&seq<through){beforeQuestion.setLength(0);beforeThinking.setLength(0);}
        }
        if(pending!=null){var question=pending.getJSONObject("question");if(after<through){var packet=JSONObject.of("code",0,"reqId",attachment.messageId(),"sseId",stream(attachment.messageId()),"checkpoint",pending,"abort","End this conversation","content",beforeQuestion+question.getString("content",""),"option",question.get("option"),"choices",JSONArray.of(JSONObject.of("delta",JSONObject.of("content",question.getString("content","")))));if(!pending.getBooleanValue("needReply"))packet.put("ignore","Ignore this question");frames.add(new LegacyDebugStreamService.StreamFrame(pending.getString("cursor"),packet));}frames.add(new LegacyDebugStreamService.StreamFrame(pending.getString("cursor"),JSONObject.of("end",true,"paused",true,"checkpoint",pending,"reqId",attachment.messageId(),"sseId",stream(attachment.messageId()))));}
        if(terminal){
            frames.add(new LegacyDebugStreamService.StreamFrame(run.getId()+":"+run.getLastEventSeq(),JSONObject.of("finalResult",value.answer(),"thinkingResult",value.thinking(),"chatId",attachment.chatId(),"reqId",attachment.messageId(),"runState",run.getState(),"timestamp",System.currentTimeMillis())));
            frames.add(new LegacyDebugStreamService.StreamFrame(run.getId()+":"+run.getLastEventSeq(),JSONObject.of("end",true,"reqId",attachment.messageId(),"runState",run.getState(),"timestamp",System.currentTimeMillis())));
        }
        return new LegacyDebugStreamService.StreamPage(frames,through,false,terminal||pending!=null);
    }
    public List<JSONObject> history(String header,long chatId){
        var chat=conversations.authorizedRecord(header,chatId,"query",false);long root=ConversationService.number(chat,"rootChatId"),space=ConversationService.number(chat,"spaceId"),owner=ConversationService.number(chat,"ownerUserId");
        var branches=messages.branches(root,space,owner);if(branches.size()>1000)throw error("会话分支超过历史读取预算",413);
        var result=new ArrayList<JSONObject>();int total=0;
        for(var branch:branches){long id=ConversationService.number(branch,"id");
            if(messages.unrepresented(id,space,owner)>0)throw error("当前会话含尚未建立正式消息来源的应用运行，不能伪造空历史",503);
            var rows=messages.list(id,space,owner);total+=rows.size();if(total>1000)throw error("会话消息超过历史读取预算",413);var list=new JSONArray();var usedFiles=new HashSet<String>();
            for(var row:rows){var value=projection(header,row);var run=value.run();
                list.add(JSONObject.of("id",row.get("id"),"reqId",row.get("id"),"reqType","USER","message",value.question(),"chatFileList",value.chatFiles(),"updateTime",row.get("createTime")));for(Object raw:value.chatFiles())usedFiles.add(((JSONObject)raw).getString("fileId"));
                appendHistory(list,row,value);
            }
            var pending=files==null?new JSONArray():files.pendingConversationFiles(header,id,space,owner,usedFiles);long size=0;boolean image=false;for(Object raw:pending){var file=(JSONObject)raw;size=Math.addExact(size,file.getLongValue("fileSize"));image|=file.getString("type","").startsWith("image/");}
            result.add(JSONObject.of("chatId",id,"historyList",list,"chatFileListNoReq",pending,"existChatFileSize",size,"existChatImage",image));
        }
        conversations.authorizedRecord(header,chatId,"query",false);return result;
    }
    /** 问题/回复来自同一Run的检查点账本；刷新不会把下一次输入误派成新Run。 */
    private void appendHistory(JSONArray list,Map<String,Object> row,Projection value){
        var pending=pendingQuestion(value,row);var answer=new StringBuilder();var thinking=new StringBuilder();var seen=new HashSet<String>();boolean questionSeen=false;
        for(var frame:value.frames()){
            append(frame.data(),answer,thinking);var event=frame.data().getJSONObject("event_data");
            if(event==null||!(event.get("event_id") instanceof String id))continue;
            if(!seen.add(id))throw error("正式消息问题事件重复",409);
            var cp=checkpoints.find(id);if(cp==null)throw error("正式消息问题来源缺失",409);
            var question=JSON.parseObject(cp.getQuestionJson());JSONObject reply=null;
            if(cp.getResumeDataJson()!=null){var envelope=JSON.parseObject(cp.getResumeDataJson());reply=JSON.parseObject(envelope.getString("message"));var options=question.getJSONArray("option");if("option".equals(question.getString("type"))&&options!=null&&"resume".equals(reply.get("event_type")))for(Object raw:options)if(raw instanceof JSONObject option&&Objects.equals(option.get("id"),reply.get("content")))option.put("selected",true);}
            var operations=new JSONArray();boolean waiting=pending!=null&&id.equals(pending.getString("checkpointId"));
            if(waiting){operations.add("abort");if(cp.getNeedReply()==0)operations.add("ignore");}
            var content=answer+question.getString("content","");var bot=historyBot(row,value,value.run().getId()+":checkpoint:"+id,content,thinking.toString());
            bot.put("workflowEventData",JSONObject.of("content",content,"type",question.get("type"),"option",question.get("option"),"workflowOperation",operations));
            if(waiting)bot.put("checkpoint",pending);list.add(bot);questionSeen=true;answer.setLength(0);thinking.setLength(0);
            if(reply!=null)list.add(JSONObject.of("id","checkpoint:"+id+":reply","reqId",row.get("id"),"reqType","USER","message",reply.getString("content",""),"workflowOperation",reply.get("event_type"),"updateTime",cp.getUpdateTime()));
            if(waiting)return;
        }
        if(!value.frames().isEmpty()&&(!questionSeen||!answer.isEmpty()||!thinking.isEmpty()||TERMINAL.contains(value.run().getState())))list.add(historyBot(row,value,value.run().getId(),answer.toString(),thinking.toString()));
    }
    private static JSONObject historyBot(Map<String,Object> row,Projection value,String id,String content,String thinking){return JSONObject.of("id",id,"reqId",row.get("id"),"sid",value.run().getId(),"reqType","BOT","message",content,"reasoning",thinking,"runState",value.run().getState(),"updateTime",value.run().getUpdateTime());}
    private Map<String,Object> requireMessage(String header,long id){
        if(id<1)throw error("正式消息编号无效",400);var row=messages.find(id);if(row==null)throw error("正式消息不存在或不可访问",404);
        var chat=conversations.authorizedRecord(header,ConversationService.number(row,"chatId"),"query",false);
        if(ConversationService.number(chat,"spaceId")!=ConversationService.number(row,"spaceId")||ConversationService.number(chat,"ownerUserId")!=ConversationService.number(row,"ownerUserId"))throw error("正式消息归属不一致",409);return row;
    }
    private Projection projection(String header,Map<String,Object> row){
        requireMessage(header,ConversationService.number(row,"id"));
        var accepted=AcceptedRunFrames.read(runMapper,checkpoints,(String)row.get("runId"),ConversationService.number(row,"ownerUserId"),ConversationService.number(row,"spaceId"),ConversationService.number(row,"workflowVersionId"));
        var input=accepted.assignment().getJSONObject("input");
        if(input==null||!(input.get("AGENT_USER_INPUT") instanceof String question)||!questionHash(question).equals(row.get("questionHash")))throw error("正式消息问题来源与原请求不一致",409);
        var answer=new StringBuilder();var thinking=new StringBuilder();for(var frame:accepted.frames())append(frame.data(),answer,thinking);
        conversations.authorizedRecord(header,ConversationService.number(row,"chatId"),"query",false);
        var chatFiles=files==null?new JSONArray():files.conversationImageViews(header,ConversationService.number(row,"chatId"),accepted);return new Projection(accepted.run(),question,answer.toString(),thinking.toString(),accepted.frames(),chatFiles);
    }
    static void append(JSONObject frame,StringBuilder answer,StringBuilder thinking){
        var choices=frame.getJSONArray("choices");if(choices==null||choices.isEmpty())return;var first=choices.getJSONObject(0);var delta=first==null?null:first.getJSONObject("delta");if(delta==null)return;
        String content=delta.getString("content"),reasoning=delta.getString("reasoning_content");if(content!=null&&!content.isBlank())answer.append(content);
        // 原WorkflowListener在reasoning非空时追加content；迁移保留此原行为，未擅自改算法。
        if(reasoning!=null&&!reasoning.isBlank())thinking.append(content);
        Object raw=frame.get("code");if(raw instanceof Number code&&code.intValue()!=0)answer.append(fallback(code.intValue()));
    }
    static String fallback(int code){return switch(code){case 20201->"Corresponding Flow ID not found";case 20202->"Flow ID is invalid";case 20204->"Workflow not published";case 20207->"Workflow is in draft status";case 20303->"Model request failed";case 20350->"Authorization error: Daily flow control exceeded. Exceeded the daily maximum access limit";case 11202->"Authorization error: Second-level flow control exceeded. Second-level concurrency exceeded authorization limit";case 11203->"Authorization error: Concurrent flow control exceeded. Concurrent connections exceeded authorization limit";default->"Service exception, please try again later";};}
    private static Attachment attachment(Map<String,Object> row,RunRecord run){return new Attachment(ConversationService.number(row,"id"),ConversationService.number(row,"chatId"),run.getId());}
    private static String stream(long id){return "chat-message:"+id;}
    private static String questionHash(String text){return RunJsonBoundary.hashFull(JSONObject.of("text",text));}
    private static boolean hasQuestionAnswer(JSONObject execution){
        var pending=new ArrayDeque<Object>();pending.add(execution);while(!pending.isEmpty()){var value=pending.removeLast();if(value instanceof JSONObject object){String id=object.getString("id","");if(id.startsWith("question-answer::"))return true;for(Object child:object.values())if(child instanceof JSONObject||child instanceof JSONArray)pending.add(child);}else if(value instanceof JSONArray array)for(Object child:array)if(child instanceof JSONObject||child instanceof JSONArray)pending.add(child);}return false;
    }
}
