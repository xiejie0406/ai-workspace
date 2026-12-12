package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.WorkflowNodeDebugService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy/workflow") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWorkflowNodeDebugController {
 @ModelAttribute public void noStore(jakarta.servlet.http.HttpServletResponse response){response.setHeader("Cache-Control","no-store");}
 private final WorkflowNodeDebugService service;
 public LegacyWorkflowNodeDebugController(WorkflowNodeDebugService service){this.service=service;}
 @PostMapping("/code/run")public LegacyResult<Object> code(@RequestHeader(value="space-id",required=false)String space,@RequestHeader("X-PaiFlow-Request-Key")String key,@RequestBody JSONObject body){return service.startCode(space,key,body);}
 @PostMapping("/node/debug/{nodeId}")public LegacyResult<Object> node(@RequestHeader(value="space-id",required=false)String space,@RequestHeader("X-PaiFlow-Request-Key")String key,@PathVariable String nodeId,@RequestBody JSONObject body){return service.startNode(space,key,nodeId,body);}
 @PostMapping("/node-debug/cancel")public LegacyResult<Object> cancelKey(@RequestHeader(value="space-id",required=false)String space,@RequestHeader("X-PaiFlow-Request-Key")String key){return service.cancelByKey(space,key);}
 @GetMapping("/node-debug/runs/{runId}")public LegacyResult<Object> result(@RequestHeader(value="space-id",required=false)String space,@RequestHeader("X-PaiFlow-Request-Key")String key,@PathVariable String runId){return service.result(space,key,runId);}
 @PostMapping("/node-debug/runs/{runId}/cancel")public LegacyResult<Object> cancel(@RequestHeader(value="space-id",required=false)String space,@RequestHeader("X-PaiFlow-Request-Key")String key,@PathVariable String runId){return service.cancel(space,key,runId);}
}
