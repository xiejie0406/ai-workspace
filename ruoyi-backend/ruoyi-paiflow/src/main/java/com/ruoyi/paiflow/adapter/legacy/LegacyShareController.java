package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.ShareService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyShareController {
    private final ShareService shares;
    public LegacyShareController(ShareService shares){this.shares=shares;}
    @PostMapping({"/share/get-share-key","/agent/getShareKey"}) public LegacyResult<JSONObject> key(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body,jakarta.servlet.http.HttpServletResponse response){response.setHeader("Cache-Control","no-store");return LegacyResult.success(shares.create(space,body));}
    @PostMapping("/share/add-shared-agent") public LegacyResult<JSONObject> accept(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body){return LegacyResult.success(shares.accept(space,body.getString("shareAgentKey")));}
    @DeleteMapping("/share/{id}") public LegacyResult<Void> revoke(@PathVariable String id,@RequestParam long revision){shares.revoke(id,revision);return LegacyResult.success(null);}
}
