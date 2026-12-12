package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.ToolDebugService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/paiflow/legacy/tool")
@ConditionalOnProperty(prefix="paiflow",name={"enabled","tools.enabled"},havingValue="true")
public class LegacyToolDebugController {
    private final ToolDebugService debug;
    public LegacyToolDebugController(ToolDebugService debug){this.debug=debug;}
    @PostMapping("/debug-tool")
    public LegacyResult<Object> debug(@RequestHeader(value="space-id",required=false)String space,@RequestHeader("X-PaiFlow-Request-Key")String key,@RequestBody JSONObject body){return LegacyResult.success(debug.debug(space,key,body));}
}
