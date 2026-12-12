package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.ToolCommunityService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy/tool")
@ConditionalOnProperty(prefix="paiflow",name={"enabled","tools.enabled"},havingValue="true")
public class LegacyToolCommunityController {
    private final ToolCommunityService community;
    public LegacyToolCommunityController(ToolCommunityService community){this.community=community;}
    @PostMapping("/list-tool-square") public LegacyResult<JSONObject> page(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body){return LegacyResult.success(community.page(space,body));}
    @GetMapping("/get-tool-default-icon") public LegacyResult<JSONObject> icon(){return LegacyResult.success(community.defaultIcon());}
    @GetMapping("/favorite") public LegacyResult<Integer> favorite(@RequestHeader(value="space-id",required=false)String space,@RequestParam String toolId,@RequestParam int favoriteFlag,@RequestParam(defaultValue="false")boolean isMcp){return LegacyResult.success(community.favorite(space,toolId,favoriteFlag,isMcp));}
    @PostMapping("/feedback") public LegacyResult<Void> feedback(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body){community.feedback(space,body);return LegacyResult.success(null);}
    @GetMapping("/add-tool-operateHistory") public LegacyResult<Void> visit(@RequestHeader(value="space-id",required=false)String space,@RequestParam String toolId,@RequestParam(defaultValue="false")boolean isMcp){community.visit(space,toolId,isMcp);return LegacyResult.success(null);}
    @GetMapping("/publish-square") public LegacyResult<JSONObject> publish(@RequestHeader(value="space-id",required=false)String space,@RequestParam long id,@RequestParam long revision){return LegacyResult.success(community.publish(space,id,revision));}
    @PostMapping("/unpublish-square") public LegacyResult<Void> withdraw(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body){community.withdraw(space,body.getLongValue("id"),body.getLongValue("revision",-1));return LegacyResult.success(null);}
}
