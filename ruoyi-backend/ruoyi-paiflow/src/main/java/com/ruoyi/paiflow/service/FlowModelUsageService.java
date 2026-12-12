package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.adapter.legacy.LegacyWorkflowScopeFacade;
import com.ruoyi.paiflow.domain.NodeCatalog;
import com.ruoyi.paiflow.mapper.WorkflowMapper;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
/** 原getFlowUseList按domain去重读取三种模型节点的兼容元数据，不授予模型调用权限。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class FlowModelUsageService {
    private final WorkflowMapper workflows;private final LegacyWorkflowScopeFacade scope;
    public FlowModelUsageService(WorkflowMapper workflows,LegacyWorkflowScopeFacade scope){this.workflows=workflows;this.scope=scope;}
    public List<JSONObject> list(String flowId,String header){if(flowId==null || flowId.isBlank() || flowId.length()>128)throw new ServiceException("flowId无效",400);var row=workflows.findByFlowId(flowId);if(row==null)throw new ServiceException("工作流不存在",404);scope.detail(row.getId(),header,null);if(row.getCanvasJson()==null)throw new ServiceException("工作流画布为空",422);return extract(JSON.parseObject(row.getCanvasJson()));}
    static List<JSONObject> extract(JSONObject canvas){WorkflowJsonBoundary.check(canvas,"data",16*1024*1024);var nodes=canvas.getJSONArray("nodes");if(nodes==null)throw new ServiceException("工作流缺少节点",422);var domains=new HashSet<String>();var out=new ArrayList<JSONObject>();for(Object raw:nodes)if(raw instanceof JSONObject node && Set.of("spark-llm","decision-making","extractor-parameter").contains(NodeCatalog.typeOf(node.getString("id")))){var data=node.get("data") instanceof String text?JSON.parseObject(text):node.getJSONObject("data");var p=data==null?null:data.get("nodeParam") instanceof String text?JSON.parseObject(text):data.getJSONObject("nodeParam");if(p==null)throw new ServiceException("模型节点缺少参数",422);String domain=p.getString("domain");if(!domains.add(domain))continue;String patch=p.getString("patchId");out.add(JSONObject.of("domain",domain,"channel",p.getString("serviceId"),"patchId","0".equals(patch)?null:patch));}return out;}
}
