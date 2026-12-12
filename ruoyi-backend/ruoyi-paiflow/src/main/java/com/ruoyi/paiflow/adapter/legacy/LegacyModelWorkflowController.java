package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.service.ModelWorkflowCompatibilityService;
import org.springframework.web.bind.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
/** 原模型兼容入口只使用当前若依身份和中心草稿revision。 */
@RestController @RequestMapping("/paiflow/legacy/api/model")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyModelWorkflowController {
 private final ModelWorkflowCompatibilityService service;
 public LegacyModelWorkflowController(ModelWorkflowCompatibilityService service){this.service=service;}
 @GetMapping("/check-model-base") public LegacyResult<Boolean> check(@RequestHeader(value="space-id",required=false)String space,@RequestParam long llmId,@RequestParam(required=false)Long modelId,@RequestParam(required=false)Long sourceCatalogId,@RequestParam String serviceId,@RequestParam String url,@RequestParam(required=false)String uid,@RequestParam(required=false)Long spaceId){LegacyModelController.scope(space,spaceId);return LegacyResult.success(service.checkLegacy(space,llmId,modelId,sourceCatalogId,serviceId,url));}
 @GetMapping("/off-model") public LegacyResult<JSONObject> off(@RequestHeader(value="space-id",required=false)String space,@RequestParam long llmId,@RequestParam(required=false)Long modelId,@RequestParam(required=false)Long sourceCatalogId,@RequestParam String serviceId,@RequestParam(required=false)String flowId,@RequestParam(required=false)String workflowRevisions){return LegacyResult.success(service.offLegacy(space,llmId,modelId,sourceCatalogId,serviceId,flowId,workflowRevisions==null?null:JSON.parseObject(workflowRevisions)));}
}
