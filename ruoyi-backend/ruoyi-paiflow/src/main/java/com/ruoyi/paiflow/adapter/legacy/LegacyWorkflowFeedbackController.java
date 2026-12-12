package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.WorkflowFeedbackService;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/paiflow/legacy/workflow")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWorkflowFeedbackController {
    private final WorkflowFeedbackService feedback;
    public LegacyWorkflowFeedbackController(WorkflowFeedbackService feedback){this.feedback=feedback;}
    @PostMapping("/feedback")public LegacyResult<Void> create(@RequestHeader(value="space-id",required=false)String space,@RequestBody JSONObject body){feedback.create(space,body);return LegacyResult.success(null);}
    @GetMapping("/feedback-list")public LegacyResult<List<JSONObject>> list(@RequestHeader(value="space-id",required=false)String space,@RequestParam String flowId){return LegacyResult.success(feedback.list(space,flowId));}
}
