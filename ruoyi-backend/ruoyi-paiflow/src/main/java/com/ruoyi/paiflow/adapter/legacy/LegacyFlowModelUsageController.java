package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.FlowModelUsageService;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/paiflow/legacy/llm")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyFlowModelUsageController {
    private final FlowModelUsageService usage;
    public LegacyFlowModelUsageController(FlowModelUsageService usage){this.usage=usage;}
    @GetMapping("/flow-use-list") public LegacyResult<List<JSONObject>> list(@RequestParam String flowId,@RequestHeader(value="space-id",required=false)String space){return LegacyResult.success(usage.list(flowId,space));}
}
