package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;import com.ruoyi.paiflow.service.WorkflowControlCompatibilityService;import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy/workflow") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWorkflowControlCompatibilityController {
 private final WorkflowControlCompatibilityService service;public LegacyWorkflowControlCompatibilityController(WorkflowControlCompatibilityService service){this.service=service;}
 @GetMapping("/copy-flow")public LegacyResult<Boolean> copy(@RequestHeader(value="space-id",required=false)String space,@RequestParam String sourceFlowId,@RequestParam String targetFlowId,@RequestHeader(value="X-Source-Revision",required=false)String source,@RequestHeader(value="If-Match",required=false)String target){return LegacyResult.success(service.copy(space,sourceFlowId,targetFlowId,LegacyWorkflowController.revision(null,source),LegacyWorkflowController.revision(null,target)));}
 @PostMapping("/internal-clone")public LegacyResult<JSONObject> clone(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body){return LegacyResult.success(service.internalClone(space,body));}
 @GetMapping("/get-talk-agent-config")public LegacyResult<JSONObject> talk(@RequestHeader(value="space-id",required=false)String space,@RequestParam long botId,@RequestParam(required=false)String version,@RequestParam String type){return LegacyResult.success(service.talk(space,botId,version,type));}
 @GetMapping("/replace-appId")public LegacyResult<Void> replace(@RequestHeader(value="space-id",required=false)String space,@RequestParam String appId,@RequestParam String flowId){service.replaceApplication(space,flowId,appId);return LegacyResult.success(null);}
}
