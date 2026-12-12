package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.WorkflowSquareService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy/workflow") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWorkflowSquareController {
 private final WorkflowSquareService service;public LegacyWorkflowSquareController(WorkflowSquareService service){this.service=service;}
 @GetMapping("/square")public LegacyResult<JSONObject> page(@RequestParam(defaultValue="1")int current,@RequestParam(defaultValue="20")int pageSize,@RequestParam(required=false)String search,@RequestParam(required=false)Integer tagFlag,@RequestParam(required=false)Long tags){return LegacyResult.success(service.page(current,pageSize,search,tagFlag,tags));}
 @PostMapping("/public-copy")public LegacyResult<JSONObject> copy(@RequestHeader(value="space-id",required=false)String header,@RequestBody JSONObject body){return LegacyResult.success(service.copy(header,body));}
}
