package com.ruoyi.paiflow.adapter.legacy;
import com.ruoyi.paiflow.service.WorkflowNodeCatalogService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** 原React编排节点/策略目录，复用已认证主体及既有公开配置边界。 */
@RestController @RequestMapping("/paiflow/legacy/workflow")
@PreAuthorize("isAuthenticated()")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWorkflowNodeCatalogController {
    private final WorkflowNodeCatalogService catalog;
    public LegacyWorkflowNodeCatalogController(WorkflowNodeCatalogService catalog){this.catalog=catalog;}
    @GetMapping("/node-template") public LegacyResult<?> templates(@RequestParam(required=false)Integer source){return LegacyResult.success(catalog.templates(source));}
    @GetMapping("/get-agent-strategy") public LegacyResult<?> agents(){return LegacyResult.success(catalog.agentStrategies());}
    @GetMapping("/get-knowledge-pro-strategy") public LegacyResult<?> knowledge(){return LegacyResult.success(catalog.knowledgeProStrategies());}
}
