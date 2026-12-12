package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.paiflow.service.WorkflowPublicationService;
import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/paiflow/legacy/workflow")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWorkflowPublicationController {
    private final WorkflowPublicationService publication;
    public LegacyWorkflowPublicationController(WorkflowPublicationService publication){this.publication=publication;}
    @GetMapping({"/can-publish","/can-publish-set"})
    public LegacyResult<Boolean> ready(@RequestParam long id,@RequestHeader(value="space-id",required=false)String space,HttpServletResponse response){response.setHeader("Cache-Control","no-store");return LegacyResult.success(publication.canPublish(id,space));}
    @GetMapping("/can-publish-set-not")
    @Log(title="PaiFlow草稿发布资格失效",businessType=BusinessType.UPDATE)
    public LegacyResult<Boolean> invalidate(@RequestParam long id,@RequestHeader(value="space-id",required=false)String space,HttpServletResponse response){response.setHeader("Cache-Control","no-store");return LegacyResult.success(publication.invalidate(id,space));}
    @GetMapping("/get-max-version")
    public LegacyResult<JSONObject> maximum(@RequestParam String flowId,@RequestHeader(value="space-id",required=false)String space){return LegacyResult.success(publication.maximum(flowId,space));}
    @GetMapping("/version/get-max-version")
    public LegacyResult<JSONObject> maximumBot(@RequestParam long botId,@RequestHeader(value="space-id",required=false)String space){return LegacyResult.success(publication.maximumByBot(botId,space));}
    @GetMapping("/version/publish-result")
    public LegacyResult<List<JSONObject>> results(@RequestParam String flowId,@RequestParam String name,@RequestHeader(value="space-id",required=false)String space){return LegacyResult.success(publication.results(flowId,name,space));}
}
