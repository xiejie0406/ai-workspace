package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.ToolMapper;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.multipart.MultipartFile;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原图片辅助只消费同一正式Run的真实工具回执；私有图片继续归属055唯一对象登记。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ManagedImageGenerationService {
 private final PromptAssistService assist;private final ToolMapper tools;private final ConversationAttachmentService files;
 public ManagedImageGenerationService(PromptAssistService assist,ToolMapper tools,ConversationAttachmentService files){this.assist=assist;this.tools=tools;this.files=files;}
 public JSONObject generate(String header,String key,String prompt){
  return render(header,assist.start(header,"image-gen",key,JSONObject.of("content",prompt),null),false);
 }
 public JSONObject generateAvatar(String header,String key,JSONObject frozenBody,boolean optional){return render(header,assist.start(header,"bot-avatar",key,frozenBody,null),optional);}
 private JSONObject render(String header,PromptAssistService.Attachment attached,boolean optional){
  var accepted=assist.acceptedImage(header,attached);var run=accepted.run();
  if(!"COMPLETED".equals(run.getState())){if(Set.of("FAILED","CANCELLED","EFFECT_UNKNOWN").contains(run.getState())){if(optional)return envelope(attached,"unavailable").fluentPut("state",run.getState());throw error("图片运行失败或外部结果待核对，请回读原运行",503);}return envelope(attached,"pending");}
  var node=ImageGenerationPolicy.toolNode(accepted.assignment().getJSONObject("dsl"));ToolCompletedSources.completed(run,node,tools);
  var rows=tools.nodeOperations(run.getId(),run.getLeaseId(),run.getAttempt(),node.getString("id"));if(rows.size()!=1||!"COMPLETED".equals(rows.getFirst().get("state")))throw error("图片工具没有唯一成功来源",409);var row=rows.getFirst();
  var request=ModelMessageSources.sourceObject((String)row.get("requestJson"));ImageGenerationPolicy.checkBody(request.getJSONObject("parameters").getJSONObject("legacyPayload"),accepted.assignment().getJSONObject("input").getJSONObject("imageRequest"));
  var receipt=ModelMessageSources.sourceObject((String)row.get("responseJson"));var provider=ModelMessageSources.sourceObject(receipt.getJSONObject("payload").getJSONObject("text").getString("text"));var image=OriginalSparkImageCodec.decode(provider);
  String uploadKey=RunJsonBoundary.hashFull(JSONObject.of("imageAssist",attached.id(),"run",run.getId()));var registered=files.resourceUpload(header,null,true,uploadKey,new GeneratedImage(image.bytes()));
  assist.acceptedImage(header,attached);registered.putAll(envelope(attached,"completed"));registered.put("width",image.width());registered.put("height",image.height());return registered;
 }
 private static JSONObject envelope(PromptAssistService.Attachment a,String phase){return JSONObject.of("schemaVersion","paiflow.image-generation.v1","phase",phase,"requestId",a.id(),"runId",a.runId());}
 private record GeneratedImage(byte[] bytes) implements MultipartFile {
  public String getName(){return "file";}public String getOriginalFilename(){return "generated-avatar.jpg";}public String getContentType(){return "image/jpeg";}public boolean isEmpty(){return bytes.length==0;}public long getSize(){return bytes.length;}public byte[] getBytes(){return bytes.clone();}public InputStream getInputStream(){return new ByteArrayInputStream(bytes);}public void transferTo(File destination)throws IOException{throw new IOException("生成图片只允许通过中心私有对象登记写入");}
 }
}
