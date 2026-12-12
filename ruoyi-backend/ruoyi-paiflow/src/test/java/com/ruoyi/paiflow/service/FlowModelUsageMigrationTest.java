package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.adapter.legacy.LegacyWorkflowScopeFacade;
import com.ruoyi.paiflow.domain.WorkflowRecord;
import com.ruoyi.paiflow.mapper.WorkflowMapper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class FlowModelUsageMigrationTest {
    @Test void threeOriginalNodeKindsDeduplicateDomainAndNormalizeZeroPatch(){var result=FlowModelUsageService.extract(JSON.parseObject("{\"nodes\":[{\"id\":\"spark-llm::1\",\"data\":{\"nodeParam\":{\"domain\":\"d\",\"serviceId\":\"s\",\"patchId\":\"0\"}}},{\"id\":\"decision-making::2\",\"data\":{\"nodeParam\":{\"domain\":\"d\",\"serviceId\":\"other\"}}},{\"id\":\"extractor-parameter::3\",\"data\":{\"nodeParam\":{\"domain\":\"e\",\"patchId\":\"p\"}}},{\"id\":\"plugin::4\",\"data\":{\"nodeParam\":{\"domain\":\"ignored\"}}}]}"));assertEquals(2,result.size());assertEquals("s",result.get(0).get("channel"));assertNull(result.get(0).get("patchId"));assertEquals("p",result.get(1).get("patchId"));}
    @Test void knownFlowStillRequiresCurrentSelectedSpaceAccessBeforeReadingCanvas(){var mapper=mock(WorkflowMapper.class);var scope=mock(LegacyWorkflowScopeFacade.class);var row=new WorkflowRecord();row.setId(9L);row.setCanvasJson("{\"nodes\":[]}");when(mapper.findByFlowId("flow")).thenReturn(row);when(scope.detail(9,"other",null)).thenThrow(new ServiceException("其他空间",404));assertEquals(404,assertThrows(ServiceException.class,()->new FlowModelUsageService(mapper,scope).list("flow","other")).getCode());}
}
