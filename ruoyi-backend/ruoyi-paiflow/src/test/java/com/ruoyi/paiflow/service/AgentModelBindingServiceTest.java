package com.ruoyi.paiflow.service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.ModelRecord;
import com.ruoyi.paiflow.domain.ModelVersionRecord;
import com.ruoyi.paiflow.mapper.ModelMapper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AgentModelBindingServiceTest {
    @Test void cannotBindModelFromAnotherSpace(){var mapper=mock(ModelMapper.class);var row=new ModelRecord();row.setSpaceId(9L);when(mapper.find(1)).thenReturn(row);assertThrows(ServiceException.class,()->new AgentModelBindingService(mapper,mock(ResourceAccessService.class)).resolve(3,1));verify(mapper,never()).version(anyLong());}
    @Test void bindsOnlyCurrentValidatedEnabledImmutableVersion(){
        var mapper=mock(ModelMapper.class);var row=new ModelRecord();row.setId(1L);row.setSpaceId(3L);row.setState("VALIDATED");row.setEnabled(1);row.setLatestVersionId(8L);row.setRevision(2L);row.setCandidateHash("hash");when(mapper.find(1)).thenReturn(row);
        var fixed=new ModelVersionRecord();fixed.setId(8L);fixed.setModelId(1L);fixed.setSpaceId(3L);fixed.setRevision(2L);fixed.setCandidateHash("hash");when(mapper.version(8)).thenReturn(fixed);
        var service=new AgentModelBindingService(mapper,mock(ResourceAccessService.class));assertEquals(8L,service.resolve(3,1).getLongValue("modelVersionId"));
        fixed.setRevision(1L);assertThrows(ServiceException.class,()->service.resolve(3,1));fixed.setRevision(2L);row.setEnabled(0);assertThrows(ServiceException.class,()->service.resolve(3,1));
    }
}
