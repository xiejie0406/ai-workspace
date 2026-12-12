package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;import com.ruoyi.paiflow.service.WorkflowErrorService;import java.util.*;import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy/workflow") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWorkflowErrorController {
 private final WorkflowErrorService service;public LegacyWorkflowErrorController(WorkflowErrorService service){this.service=service;}
 @PostMapping("/get-node-error-info")public LegacyResult<List<JSONObject>> nodes(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body){return LegacyResult.success(service.nodes(space,body));}
 @PostMapping("/get-user-feedback-error-info")public LegacyResult<List<JSONObject>> users(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body){return LegacyResult.success(service.users(space,body));}
}
