package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.paiflow.service.AgentService;
import com.ruoyi.paiflow.service.ApiKeyService;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
/** 原API密钥管理路径；列表/详情只给掩码，明文仅首次创建和显式轮换返回。 */
@RestController
@RequestMapping("/paiflow/legacy/xingchen-api")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyApiKeyController {
    private final ApiKeyService keys;
    public LegacyApiKeyController(ApiKeyService keys){this.keys=keys;}
    @PostMapping({"/create","/create/"})
    @Log(title="PaiFlow原调用密钥创建",businessType=BusinessType.INSERT,isSaveRequestData=false,isSaveResponseData=false)
    public LegacyResult<String> create(@RequestHeader(value="space-id",required=false)String space,@RequestParam String name,@RequestParam(required=false)String desc,jakarta.servlet.http.HttpServletResponse response){response.setHeader("Cache-Control","no-store");return LegacyResult.success(keys.create(space,name,desc).getString("token"));}
    @GetMapping("/search")
    public LegacyResult<JSONObject> page(@RequestHeader(value="space-id",required=false)String space,@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int pageSize){return LegacyResult.success(keys.page(space,page,pageSize));}
    @GetMapping("/detailsByKeyId")
    public LegacyResult<JSONObject> detail(@RequestParam String keyId){return LegacyResult.success(keys.detail(keyId));}
    @PostMapping("/delete")
    @Log(title="PaiFlow原调用密钥撤销",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public LegacyResult<Void> revoke(@RequestParam String keyId,@RequestParam long revision){keys.revoke(keyId,revision);return LegacyResult.success(null);}
    @PostMapping("/update")
    @Log(title="PaiFlow原调用密钥修改",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public LegacyResult<JSONObject> update(@RequestBody JSONObject body){String id=body.getString("keyId");if(id==null)id=body.getString("id");return LegacyResult.success(keys.update(id,AgentService.number(body.get("revision"),"revision",false),body));}
    @GetMapping("/bot/api/searchBotApiInfoByKeyId")
    public LegacyResult<List<JSONObject>> bindings(@RequestParam String keyId){return LegacyResult.success(keys.boundApplications(keyId));}
    @GetMapping("/getModelDetail")
    public LegacyResult<JSONObject> usage(@RequestParam String keyId){var key=keys.detail(keyId);return LegacyResult.success(JSONObject.of("keyId",keyId,"requestLimit",key.get("requestLimit"),"usedRequests",key.get("usedRequests"),"windowStartedAt",key.get("windowStartedAt"),"modelTokenUsageStatus","requires_run_usage_aggregation"));}
}
