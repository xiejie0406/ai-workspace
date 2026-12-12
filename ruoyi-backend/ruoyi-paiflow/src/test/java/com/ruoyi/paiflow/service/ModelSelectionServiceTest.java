package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.ModelRecord;
import com.ruoyi.paiflow.mapper.ModelMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class ModelSelectionServiceTest {
    @Test void preservesOriginalPrecisionWithoutMutatingStoredParameters(){
        var source=JSONArray.of(JSONObject.of("key","temperature","precision",2),JSONObject.of("precision",0.5),JSONObject.of("precision",0));
        var value=ModelSelectionService.precision(source);
        assertEquals(0.01f,value.getJSONObject(0).getFloat("precision"));assertEquals(0.5f,value.getJSONObject(1).getFloat("precision"));assertEquals(0,value.getJSONObject(2).getIntValue("precision"));assertEquals(2,source.getJSONObject(0).getIntValue("precision"));
    }
    @Test void directoryProjectionNeverIncludesCredentialOrEndpoint(){
        var row=new ModelRecord();row.setId(12L);row.setName("test");row.setLatestVersionId(35L);row.setRevision(4L);
        row.setConfigurationJson("{\"domain\":\"example\",\"endpoint\":\"https://private.invalid\",\"credentialRef\":\"secret-reference\",\"config\":[{\"precision\":1}],\"tag\":[]}");
        var output=ModelSelectionService.selection(row);assertEquals("example",output.getString("domain"));assertEquals(35L,output.getLongValue("versionId"));
        assertFalse(output.toJSONString().contains("secret-reference"));assertFalse(output.toJSONString().contains("private.invalid"));
        assertEquals(ModelSelectionService.stableId(12),output.getLongValue("llmId"));assertEquals(ModelSelectionService.stableId(12),ModelSelectionService.stableId(12));
    }
    @Test void missingDefaultSpaceIsActuallyEmptyAndDoesNotCreateSpaceOrReadOtherModels(){
        var mapper=mock(ModelMapper.class);var models=mock(ModelService.class);var spaces=mock(DefaultPersonalSpaceService.class);var access=mock(ResourceAccessService.class);
        var selection=new DefaultPersonalSpaceService.Selection(42,null,true);when(spaces.select(null,null,"paiflow:model:query")).thenReturn(selection);when(spaces.existing(selection,"paiflow:model:query")).thenReturn(null);
        var service=new ModelSelectionService(mapper,models,spaces,access);assertTrue(service.botModels(null).isEmpty());assertEquals(3,service.authList(null,"workflow","spark-llm").getJSONArray("workflow").size());
        verifyNoInteractions(mapper,models);verify(spaces,never()).materialize(any(),anyString());assertThrows(ServiceException.class,()->service.configuration(null,1,0));
    }
    @Test void marketplaceAndFineTuneAreExplicitlyUnconfiguredRatherThanExecutable(){
        var mapper=mock(ModelMapper.class);var spaces=mock(DefaultPersonalSpaceService.class);var access=mock(ResourceAccessService.class);
        var selection=new DefaultPersonalSpaceService.Selection(42,3L,false);when(spaces.select("3",null,"paiflow:model:query")).thenReturn(selection);when(spaces.existing(selection,"paiflow:model:query")).thenReturn(3L);when(mapper.selectable(3)).thenReturn(List.of());
        var service=new ModelSelectionService(mapper,mock(ModelService.class),spaces,access);var values=service.authList("3","workflow","agent").getJSONArray("workflow");
        assertEquals("not_configured",values.getJSONObject(0).getString("availability"));assertEquals("center_managed",values.getJSONObject(1).getString("availability"));assertEquals("not_configured",values.getJSONObject(2).getString("availability"));
        verify(access).requireSpace(3,"paiflow:model:query",3,false);assertThrows(ServiceException.class,()->service.authList("3","untrusted",null));
    }
}
