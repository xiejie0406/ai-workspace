package com.ruoyi.paiflow.controller;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.paiflow.service.ApiKeyService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/paiflow/api-keys")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ApiKeyController {
    private final ApiKeyService keys;
    public ApiKeyController(ApiKeyService keys){this.keys=keys;}
    @GetMapping public AjaxResult page(@RequestHeader(value="space-id",required=false)String space,@RequestParam(defaultValue="1")int page,@RequestParam(defaultValue="20")int pageSize){return AjaxResult.success(keys.page(space,page,pageSize));}
    @GetMapping("/{id}") public AjaxResult detail(@PathVariable String id){return AjaxResult.success(keys.detail(id));}
    @PostMapping
    @Log(title="PaiFlow调用密钥",businessType=BusinessType.INSERT,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult create(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body,jakarta.servlet.http.HttpServletResponse response){response.setHeader("Cache-Control","no-store");return AjaxResult.success(keys.create(space,body.getString("name"),body.getString("desc")));}
    @PutMapping("/{id}")
    @Log(title="PaiFlow调用密钥",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult update(@PathVariable String id,@RequestParam long revision,@RequestBody JSONObject body){return AjaxResult.success(keys.update(id,revision,body));}
    @PostMapping("/{id}/rotate")
    @Log(title="PaiFlow调用密钥轮换",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult rotate(@PathVariable String id,@RequestParam long revision,jakarta.servlet.http.HttpServletResponse response){response.setHeader("Cache-Control","no-store");return AjaxResult.success(keys.rotate(id,revision));}
    @DeleteMapping("/{id}")
    @Log(title="PaiFlow调用密钥撤销",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult revoke(@PathVariable String id,@RequestParam long revision){keys.revoke(id,revision);return AjaxResult.success();}
    @PostMapping("/{id}/applications/{application}")
    @Log(title="PaiFlow调用密钥绑定",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult bind(@PathVariable String id,@PathVariable String application,@RequestParam long revision){keys.bind(id,application,revision);return AjaxResult.success();}
    @PostMapping("/publications/{preparation}")
    @Log(title="PaiFlow API渠道发布",businessType=BusinessType.INSERT,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult publish(@PathVariable String preparation){return AjaxResult.success(keys.publish(preparation));}
    @DeleteMapping("/publications/{application}")
    @Log(title="PaiFlow API渠道下线",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public AjaxResult unpublish(@PathVariable String application){keys.unpublish(application);return AjaxResult.success();}
}
