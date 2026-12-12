package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.*;
import com.ruoyi.paiflow.mapper.KnowledgeMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.ObjectProvider;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
class KnowledgeResourceServiceTest {
 KnowledgeMapper mapper;DefaultPersonalSpaceService personal;ResourceAccessService access;KnowledgeResourceService service;
 final DefaultPersonalSpaceService.Selection scope=new DefaultPersonalSpaceService.Selection(7,10L,false);
 @BeforeEach void setup(){mapper=mock(KnowledgeMapper.class);personal=mock(DefaultPersonalSpaceService.class);access=mock(ResourceAccessService.class);service=new KnowledgeResourceService(mapper,personal,access,mock(ObjectProvider.class));when(personal.existing(scope,KnowledgeResourceService.QUERY)).thenReturn(10L);when(personal.materialize(scope,KnowledgeResourceService.EDIT)).thenReturn(10L);}
 KnowledgeRecord repo(){var r=new KnowledgeRecord();r.setId(1L);r.setSpaceId(10L);r.setDeleted(0);r.setEnabled(1);r.setRevision(0L);when(mapper.repo(1L)).thenReturn(r);when(mapper.lockRepo(1L)).thenReturn(r);return r;}
 KnowledgeRecord file(){repo();var f=new KnowledgeRecord();f.setId(2L);f.setRepoId(1L);f.setParentId(0L);f.setIsFile(1);f.setDeleted(0);f.setRevision(0L);f.setName("sample.txt");f.setSourceId("trusted-source");f.setContent("abcdefgh");f.setSize(8L);f.setType("txt");f.setEnabled(1);when(mapper.file(2L)).thenReturn(f);when(mapper.lockFile(2L)).thenReturn(f);when(mapper.updateFile(any())).thenReturn(1);when(mapper.insertChunk(any())).thenReturn(1);when(mapper.insertJob(any())).thenReturn(1);return f;}
 @Test void foreignSpaceNeverReturnsRepo(){var r=repo();r.setSpaceId(11L);assertThrows(ServiceException.class,()->service.detail(scope,1));verify(mapper,never()).files(anyLong());}
 @Test void fixedSnapshotProtectsDelete(){repo();when(mapper.snapshots()).thenReturn(List.of("{\"repoId\":1}"));assertThrows(ServiceException.class,()->service.deleteRepo(scope,1));verify(mapper,never()).updateRepo(any());}
 @Test void localSubstringsCannotReplaceOriginalSplitter(){file();assertThrows(ServiceException.class,()->service.process(scope,JSONObject.of("fileIds",JSONArray.of(2),"chunkSize",4,"overlap",1),"SLICE"));verify(mapper,never()).insertChunk(any());}
 @Test void rollbackEmbeddingPreservesEditedSegments(){file();service.process(scope,JSONObject.of("fileIds",JSONArray.of(2)),"BACK");verify(mapper,never()).insertChunk(any());verify(mapper,never()).updateChunk(any());}
 @Test void unsupportedOriginalSliceConfigIsNotSilentlyReplaced(){file();assertThrows(ServiceException.class,()->service.process(scope,JSONObject.of("fileIds",JSONArray.of(2),"sliceConfig",JSONObject.of("type",1)),"SLICE"));verify(mapper,never()).insertChunk(any());}
 @Test void absentIndexProducerCannotReturnSuccess(){file();assertThrows(ServiceException.class,()->service.process(scope,JSONObject.of("fileIds",JSONArray.of(2)),"EMBEDDING"));verify(mapper,never()).insertJob(any());}
 @Test void mixedRepoSelectionRejectedBeforeSlicing(){file();var f=new KnowledgeRecord();f.setId(3L);f.setRepoId(9L);when(mapper.file(3L)).thenReturn(f);assertThrows(ServiceException.class,()->service.process(scope,JSONObject.of("fileIds",JSONArray.of(2,3)),"SLICE"));verify(mapper,never()).insertChunk(any());}
 @Test void unrelatedModelIdentifierDoesNotBlockKnowledge(){assertFalse(KnowledgeResourceService.referencesInSnapshot(JSON.parse("{\"kind\":\"model\",\"resourceId\":1}"),1,0));assertTrue(KnowledgeResourceService.referencesInSnapshot(JSON.parse("{\"kind\":\"knowledge\",\"resourceId\":1}"),1,0));}
 @Test void pageKeepsOriginalConsumerBothPageFields(){var result=KnowledgeResourceService.page(List.of(1,2,3),JSONObject.of("pageNo",2,"pageSize",2));assertEquals(List.of(3),result.get("pageData"));assertEquals(result.get("pageData"),result.get("records"));assertEquals(3,result.getIntValue("totalCount"));}
 @Test void originalFileSearchRetainsAncestorPathAndIndexedFilter(){var f=file();f.setTagsJson("[]");f.setSliceConfig("{}");f.setStatus(5);f.setParentId(3L);var folder=new KnowledgeRecord();folder.setId(3L);folder.setRepoId(1L);folder.setParentId(0L);folder.setIsFile(0);folder.setName("上级目录");folder.setDeleted(0);when(mapper.files(1L)).thenReturn(List.of(folder,f));var result=service.searchFiles(scope,JSONObject.of("repoId",1,"fileName","sample","pid",3,"isRepoPage",0));assertEquals(1,result.size());assertEquals("/上级目录",result.get(0).get("path"));assertEquals(1,service.searchFiles(scope,JSONObject.of("repoId",1,"pid",-1,"isFile",1)).size());f.setStatus(-1);assertTrue(service.searchFiles(scope,JSONObject.of("repoId",1,"isRepoPage",0)).isEmpty());}
 @Test void originalRootSentinelDoesNotRelaxRevisionValidation(){repo();when(mapper.files(1L)).thenReturn(List.of());assertEquals(0,service.files(scope,JSONObject.of("repoId",1,"parentId",-1)).getIntValue("totalCount"));assertThrows(ServiceException.class,()->service.updateRepo(scope,JSONObject.of("id",1,"revision",-1)));}
}
