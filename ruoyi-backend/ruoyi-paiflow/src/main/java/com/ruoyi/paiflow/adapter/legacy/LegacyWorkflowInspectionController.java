package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.WorkflowInspectionService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy/workflow") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWorkflowInspectionController {
 private final WorkflowInspectionService service;public LegacyWorkflowInspectionController(WorkflowInspectionService service){this.service=service;}
 @GetMapping("/is-simple-io")public LegacyResult<Boolean> simple(@RequestParam long id,@RequestHeader(value="space-id",required=false)String header){return LegacyResult.success(service.simple(id,header));}
 @GetMapping("/trainable-nodes")public LegacyResult<java.util.List<JSONObject>> trainable(@RequestParam long id,@RequestHeader(value="space-id",required=false)String header){return LegacyResult.success(service.trainable(id,header));}
 @GetMapping("/get-inputs-yype")public LegacyResult<JSONObject> types(@RequestParam String flowId,@RequestHeader(value="space-id",required=false)String header){return LegacyResult.success(service.types(flowId,header));}
 @GetMapping("/get-inputs-info")public LegacyResult<String> inputs(@RequestParam String flowId,@RequestHeader(value="space-id",required=false)String header){return LegacyResult.success(service.inputs(flowId,header));}
 @GetMapping("/has-qa-node")public LegacyResult<Boolean> question(@RequestParam long botId,@RequestHeader(value="space-id",required=false)String header){return LegacyResult.success(service.hasQuestion(botId,header));}
 @GetMapping("/get-flow-advanced-config")public LegacyResult<JSONObject> advanced(@RequestParam long botId,@RequestHeader(value="space-id",required=false)String header){return LegacyResult.success(service.advanced(botId,header));}
 @PostMapping("/get-model-info")public LegacyResult<java.util.List<JSONObject>> models(@RequestBody JSONObject body,@RequestHeader(value="space-id",required=false)String header){return LegacyResult.success(service.models(header,body));}
}
