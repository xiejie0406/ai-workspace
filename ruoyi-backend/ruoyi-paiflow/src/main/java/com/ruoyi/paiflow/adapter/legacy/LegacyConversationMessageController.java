package com.ruoyi.paiflow.adapter.legacy;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.ConversationMessageService;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/** 原正式聊天FormData/SSE与历史入口；复用中心固定应用Run及同一登录流会话。 */
@RestController
@RequestMapping("/paiflow/legacy")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyConversationMessageController {
    private final ConversationMessageService messages;
    private final LegacyDebugStreamService streams;
    public LegacyConversationMessageController(ConversationMessageService messages,LegacyDebugStreamService streams){this.messages=messages;this.streams=streams;}
    @PostMapping(value="/chat-message/chat",produces="text/event-stream")
    public SseEmitter chat(@RequestHeader("Authorization")String bearer,@RequestHeader(value="space-id",required=false)String space,@RequestHeader(value="Last-Event-ID",required=false)String cursor,@RequestParam long chatId,@RequestParam String text,@RequestParam String applicationId,@RequestParam long applicationRevision,@RequestParam String requestKey,@RequestParam(required=false)String workflowVersion,@RequestParam(required=false)String workflowOperation,@RequestParam(required=false)String fileUrl){
        var session=streams.session(bearer);try(var reservation=streams.reserve(session)){
            var attachment=messages.start(space,chatId,requestKey,applicationId,applicationRevision,text,workflowVersion,workflowOperation,fileUrl,cursor);return open(reservation,space,attachment,cursor);
        }
    }
    @PostMapping(value="/chat-message/re-answer",produces="text/event-stream")
    public SseEmitter reanswer(@RequestHeader("Authorization")String bearer,@RequestHeader(value="space-id",required=false)String space,@RequestHeader(value="Last-Event-ID",required=false)String cursor,@RequestParam long chatId,@RequestParam long requestId,@RequestParam String applicationId,@RequestParam long applicationRevision,@RequestParam String requestKey){
        var session=streams.session(bearer);try(var reservation=streams.reserve(session)){
            var attachment=messages.reanswer(space,chatId,requestId,requestKey,applicationId,applicationRevision,cursor);return open(reservation,space,attachment,cursor);
        }
    }
    @PostMapping(value="/chat-message/resume",produces="text/event-stream")
    public SseEmitter resume(@RequestHeader("Authorization")String bearer,@RequestHeader(value="space-id",required=false)String space,@RequestHeader(value="Last-Event-ID",required=false)String cursor,@RequestParam long chatId,@RequestParam long messageId,@RequestParam String applicationId,@RequestParam long applicationRevision,@RequestParam String checkpointId,@RequestParam long checkpointRevision,@RequestParam String requestKey,@RequestParam(defaultValue="")String text,@RequestParam(defaultValue="resume")String workflowOperation){
        var session=streams.session(bearer);try(var reservation=streams.reserve(session)){
            var resumed=messages.resume(space,chatId,messageId,applicationId,applicationRevision,checkpointId,checkpointRevision,workflowOperation,text,requestKey,cursor);return open(reservation,space,resumed.attachment(),resumed.cursor());
        }
    }
    @PostMapping("/chat-message/stop") public LegacyResult<JSONObject> stop(@RequestHeader(value="space-id",required=false)String space,@RequestParam String streamId){return LegacyResult.success(messages.stop(space,streamId));}
    @GetMapping("/chat-history/all/{chatId}") public LegacyResult<List<JSONObject>> history(@RequestHeader(value="space-id",required=false)String space,@PathVariable long chatId){return LegacyResult.success(messages.history(space,chatId));}
    private SseEmitter open(LegacyDebugStreamService.Reservation reservation,String space,ConversationMessageService.Attachment attachment,String cursor){
        long after=messages.cursor(space,attachment,cursor);var first=new AtomicBoolean(true);
        return reservation.open(after,next->messages.page(space,attachment,next,first.getAndSet(false)));
    }
}
