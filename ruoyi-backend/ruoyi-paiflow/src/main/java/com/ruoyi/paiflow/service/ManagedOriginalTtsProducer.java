package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSONObject;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.function.BooleanSupplier;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/** 原Java特殊TTS的中心出口；ToolOperationService仍唯一决定派发与终态。 */
@Component @ConditionalOnProperty(prefix="paiflow",name={"enabled","tools.enabled"},havingValue="true")
public class ManagedOriginalTtsProducer {
 public static final String TTS_PLUGIN="tool@8b2262bef821000";
 private final OriginalTtsAuthority authority;private final OriginalTtsTransport transport;private final ConversationAttachmentService files;private final PlatformExecutionIdentity platform;
 public ManagedOriginalTtsProducer(OriginalTtsAuthority authority,OriginalTtsTransport transport,ConversationAttachmentService files,PlatformExecutionIdentity platform){this.authority=authority;this.transport=transport;this.files=files;this.platform=platform;}
 public boolean supports(ToolRuntimeCatalog.Fixed f){return f!=null&&TTS_PLUGIN.equals(f.descriptor().get("pluginId"));}
 public ToolOperationService.Outcome invoke(ToolRuntimeCatalog.Fixed fixed,long actor,JSONObject payload,BooleanSupplier active,ToolOperationService.OperationContext context){
  boolean completedSynthesis=false;
  try{
   if(!supports(fixed)||context==null||context.ownerUserId()!=actor||context.spaceId()!=fixed.spaceId()||context.operationId()==null||!active.getAsBoolean())return new ToolOperationService.Outcome(null,"authorization",false);
   var input=inputs(payload);RunJsonBoundary.fields(input,Set.of("text","vcn","speed"),Set.of());
   if(!(input.get("text") instanceof String text)||text.isEmpty()||!(input.get("vcn") instanceof String voice)||voice.isBlank()||!(input.get("speed") instanceof Number number))return new ToolOperationService.Outcome(null,"protocol",false);
   int speed=number.intValue();if(speed<0||speed>100||number.doubleValue()!=speed)return new ToolOperationService.Outcome(null,"protocol",false);
   var grant=authority.grant(fixed,actor);if(text.getBytes(StandardCharsets.UTF_8).length>grant.maximumTextBytes()||!grant.voices().contains(voice))return new ToolOperationService.Outcome(null,"budget",false);
   var material=authority.material(grant);BooleanSupplier current=()->{if(!active.getAsBoolean())return false;try{authority.current(fixed,actor,grant,material);return true;}catch(RuntimeException revoked){return false;}};
   Instant deadline=Instant.now().plusSeconds(grant.timeoutSeconds());if(context.deadline()==null)return new ToolOperationService.Outcome(null,"deadline",false);if(context.deadline().isBefore(deadline))deadline=context.deadline();
   if(!current.getAsBoolean())return new ToolOperationService.Outcome(null,"authorization",false);
   var audio=transport.synthesize(grant,material,text,voice,speed,current,deadline);completedSynthesis=true;
   if(!current.getAsBoolean())return new ToolOperationService.Outcome(null,"authorization",true);
   String reference=platform.asUser(actor,()->files.registerToolAudio(context,audio));if(!current.getAsBoolean())return new ToolOperationService.Outcome(null,"authorization",true);
   var original=JSONObject.of("code",0,"message","Success","sid",context.operationId(),"data",JSONObject.of("voice_url",reference));return new ToolOperationService.Outcome(ManagedToolProducer.envelope(fixed,0,"Success",original),null,true);
  }catch(OriginalTtsTransport.Failure failure){if(failure.providerConfirmed)return new ToolOperationService.Outcome(ManagedToolProducer.envelope(fixed,30400,"TTS provider rejected synthesis",null),"provider",failure.sent);return new ToolOperationService.Outcome(null,failure.sent?"transport":"authorization",failure.sent);}
  catch(RuntimeException failure){return new ToolOperationService.Outcome(null,completedSynthesis?"protocol":"authorization",completedSynthesis);}
 }
 /** Java原本地特殊分支与Python原Link体共用同一真实语音操作；两者已由reserve校核输入来源。 */
 static JSONObject inputs(JSONObject payload){if(payload.containsKey("ttsInputs")){RunJsonBoundary.fields(payload,Set.of("ttsInputs"),Set.of());return payload.getJSONObject("ttsInputs");}RunJsonBoundary.fields(payload,Set.of("header","parameter","payload"),Set.of());var wrapper=payload.getJSONObject("payload");RunJsonBoundary.fields(wrapper,Set.of("message"),Set.of());var message=wrapper.getJSONObject("message");RunJsonBoundary.fields(message,Set.of("body"),Set.of());return ToolSchema.decode(message.get("body"));}
}
