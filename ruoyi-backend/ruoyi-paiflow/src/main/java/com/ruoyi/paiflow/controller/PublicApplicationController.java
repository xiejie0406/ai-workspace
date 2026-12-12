package com.ruoyi.paiflow.controller;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.service.ApiKeyService;
import com.ruoyi.paiflow.service.PlatformExecutionIdentity;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

/** 凭据只在这一条受限应用invoke路径生效；不注册全局Filter或通用Bearer身份。 */
@Anonymous
@RestController
@RequestMapping("/paiflow/public/applications")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class PublicApplicationController {
    private final ApiKeyService keys;private final PlatformExecutionIdentity identities;
    public PublicApplicationController(ApiKeyService keys,PlatformExecutionIdentity identities){this.keys=keys;this.identities=identities;}
    @PostMapping("/{application}/invoke")
    public AjaxResult invoke(@PathVariable String application,@RequestHeader("X-PaiFlow-API-Key")String token,@RequestHeader("X-Request-Key")String requestKey,@RequestBody JSONObject body){
        var key=keys.authenticate(token);
        if(body==null || !java.util.Set.of("input","timeoutSeconds").containsAll(body.keySet()) || !(body.get("input") instanceof JSONObject))throw new ServiceException("调用正文仅接受input及timeoutSeconds",400);
        return identities.asUser(key.getOwnerUserId(),()->AjaxResult.success(keys.invoke(token,application,requestKey,body.getJSONObject("input"),body.getIntValue("timeoutSeconds",300))));
    }
    @ExceptionHandler(ServiceException.class)
    public org.springframework.http.ResponseEntity<AjaxResult> failure(ServiceException error){int status=error.getCode()==null?500:error.getCode();if(status<400 || status>599)status=500;return org.springframework.http.ResponseEntity.status(status).body(AjaxResult.error(status,error.getMessage()));}
}
