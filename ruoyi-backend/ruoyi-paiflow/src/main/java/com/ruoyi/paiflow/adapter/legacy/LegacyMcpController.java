package com.ruoyi.paiflow.adapter.legacy;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.McpResourceService;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/** 原React MCP选择/详情/调试入口，沿用原服务路径及回执信封。 */
@RestController
@RequestMapping("/paiflow/legacy/workflow")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyMcpController {
    private final McpResourceService service;
    public LegacyMcpController(McpResourceService service){this.service=service;}
    @GetMapping("/get-mcp-server-list-locally")
    public LegacyResult<List<JSONObject>> list(@RequestHeader(value="space-id",required=false)String space,@RequestParam(required=false)String categoryId,@RequestParam(defaultValue="1")int pageNo,@RequestParam(defaultValue="1000")int pageSize,@RequestParam(required=false)Boolean authorized){return LegacyResult.success(service.list(space,categoryId,pageNo,pageSize,authorized));}
    @GetMapping("/get-server-tool-detail-locally")
    public LegacyResult<JSONObject> detail(@RequestHeader(value="space-id",required=false)String space,@RequestParam String serverId){return LegacyResult.success(service.detail(space,serverId));}
    @PostMapping("/debug-server-tool")
    public LegacyResult<JSONObject> debug(@RequestHeader(value="space-id",required=false)String space,@RequestHeader(value="X-PaiFlow-Request-Key",required=false)String key,@RequestBody JSONObject body){return LegacyResult.success(service.debug(space,key,body));}
}
