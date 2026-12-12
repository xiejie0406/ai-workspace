package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy/workflow/version") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWorkflowVersionInspectionController {
 private final WorkflowVersionInspectionService service;public LegacyWorkflowVersionInspectionController(WorkflowVersionInspectionService service){this.service=service;}
 @GetMapping("/list-botId")public LegacyResult<WorkflowService.VersionPage> byBot(@RequestHeader(value="space-id",required=false)String header,@RequestParam long botId,@RequestParam(defaultValue="1")int current,@RequestParam(defaultValue="10")int size){return LegacyResult.success(service.byBot(botId,header,current,size));}
 @PostMapping("/get-version-sys-data")public LegacyResult<JSONObject> systemData(@RequestHeader(value="space-id",required=false)String header,@RequestBody JSONObject body){return LegacyResult.success(service.systemData(body,header));}
 @PostMapping("/have-version-sys-data")public LegacyResult<JSONObject> hasSystemData(@RequestHeader(value="space-id",required=false)String header,@RequestBody JSONObject body){return LegacyResult.success(service.hasSystemData(body,header));}
 @PostMapping("/update-channel-result")public LegacyResult<JSONObject> reconcile(@RequestHeader(value="space-id",required=false)String header,@RequestBody JSONObject body){return LegacyResult.success(service.reconcile(body,header));}
}
