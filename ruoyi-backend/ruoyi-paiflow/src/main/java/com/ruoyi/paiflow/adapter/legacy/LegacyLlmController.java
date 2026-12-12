package com.ruoyi.paiflow.adapter.legacy;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.ModelSelectionService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

/** 保留原画布获取模型及参数的接口，appId不参与身份或资源授权。 */
@RestController
@RequestMapping("/paiflow/legacy/llm")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyLlmController {
    private final ModelSelectionService models;
    public LegacyLlmController(ModelSelectionService models){this.models=models;}
    @GetMapping("/auth-list")
    public LegacyResult<JSONObject> authList(@RequestHeader(value="space-id",required=false) String space,@RequestParam(required=false) String appId,@RequestParam(defaultValue="workflow") String scene,@RequestParam(required=false) String nodeType) {
        return LegacyResult.success(models.authList(space,scene,nodeType));
    }
    @GetMapping({"/self-model-config","/inter1"})
    public LegacyResult<JSONArray> configuration(@RequestHeader(value="space-id",required=false) String space,@RequestParam long id,@RequestParam int llmSource) {
        return LegacyResult.success(models.configuration(space,id,llmSource));
    }
}
