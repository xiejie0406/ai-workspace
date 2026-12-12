package com.ruoyi.paiflow.controller;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.paiflow.service.ConversationService;
import org.springframework.web.bind.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/** 会话正式应用运行沿用中心应用准入；旧消息流展示由其独立适配器承接。 */
@RestController
@RequestMapping("/paiflow/conversations")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ConversationController {
    private final ConversationService service;
    public ConversationController(ConversationService service){this.service=service;}
    @GetMapping("/{id}") public AjaxResult detail(@RequestHeader(value="space-id",required=false)String space,@PathVariable long id){return AjaxResult.success(service.detail(space,id));}
    @PostMapping("/{id}/applications/{applicationId}/runs") public AjaxResult run(@RequestHeader(value="space-id",required=false)String space,@PathVariable long id,@PathVariable String applicationId,@RequestHeader("X-PaiFlow-Request-Key")String key,@RequestBody JSONObject body){return AjaxResult.success(service.invoke(space,id,applicationId,key,body));}
}
