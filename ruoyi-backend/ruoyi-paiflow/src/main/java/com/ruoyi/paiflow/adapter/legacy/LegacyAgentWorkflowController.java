package com.ruoyi.paiflow.adapter.legacy;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.paiflow.service.AgentService;
import com.ruoyi.paiflow.adapter.legacy.dto.LegacyWorkflowInputTypeDto;
import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

/** 画布/Agent共用一次事务；模板和发布缺真实依赖时明确失败。 */
@RestController
@RequestMapping("/paiflow/legacy")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyAgentWorkflowController {
    private final AgentService agents;
    private com.ruoyi.paiflow.service.LegacyApiPublicationService publications;
    @org.springframework.beans.factory.annotation.Autowired public void usePublications(com.ruoyi.paiflow.service.LegacyApiPublicationService value){publications=value;}
    public LegacyAgentWorkflowController(AgentService agents) { this.agents=agents; }
    @PostMapping("/workflow/base-save")
    @Log(title="PaiFlow工作流智能体",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public LegacyResult<JSONObject> save(@RequestBody JSONObject body,@RequestHeader(value="space-id",required=false) String space,@RequestHeader(value="If-Match",required=false) String match,@RequestHeader(value="X-Workflow-Revision",required=false) String workflowMatch,HttpServletResponse response) { var request=LegacyBotController.form(body);return LegacyBotController.result(body.get("botId")==null?agents.legacyCreate(space,3,request):agents.legacyUpdate(LegacyBotController.id(body),space,LegacyBotController.revision(body,match),LegacyBotController.workflowRevision(body,workflowMatch),request),response); }
    @PostMapping("/workflow/copy-bot")
    @Log(title="PaiFlow工作流智能体复制",businessType=BusinessType.INSERT,isSaveRequestData=false,isSaveResponseData=false)
    public LegacyResult<Void> copy(@RequestParam long botId,@RequestHeader(value="space-id",required=false) String space) { agents.legacyCopy(botId,space);return LegacyResult.success(null); }
    @PostMapping("/workflow/bot/get-inputs-type")
    @Log(title="PaiFlow智能体输入类型同步",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public LegacyResult<List<LegacyWorkflowInputTypeDto>> inputTypes(@RequestBody JSONObject body,@RequestHeader(value="space-id",required=false) String space,HttpServletResponse response) {
        var result=agents.legacyInputTypes(LegacyBotController.id(body),space);
        response.setHeader("ETag","\""+result.agentRevision()+"\"");response.setHeader("X-PaiFlow-Agent-Id",Long.toString(result.agentId()));
        return LegacyResult.success(result.fields().toJavaList(LegacyWorkflowInputTypeDto.class));
    }
    @PostMapping("/workflow/publish")
    public LegacyResult<JSONObject> publishWorkflow(@RequestBody JSONObject body,@RequestHeader(value="space-id",required=false) String space) { if(publications==null)throw new com.ruoyi.common.exception.ServiceException("正式API渠道适配未装配",503);return LegacyResult.success(publications.publish(space,body)); }
    @PostMapping("/workflow/updateSynchronize")
    @Log(title="PaiFlow工作流元数据同步",businessType=BusinessType.UPDATE,isSaveRequestData=false,isSaveResponseData=false)
    public LegacyResult<Long> synchronize(@RequestHeader(value="space-id",required=false) String space,@RequestBody JSONObject body) { return LegacyResult.success(agents.legacySynchronize(space,body)); }
}
