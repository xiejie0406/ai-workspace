package com.ruoyi.paiflow.service;
import com.ruoyi.paiflow.domain.RunRecord;
import com.ruoyi.paiflow.mapper.*;
import com.ruoyi.common.exception.ServiceException;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class PythonHistoryV2SourceTest {
 final ConversationMapper chats=mock(ConversationMapper.class);final ConversationMessageMapper messages=mock(ConversationMessageMapper.class);final RunMapper runs=mock(RunMapper.class);final CheckpointMapper checkpoints=mock(CheckpointMapper.class);final RunHistoryMapper histories=mock(RunHistoryMapper.class);
 final PythonHistoryV2Source source=new PythonHistoryV2Source(chats,messages,runs,checkpoints,histories);
 RunRecord run(){var r=new RunRecord();r.setId("current");r.setSpaceId(3L);r.setOwnerUserId(42L);return r;}
 Map<String,Object> scope(long owner){return Map.of("spaceId",3L,"ownerUserId",owner,"deleted",0);}
 Map<String,Object> context(){return Map.of("appId","fixed-app","chatId","7");}
 @Test void anotherOwnersConversationCannotBecomeHistory(){when(chats.find(7)).thenReturn(scope(99));assertThrows(ServiceException.class,()->source.read(run(),context()));verifyNoInteractions(messages,runs,histories);}
 @Test void missingCurrentMessageOrChangedApplicationCannotBindWindow(){when(chats.find(7)).thenReturn(scope(42));when(messages.list(7,3,42)).thenReturn(List.of(Map.of("id",2L,"runId","current","applicationId","another-app")));assertThrows(ServiceException.class,()->source.read(run(),context()));verifyNoInteractions(runs,histories);}
 @Test void sourceCostIsCheckedBeforeLargeAcceptedEventsAreRead(){when(chats.find(7)).thenReturn(scope(42));when(messages.list(7,3,42)).thenReturn(List.of(Map.of("id",1L,"runId","previous","applicationId","fixed-app"),Map.of("id",2L,"runId","current","applicationId","fixed-app")));var old=run();old.setId("previous");old.setState("COMPLETED");when(runs.find("previous")).thenReturn(old);when(histories.pythonRunCost("previous")).thenReturn(Map.of("bytes",128L*1024*1024+1,"count",2));assertThrows(ServiceException.class,()->source.read(run(),context()));verify(runs,never()).eventsThrough(anyString(),anyLong(),anyLong(),anyInt());}
}
