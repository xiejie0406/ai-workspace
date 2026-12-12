package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.WechatPreauthorizationService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/paiflow/legacy/publish/bots")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWechatAuthorizationController {
    private final WechatPreauthorizationService wechat;
    private com.ruoyi.paiflow.service.WechatCallbackService callbacks;
    @org.springframework.beans.factory.annotation.Autowired public void useCallbacks(com.ruoyi.paiflow.service.WechatCallbackService callbacks){this.callbacks=callbacks;}
    public LegacyWechatAuthorizationController(WechatPreauthorizationService wechat){this.wechat=wechat;}
    @PostMapping("/{botId}/bind-wechat")
    public LegacyResult<JSONObject> bind(@PathVariable long botId,@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body,jakarta.servlet.http.HttpServletResponse response){response.setHeader("Cache-Control","no-store");return LegacyResult.success(wechat.prepare(botId,space,body.getString("appid")));}
    @GetMapping("/{botId}/wechat-bindings")
    public LegacyResult<java.util.List<JSONObject>> bindings(@PathVariable long botId,@RequestHeader(value="space-id",required=false)String space){return LegacyResult.success(callbacks.bindings(botId,space));}
    @DeleteMapping("/wechat-bindings/{id}")
    @com.ruoyi.common.annotation.Log(title="PaiFlow微信本地绑定撤回",businessType=com.ruoyi.common.enums.BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public LegacyResult<JSONObject> revoke(@PathVariable String id,@RequestParam long revision){callbacks.revokeLocal(id,revision);return LegacyResult.success(JSONObject.of("authorizationState","LOCAL_REVOKED","remoteAuthorizationStatus","not_confirmed"));}
}
