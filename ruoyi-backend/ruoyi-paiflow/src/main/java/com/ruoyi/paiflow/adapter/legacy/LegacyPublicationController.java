package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.PublicationManagementService;
import com.ruoyi.paiflow.service.WorkflowService;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/paiflow/legacy/publish/bots")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyPublicationController {
    private final PublicationManagementService publications;
    public LegacyPublicationController(PublicationManagementService publications){this.publications=publications;}
    @GetMapping({"/{botId}","/{botId}/status"})
    public LegacyResult<JSONObject> detail(@PathVariable long botId,@RequestHeader(value="space-id",required=false)String space){return LegacyResult.success(publications.detail(botId,space));}
    @GetMapping("/{botId}/prepare")
    public LegacyResult<JSONObject> prepare(@PathVariable long botId,@RequestHeader(value="space-id",required=false)String space,@RequestParam(defaultValue="MARKET")String type){return LegacyResult.success(publications.prepare(botId,space,type));}
    @PostMapping("/{botId}")
    @Log(title="PaiFlow原发布管理",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public LegacyResult<JSONObject> publish(@PathVariable long botId,@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body){return LegacyResult.success(publications.execute(botId,space,body));}
    @GetMapping("/{botId}/versions")
    public LegacyResult<WorkflowService.VersionPage> versions(@PathVariable long botId,@RequestHeader(value="space-id",required=false)String space,@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="10")int size){return LegacyResult.success(publications.versions(botId,space,page,size));}
    @GetMapping("/{botId}/summary")
    public LegacyResult<JSONObject> summary(@PathVariable long botId,@RequestHeader(value="space-id",required=false)String space){return LegacyResult.success(publications.statistics(botId,space,null));}
    @GetMapping("/{botId}/timeseries")
    public LegacyResult<JSONObject> timeseries(@PathVariable long botId,@RequestHeader(value="space-id",required=false)String space,@RequestParam(defaultValue="7")int days){return LegacyResult.success(publications.statistics(botId,space,days));}
}
