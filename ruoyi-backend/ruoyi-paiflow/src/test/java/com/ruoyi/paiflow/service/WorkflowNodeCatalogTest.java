package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.adapter.legacy.LegacyWorkflowNodeCatalogController;
import org.junit.jupiter.api.*;
import org.springframework.mock.env.MockEnvironment;
import static org.junit.jupiter.api.Assertions.*;

/** 原40条配置来源、实际中心公开Mapper及原三路径投影，不触发模板中的模型URL。 */
class WorkflowNodeCatalogTest {
    PublicConfigTestFixture fixture;
    @BeforeEach void setup()throws Exception{fixture=new PublicConfigTestFixture();}
    @AfterEach void close()throws Exception{if(fixture!=null)fixture.close();}
    WorkflowNodeCatalogService service(String profile){return new WorkflowNodeCatalogService(fixture.service(profile),new MockEnvironment().withProperty("spring.profiles.active",profile));}
    static int count(JSONArray groups){return groups.stream().map(raw->(JSONObject)raw).mapToInt(row->row.getJSONArray("nodes").size()).sum();}
    @Test void originalNodeGroupsKeepCommonCodeSourceAndExactPreProfile(){
        assertEquals(18,count(service("").templates(null)));assertEquals(18,count(service("").templates(2)));
        assertEquals(18,count(service("pre").templates(null)));assertEquals(service("").templates(null),service("dev,pre").templates(null));
        assertEquals(187,fixture.catalog.getJSONArray("records").size());
        var original=fixture.catalog.getJSONArray("records").stream().map(raw->(JSONObject)raw).filter(row->row.getLongValue("id")==1823).findFirst().orElseThrow();assertFalse(JSON.parseObject(original.getString("value")).getJSONObject("data").getJSONObject("nodeParam").getJSONObject("header").containsKey("apiKey"));
    }
    @Test void originalStrategiesUseNamesDescriptionsAndIntegerRemarks(){
        var catalog=service("");assertEquals(1,catalog.agentStrategies().size());assertEquals(2,catalog.knowledgeProStrategies().size());
        var first=fixture.service("").list("WORKFLOW_AGENT_STRATEGY","agentStrategy").get(0);assertEquals(JSONObject.of("name",first.name(),"description",first.value(),"code",Integer.parseInt(first.remarks())),catalog.agentStrategies().get(0));
        assertEquals(catalog.agentStrategies(),new LegacyWorkflowNodeCatalogController(catalog).agents().data());
    }
    @Test void currentCentreConfigChangesAreReadAndMalformedStrategiesCannotBecomeSuccess()throws Exception{
        fixture.update("UPDATE paiflow_public_config SET name='当前策略',remarks='73' WHERE category='WORKFLOW_AGENT_STRATEGY'");assertEquals(73,service("").agentStrategies().get(0).getIntValue("code"));assertEquals("当前策略",service("").agentStrategies().get(0).getString("name"));
        fixture.update("UPDATE paiflow_public_config SET remarks='not-a-number' WHERE category='WORKFLOW_AGENT_STRATEGY'");assertThrows(ServiceException.class,()->service("").agentStrategies());
    }
    @Test void templateCredentialInjectionStillFailsExistingPublicBoundary()throws Exception{
        fixture.update("UPDATE paiflow_public_config SET value=? WHERE id=1823","{\"data\":{\"apiKey\":\"untrusted\"}}");assertThrows(ServiceException.class,()->service("").templates(null));
    }
}
