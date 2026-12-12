package com.ruoyi.paiflow.service;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.*;
import com.ruoyi.paiflow.mapper.DatasetInfoMapper;
import java.time.LocalDateTime;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class DatasetInfoMigrationTest {
 @Test void importsTypedOriginalRecordAndKeepsExplicitSourceRatherThanOldPrimaryKey(){var f=new Fixture();assertEquals(101,f.service.importDataset(42,f.source()));assertEquals("old-user_5",f.inserted.getLegacyIndex());assertEquals("source-A",f.inserted.getSourceInstance());assertEquals(2,f.inserted.getStatus());assertEquals("DATASET_INFO",f.mapping.get("sourceKind"));assertEquals(5L,f.mapping.get("legacyId"));assertEquals(101L,f.mapping.get("targetId"));}
 @Test void sameOriginIsIdempotentButChangedSourceIsRejected(){var f=new Fixture();f.service.importDataset(42,f.source());when(f.mapper.source("source-A","old-user","DATASET_INFO",5)).thenReturn(f.mapping);when(f.mapper.lock(101)).thenReturn(f.inserted);assertEquals(101,f.service.importDataset(42,f.source()));var source=f.source();assertThrows(ServiceException.class,()->f.service.importDataset(42,new DatasetInfoMigrationService.LegacyDataset(source.sourceInstance(),source.legacyUid(),source.legacyId(),"Changed",source.description(),source.fileNum(),source.status(),source.createTime(),source.updateTime())));verify(f.mapper,times(1)).insert(any());}
 @Test void sourceTypeAndInstanceAreExactAndUnmappedNeverFallsBackToNumericId(){var f=new Fixture();when(f.mapper.source("source-A","old-user","REPO",5)).thenReturn(Map.of("ownerUserId",7L,"spaceId",42L,"targetId",900L));assertEquals(900,f.service.resolve("source-A","old-user","REPO",5,42));assertThrows(ServiceException.class,()->f.service.resolve("source-A","old-user","DATASET_INFO",5,42));assertThrows(ServiceException.class,()->f.service.resolve("source-B","old-user","REPO",5,42));}
 @Test void accountMappingAndDefaultPersonalDomainCannotBeGuessed(){var f=new Fixture();when(f.identities.resolveReference("old-user")).thenReturn(8L);assertThrows(ServiceException.class,()->f.service.importDataset(42,f.source()));verify(f.mapper,never()).insert(any());when(f.identities.resolveReference("old-user")).thenReturn(7L);f.space.setKind("team");assertThrows(ServiceException.class,()->f.service.importDataset(42,f.source()));verify(f.mapper,never()).insert(any());}
 static class Fixture{
  final DatasetInfoMapper mapper=mock(DatasetInfoMapper.class);final IdentityMappingService identities=mock(IdentityMappingService.class);final ResourceAccessService access=mock(ResourceAccessService.class);final ObjectProvider<KnowledgeResourceService> knowledge=mock(ObjectProvider.class);final DatasetInfoMigrationService service=new DatasetInfoMigrationService(mapper,identities,access,knowledge);final SpaceRecord space=new SpaceRecord();DatasetInfoRecord inserted;Map<String,Object> mapping;
  Fixture(){var actor=new LoginUser();actor.setUserId(7L);when(identities.current()).thenReturn(actor);when(identities.resolveReference("old-user")).thenReturn(7L);space.setId(42L);space.setOwnerUserId(7L);space.setKind(SpaceRecord.DEFAULT_PERSONAL);when(access.requireSpace(eq(42L),anyString(),anyInt(),anyBoolean())).thenReturn(space);when(mapper.source(anyString(),anyString(),anyString(),anyLong())).thenReturn(null);when(mapper.insert(any())).thenAnswer(inv->{inserted=inv.getArgument(0);inserted.setId(101L);return 1;});when(mapper.insertSource(anyMap())).thenAnswer(inv->{mapping=new LinkedHashMap<>(inv.getArgument(0));return 1;});}
  DatasetInfoMigrationService.LegacyDataset source(){return new DatasetInfoMigrationService.LegacyDataset("source-A","old-user",5,"Personal","description",1,2,LocalDateTime.of(2025,1,1,0,0),LocalDateTime.of(2025,1,2,0,0));}
 }
}
