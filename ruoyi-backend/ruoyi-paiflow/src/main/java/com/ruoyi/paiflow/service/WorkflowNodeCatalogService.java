package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

/** 原WorkflowService三个公开目录算法；当前值只从中心公开配置Mapper读取。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class WorkflowNodeCatalogService {
    private final ConfigInfoService configs;private final boolean pre;
    public WorkflowNodeCatalogService(ConfigInfoService configs,Environment environment){this.configs=configs;pre="pre".equals(environment.getProperty("spring.profiles.active",""));}
    public JSONArray templates(Integer source){
        // 原source形参未改变COMMON=1筛选；完整profile恰为pre时选PRE目录。
        var grouped=new LinkedHashMap<String,JSONArray>();
        for(var row:configs.list(pre?"WORKFLOW_NODE_TEMPLATE_PRE":"WORKFLOW_NODE_TEMPLATE")){
            if(row.code()==null||!row.code().contains("1"))continue;
            JSONObject node;try{node=JSON.parseObject(row.value());}catch(RuntimeException invalid){throw new ServiceException("原节点模板未配置有效对象",503);}
            if(node==null||node.getJSONObject("data")==null)throw new ServiceException("原节点模板缺少节点结构",503);
            grouped.computeIfAbsent(row.name(),ignored->new JSONArray()).add(node);
        }
        var result=new JSONArray();grouped.forEach((name,nodes)->result.add(JSONObject.of("name",name,"nodes",nodes)));return result;
    }
    public List<JSONObject> agentStrategies(){return strategies("WORKFLOW_AGENT_STRATEGY","agentStrategy");}
    public List<JSONObject> knowledgeProStrategies(){return strategies("WORKFLOW_KNOWLEDGE_PRO_STRATEGY","knowledgeProStrategy");}
    private List<JSONObject> strategies(String category,String code){
        var result=new ArrayList<JSONObject>();for(var row:configs.list(category,code)){
            int number;try{number=Integer.parseInt(row.remarks());}catch(RuntimeException invalid){throw new ServiceException("原策略代码未配置有效整数",503);}
            result.add(JSONObject.of("name",row.name(),"description",row.value(),"code",number));
        }return List.copyOf(result);
    }
}
