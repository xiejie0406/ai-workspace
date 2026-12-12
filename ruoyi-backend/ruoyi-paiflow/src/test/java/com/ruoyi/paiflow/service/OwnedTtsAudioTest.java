package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.RunRecord;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import java.nio.file.*;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class OwnedTtsAudioTest {
 @TempDir Path temp;
 @Test void sameOperationReplaysIdenticalPrivateBytesAndRejectsChangedAudio(){try(var config=mockStatic(RuoYiConfig.class)){config.when(RuoYiConfig::getProfile).thenReturn(temp.resolve("public").toString());var f=new Fixture(temp.resolve("private"));String ref=f.service.registerToolAudio(f.context,f.audio);assertTrue(ref.startsWith("paiflow-file:"));assertEquals(ref,f.service.registerToolAudio(f.context,f.audio));assertThrows(ServiceException.class,()->f.service.registerToolAudio(f.context,new OriginalTtsTransport.Audio(new byte[]{(byte)255,(byte)251,9,8},"audio/mpeg","speech.mp3")));verify(f.files,times(1)).insertAudio(anyMap());}}
 @Test void foreignLeaseOwnerOrNonTtsNodeCannotRegisterAudio(){var f=new Fixture(temp.resolve("private"));f.run.setOwnerUserId(99L);assertThrows(ServiceException.class,()->f.service.registerToolAudio(f.context,f.audio));f.run.setOwnerUserId(7L);f.run.setLeaseId("foreign");assertThrows(ServiceException.class,()->f.service.registerToolAudio(f.context,f.audio));f.run.setLeaseId("lease");f.run.setAssignmentJson("{\"dsl\":{\"nodes\":[]}}");assertThrows(ServiceException.class,()->f.service.registerToolAudio(f.context,f.audio));verify(f.files,never()).insertAudio(anyMap());}
 @Test void registeredAudioCannotBeReadBeforeExactToolCompletionAndCrossScopeIsRejected(){try(var config=mockStatic(RuoYiConfig.class)){config.when(RuoYiConfig::getProfile).thenReturn(temp.resolve("public").toString());var f=new Fixture(temp.resolve("private"));String ref=f.service.registerToolAudio(f.context,f.audio),id=ref.substring("paiflow-file:".length());assertThrows(ServiceException.class,()->f.service.content("42",id));f.operation.put("state","COMPLETED");f.operation.put("responseJson",ManagedToolProducer.envelope(null,0,"Success",JSONObject.of("code",0,"data",JSONObject.of("voice_url",ref))).toJSONString());assertArrayEquals(f.audio.bytes(),f.service.content("42",id).bytes());f.operation.put("responseJson",ManagedToolProducer.envelope(null,0,"Success",JSONObject.of("code",0,"data",JSONObject.of("voice_url","paiflow-file:foreign"))).toJSONString());assertThrows(ServiceException.class,()->f.service.content("42",id));when(f.defaults.existing(any(),anyString())).thenReturn(99L);assertThrows(ServiceException.class,()->f.service.content("99",id));}}
 static class Fixture {
  final ConversationAttachmentMapper files=mock(ConversationAttachmentMapper.class);final ToolMapper tools=mock(ToolMapper.class);final RunMapper runs=mock(RunMapper.class);final WorkflowService workflows=mock(WorkflowService.class);final DefaultPersonalSpaceService defaults=mock(DefaultPersonalSpaceService.class);final RunRecord run=new RunRecord();final Map<String,Object> operation=new HashMap<>();Map<String,Object> file;
  final ToolOperationService.OperationContext context=new ToolOperationService.OperationContext("run","tool-op:one","lease",1,"plugin::tts",null,55,42,7,Instant.now().plusSeconds(60));
  final OriginalTtsTransport.Audio audio=new OriginalTtsTransport.Audio(new byte[]{(byte)255,(byte)251,1,2},"audio/mpeg","speech.mp3");final ConversationAttachmentService service;
  Fixture(Path root){var settings=new AttachmentStorageProperties();settings.setEnabled(true);settings.setPrivateRoot(root.toString());service=new ConversationAttachmentService(mock(ConversationService.class),files,settings);service.useAudioOperations(tools);service.useResourceScopes(defaults,mock(ResourceAccessService.class),workflows,mock(RunService.class),runs);
   run.setId("run");run.setOwnerUserId(7L);run.setSpaceId(42L);run.setWorkflowVersionId(55L);run.setAttempt(1);run.setEngineProfile("java");run.setLeaseId("lease");run.setState("RUNNING");run.setAssignmentJson(JSONObject.of("dsl",JSONObject.of("nodes",JSONArray.of(JSONObject.of("id","plugin::tts","data",JSONObject.of("nodeParam",JSONObject.of("pluginId",ManagedOriginalTtsProducer.TTS_PLUGIN)))))).toJSONString());
   operation.putAll(Map.of("id","tool-op:one","runId","run","leaseId","lease","attempt",1,"nodeId","plugin::tts","state","RUNNING","bindingJson",JSONObject.of("nodeId","plugin::tts").toJSONString()));when(runs.find("run")).thenReturn(run);when(tools.operation("tool-op:one")).thenReturn(operation);when(workflows.runtimeSnapshot(55)).thenReturn(new WorkflowService.RuntimeSnapshot(19,55,42,7,"flow","java","hash","",new JSONObject(),new JSONObject(),new JSONObject(),new JSONObject(),new JSONObject(),"paiflow.execution.v3"));
   when(files.insertAudio(anyMap())).thenAnswer(i->{file=new HashMap<>(i.getArgument(0));file.put("state","UPLOADED");file.put("businessContext","TTS_AUDIO");file.put("revision",0L);return 1;});when(files.resourceRequest(anyLong(),anyLong(),anyString(),anyLong(),anyString())).thenAnswer(i->file);when(files.find(anyString())).thenAnswer(i->file);when(defaults.select(any(),any(),anyString())).thenReturn(new DefaultPersonalSpaceService.Selection(7,42L,false));when(defaults.existing(any(),anyString())).thenReturn(42L);
  }
 }
}
