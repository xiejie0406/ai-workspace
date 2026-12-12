package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;import com.ruoyi.paiflow.service.LegacyResourceStatusService;import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyResourceStatusController {
 private final LegacyResourceStatusService service;public LegacyResourceStatusController(LegacyResourceStatusService service){this.service=service;}
 @PostMapping("/workflow/take-off-bot")public LegacyResult<Boolean> takeOff(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject request){return LegacyResult.success(service.takeOff(space,request));}
 @PutMapping("/repo/update-repo-status")public LegacyResult<Boolean> repo(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject request){service.repoStatus(space,request);return LegacyResult.success(null);}
}
