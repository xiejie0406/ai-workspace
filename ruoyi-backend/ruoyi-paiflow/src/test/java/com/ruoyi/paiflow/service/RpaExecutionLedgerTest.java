package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.mapper.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
/** 随机H2与真实Mapper/调试事务；目录/身份授权后固定资源及物理I/O为隔离端口，不证明真实机器人可用。 */
class RpaExecutionLedgerTest extends StaticQuestionAnswerTestFixture {
 RpaExecutionMapper mapper;RpaWorkerOperationService operations;RpaRuntimeCatalog catalog;
 final BlockingQueue<RpaExecutionProvider.Sink> sinks=new LinkedBlockingQueue<>();
 final CountDownLatch release=new CountDownLatch(1),exited=new CountDownLatch(1);
 RpaRuntimeCatalog.Fixed fixed;String header;boolean stopped;
 static <T>ObjectProvider<T> provider(T value){ObjectProvider<T> p=mock(ObjectProvider.class);when(p.getIfAvailable()).thenReturn(value);return p;}
 @BeforeEach void ledgerSetup()throws Exception{
  try(var s=schema.createStatement()){String ddl=Files.readString(Path.of("sql","056-paiflow-rpa-execution.sql")).replaceAll("(?m)^--.*$", "").replace(" CHARACTER SET ascii COLLATE ascii_bin", "").replace(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4", "");for(String statement:ddl.split(";"))if(!statement.isBlank())s.execute(statement);for(int i=0;i<2;i++){int id=100+i;s.execute("INSERT INTO sys_menu VALUES("+id+",'paiflow:rpa:"+(i==0?"query":"execute")+"','0')");s.execute("INSERT INTO sys_role_menu VALUES(88,"+id+")");}}
  var config=sessions.getConfiguration();try(var xml=getClass().getResourceAsStream("/mapper/paiflow/RpaExecutionMapper.xml")){new XMLMapperBuilder(xml,config,"RpaExecutionMapper",config.getSqlFragments()).parse();}mapper=sessions.getMapper(RpaExecutionMapper.class);header=Long.toString(space);
  var principal=(com.ruoyi.common.core.domain.model.LoginUser)org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getPrincipal();var granted=new HashSet<>(PERMISSIONS);granted.add("paiflow:rpa:query");granted.add("paiflow:rpa:execute");principal.setPermissions(granted);
  var p=new RpaRuntimeProperties.Profile();p.setDebugAllowed(true);p.setDebugDailyLimit(5);p.setTimeoutSeconds(300);var descriptor=JSONObject.of("kind","rpa","provider","original-rpa","version","fixed-v1","projectSnapshotId",UUID.randomUUID().toString(),"projectId","original-project","execPosition","EXECUTOR","inputSchema",JSONObject.of("type","object","properties",new JSONObject()));var project=JSONObject.of("project_id","original-project","version",3,"parameters",new JSONArray());fixed=new RpaRuntimeCatalog.Fixed("rpa:1:project:"+descriptor.getString("projectSnapshotId"),descriptor,Map.of("revision",2L),RpaRuntimeCatalog.definition(project),p);catalog=mock(RpaRuntimeCatalog.class);when(catalog.bindCurrent(eq(space),anyString(),any())).thenReturn(fixed);when(catalog.resolvePinned(eq(space),eq(42L),eq(fixed.resourceId()),any())).thenReturn(fixed);
  var directory=mock(ManagedRpaDirectory.class);when(directory.list(any(),any())).thenAnswer(call->{assertFalse(TransactionSynchronizationManager.isActualTransactionActive());return JSONArray.of(project);});
  var output=new CompletedOutputSources(mock(ToolMapper.class),mock(ModelOperationMapper.class),checkpointMapper);
  RpaExecutionProvider physical=new RpaExecutionProvider(){public void execute(Request request,Sink sink){assertFalse(TransactionSynchronizationManager.isActualTransactionActive());sinks.add(sink);try{release.await(10,TimeUnit.SECONDS);}catch(InterruptedException ignored){Thread.currentThread().interrupt();}finally{exited.countDown();}}public StopResult stop(Request request){assertFalse(TransactionSynchronizationManager.isActualTransactionActive());return new StopResult(stopped,stopped?"real-stop-proof":null);}};
  operations=new RpaWorkerOperationService(mapper,runMapper,spaces,leases,catalog,output,provider(physical),provider(null),new DataSourceTransactionManager(db),directory);operations.useDebugScope(new DefaultPersonalSpaceService(spaces,identities,access),access);
 }
 @AfterEach void finishLedger()throws Exception{release.countDown();if(operations!=null){operations.close();exited.await(1,TimeUnit.SECONDS);}}
 JSONObject body(){return JSONObject.of("assistantId",1,"revision",2,"projectId","original-project","version",3,"params",new JSONObject());}
 RpaExecutionProvider.Sink dispatched()throws Exception{var sink=sinks.poll(5,TimeUnit.SECONDS);assertNotNull(sink,"隔离Producer应在提交后获得唯一派发");return sink;}
 @Test void sameDebugKeyReplaysAcceptedFramesAndConfirmedControlWithoutDispatchingAgain()throws Exception{
  var attached=operations.startDebug(header,"same_debug_key",body());var sink=dispatched();assertEquals(attached,operations.startDebug(header,"same_debug_key",body()));assertEquals(1,mapper.debugCount(42,java.time.LocalDateTime.now().minusDays(1)));assertEquals(409,assertThrows(ServiceException.class,()->operations.startDebug(header,"same_debug_key",JSONObject.of("assistantId",1,"revision",2,"projectId","different","version",3))).getCode());
  sink.frame(JSONObject.of("code","0.0","message","原消息","sid",attached.operationId(),"data",JSONObject.of("answer",7)));sink.terminal(false);var page=operations.debugPage(header,attached,0);assertTrue(page.terminal());assertEquals(2,page.frames().size());assertEquals("0.0",page.frames().get(0).data().get("code"));assertEquals(7,page.frames().get(0).data().getJSONObject("data").get("answer"));assertEquals(true,page.frames().get(1).data().get("stopped"));assertEquals(2,page.scannedThrough());var replay=operations.debugPage(header,attached,2);assertEquals(page.frames().get(1),replay.frames().get(0));assertTrue(sinks.isEmpty());
 }
 @Test void cancellationBeforeRegistrationPreventsLateDispatch(){var result=operations.cancelDebug(header,"cancel_before_start");assertEquals(true,result.get("stopped"));assertEquals("CANCELLED",result.get("state"));assertEquals(409,assertThrows(ServiceException.class,()->operations.startDebug(header,"cancel_before_start",body())).getCode());assertTrue(sinks.isEmpty());assertEquals(0,mapper.debugCount(42,java.time.LocalDateTime.now().minusDays(1)));}
 @Test void unknownCursorDoesNotConsumeFutureFrameAndLateFinishCanBeRecovered()throws Exception{
  var attached=operations.startDebug(header,"unknown_late_finish",body());var sink=dispatched();sink.frame(JSONObject.of("code",0,"message","原进度","data",JSONObject.of("answer","中间")));sink.uncertain("transport",true);var unknown=operations.debugPage(header,attached,0);assertEquals(1,unknown.scannedThrough());assertTrue(unknown.frames().get(1).id().contains(":unknown:1"));assertEquals(false,unknown.frames().get(1).data().get("stopped"));long cursor=operations.debugCursor(header,attached,unknown.frames().get(1).id());sink.frame(JSONObject.of("code",0,"message","原完成","data",JSONObject.of("answer","最终")));sink.terminal(false);var recovered=operations.debugPage(header,attached,cursor);assertEquals("最终",recovered.frames().get(0).data().getJSONObject("data").get("answer"));assertEquals("COMPLETED",recovered.frames().get(1).data().get("state"));
 }
 @Test void unconfirmedStopNeverBecomesCancelledAndRecoveryNeverRedispatches()throws Exception{var attached=operations.startDebug(header,"uncertain_stop_key",body());dispatched();var result=operations.cancelDebug(header,"uncertain_stop_key");assertEquals("EFFECT_UNKNOWN",result.get("state"));assertEquals(false,result.get("stopped"));operations.reconcile();assertEquals(attached,operations.startDebug(header,"uncertain_stop_key",body()));assertTrue(sinks.isEmpty());assertEquals(1,mapper.debugCount(42,java.time.LocalDateTime.now().minusDays(1)));}
 @Test void foreignCursorAndNewRequestCursorFailBeforeAnyNewReservation()throws Exception{var attached=operations.startDebug(header,"cursor_owner_key",body());dispatched();assertEquals(409,assertThrows(ServiceException.class,()->operations.debugCursor(header,attached,"rpa-op:foreign:1")).getCode());assertEquals(409,assertThrows(ServiceException.class,()->operations.startDebug(header,"new_request_key",body(),attached.operationId()+":0")).getCode());assertEquals(1,mapper.debugCount(42,java.time.LocalDateTime.now().minusDays(1)));assertEquals(404,assertThrows(ServiceException.class,()->operations.debugPage(Long.toString(space+1),attached,0)).getCode());}
}
