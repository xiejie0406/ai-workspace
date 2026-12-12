package com.ruoyi.paiflow.adapter.legacy;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.service.ApplicationService;
import com.ruoyi.paiflow.service.AgentService;
import java.util.List;
import java.util.Set;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

/** 原App表单使用同一中心登记，不请求旧Tenant或将登记伪装成渠道发布。 */
@RestController
@RequestMapping("/paiflow/legacy/publish-api")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyPublishApiController {
    private com.ruoyi.paiflow.service.LegacyApiPublicationService publications;
    @org.springframework.beans.factory.annotation.Autowired public void usePublications(com.ruoyi.paiflow.service.LegacyApiPublicationService publications){this.publications=publications;}
    private final ApplicationService applications;
    private final AgentService agents;
    public LegacyPublishApiController(ApplicationService applications,AgentService agents){this.applications=applications;this.agents=agents;}
    @PostMapping("/create-user-app")
    @Log(title="PaiFlow原应用登记",businessType=BusinessType.INSERT,isSaveRequestData=false,isSaveResponseData=false)
    public LegacyResult<Boolean> create(@RequestHeader(value="space-id",required=false) String space,@RequestBody JSONObject body){
        applications.legacyCreate(space,body);return LegacyResult.success(true);
    }
    @GetMapping("/app-list")
    public LegacyResult<List<JSONObject>> list(@RequestHeader(value="space-id",required=false) String space){return LegacyResult.success(applications.legacyList(space));}
    @GetMapping("/get-bot-api-info")
    public LegacyResult<JSONObject> apiInfo(@RequestHeader(value="space-id",required=false) String space,@RequestParam long botId){
        if(publications==null)throw new ServiceException("正式API渠道适配未装配",503);return LegacyResult.success(publications.info(botId,space));
    }
    @PostMapping("/create-bot-api")
    public LegacyResult<JSONObject> publish(@RequestHeader(value="space-id",required=false) String space,@RequestBody JSONObject body){
        if(publications==null)throw new ServiceException("正式API渠道适配未装配",503);return LegacyResult.success(publications.publish(space,body));
    }
}
