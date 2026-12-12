package com.ruoyi.paiflow.adapter.legacy;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.service.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

/** 原智能体分析页复用同一已接受运行事件，不能把人工反馈当作节点错误。 */
@RestController
@RequestMapping("/paiflow/legacy/u/bot/v2/data-analysis")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyBotErrorAnalysisController {
 private final AgentService agents;private final WorkflowErrorService errors;
 public LegacyBotErrorAnalysisController(AgentService agents,WorkflowErrorService errors){this.agents=agents;this.errors=errors;}
 @PostMapping("/error-node-list")
 public LegacyResult<JSONObject> read(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body){
  RunJsonBoundary.fields(body,Set.of("botId"),Set.of());long id=DataResourceService.id(body.get("botId"));
  var before=agents.legacyDetail(id,space);String flow=before.getString("flowId");
  if(flow==null||flow.isBlank())throw new ServiceException("此智能体没有绑定可分析的工作流",409);
  var request=JSONObject.of("flowId",flow);var nodes=errors.nodes(space,request);var users=errors.users(space,request);
  var after=agents.legacyDetail(id,space);
  if(!Objects.equals(before.get("revision"),after.get("revision"))||!Objects.equals(flow,after.get("flowId")))throw new ServiceException("分析期间智能体工作流绑定已变化",409);
  return LegacyResult.success(JSONObject.of("errorList",nodes,"feedbackList",users));
 }
}
