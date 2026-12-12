package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;import com.ruoyi.paiflow.service.WorkflowEvaluationMetadataService;import java.util.*;import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy/workflow") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWorkflowEvaluationMetadataController {
 private final WorkflowEvaluationMetadataService service;public LegacyWorkflowEvaluationMetadataController(WorkflowEvaluationMetadataService service){this.service=service;}
 @GetMapping("/auto-add-eval-set-data")public LegacyResult<List<JSONObject>> samples(@RequestHeader(value="space-id",required=false)String space,@RequestParam long id){return LegacyResult.success(service.autoAdded(space,id));}
 @GetMapping("/eval-page-first-time")public LegacyResult<Boolean> seen(@RequestHeader(value="space-id",required=false)String space,@RequestParam long id){return LegacyResult.success(service.markSeen(space,id));}
}
