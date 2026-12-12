package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.service.WorkflowComparisonService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy/workflow") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWorkflowComparisonController {
 private final WorkflowComparisonService service;public LegacyWorkflowComparisonController(WorkflowComparisonService service){this.service=service;}
 @PostMapping("/save-comparisons") public LegacyResult<String> save(@RequestHeader(value="space-id",required=false)String header,@RequestBody JSONArray body){return LegacyResult.success(service.save(header,body));}
 @GetMapping("/list-comparisons") public LegacyResult<java.util.List<JSONObject>> list(@RequestHeader(value="space-id",required=false)String header,@RequestParam String promptId){return LegacyResult.success(service.list(header,promptId));}
 @PostMapping("/delete-comparisons") public LegacyResult<Void> remove(@RequestHeader(value="space-id",required=false)String header,@RequestBody JSONObject body){service.remove(header,body);return LegacyResult.success(null);}
}
