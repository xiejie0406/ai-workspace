package com.ruoyi.paiflow.adapter.legacy;
import com.ruoyi.paiflow.service.AgentPromptTemplateService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy/workflow/agent-node")
@ConditionalOnProperty(prefix="paiflow",name={"enabled","prompt-library.enabled"},havingValue="true")
public class LegacyAgentPromptTemplateController {
    private final AgentPromptTemplateService templates;
    public LegacyAgentPromptTemplateController(AgentPromptTemplateService templates){this.templates=templates;}
    @GetMapping("/prompt-template") public LegacyResult<?> list(@RequestParam int current,@RequestParam int pageSize,@RequestParam(required=false)String search){return LegacyResult.success(templates.list(current,pageSize,search));}
}
