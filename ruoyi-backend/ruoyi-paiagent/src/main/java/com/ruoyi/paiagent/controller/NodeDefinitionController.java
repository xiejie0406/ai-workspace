package com.ruoyi.paiagent.controller;

import com.ruoyi.paiagent.common.Result;
import com.ruoyi.paiagent.entity.NodeDefinition;
import com.ruoyi.paiagent.service.NodeDefinitionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 节点定义控制器
 */
@Tag(name = "节点定义接口")
@RestController("paiagentNodeDefinitionController")
@RequestMapping("/paiagent/node-types")
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="paiagent", name="enabled", havingValue="true")
public class NodeDefinitionController {
    
    @Autowired
    private NodeDefinitionService nodeDefinitionService;
    
    @Operation(summary = "查询所有节点类型")
    @GetMapping
    @org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('paiagent:workflow:query')")
    public Result<List<NodeDefinition>> listNodeTypes() {
        List<NodeDefinition> list = nodeDefinitionService.listAllNodeDefinitions();
        return Result.success(list);
    }
}
