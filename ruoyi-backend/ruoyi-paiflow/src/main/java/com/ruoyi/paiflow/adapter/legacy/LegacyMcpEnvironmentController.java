package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;import com.ruoyi.paiflow.service.McpEnvironmentService;import jakarta.servlet.http.HttpServletResponse;import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy/workflow") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyMcpEnvironmentController {
 private final McpEnvironmentService service;public LegacyMcpEnvironmentController(McpEnvironmentService service){this.service=service;}
 @GetMapping("/get-env-key")public LegacyResult<JSONObject> read(@RequestHeader(value="space-id",required=false)String space,@RequestParam String serverId,HttpServletResponse response){response.setHeader("Cache-Control","no-store");return LegacyResult.success(service.describe(space,serverId));}
 @PostMapping("/push-env-key")public LegacyResult<String> push(@RequestHeader(value="space-id",required=false)String space,@RequestHeader(value="X-PaiFlow-Request-Key",required=false)String key,@RequestBody JSONObject body,HttpServletResponse response){response.setHeader("Cache-Control","no-store");return LegacyResult.success(service.publish(space,key,body));}
}
