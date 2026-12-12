package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.WorkflowPromptQueryService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy/workflow") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWorkflowPromptQueryController {
 private final WorkflowPromptQueryService service;public LegacyWorkflowPromptQueryController(WorkflowPromptQueryService service){this.service=service;}
 @GetMapping("/get-list-by-LLM") public LegacyResult<java.util.List<JSONObject>> list(@RequestHeader(value="space-id",required=false)String header,@RequestParam(required=false)String search){return LegacyResult.success(service.list(header,search));}
 @GetMapping("/get-workflow-prompt-status") public LegacyResult<JSONObject> status(@RequestHeader(value="space-id",required=false)String header,@RequestParam long id){return LegacyResult.success(service.status(header,id));}
}
