package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.AgentService;
import com.ruoyi.paiflow.service.WechatCallbackService;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
/** 原浏览器回调只回读已确认的服务端状态；浏览器提交不会制造授权成功。 */
@RestController
@RequestMapping("/paiflow/legacy/api/wx")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWechatBrowserCallbackController {
    private final WechatCallbackService callbacks;
    public LegacyWechatBrowserCallbackController(WechatCallbackService callbacks){this.callbacks=callbacks;}
    @PostMapping("/authCallback")
    public LegacyResult<List<JSONObject>> status(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body){return LegacyResult.success(callbacks.bindings(AgentService.number(body.get("botId"),"botId",true),space));}
}
