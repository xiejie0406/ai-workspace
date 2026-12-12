package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.paiflow.service.WorkflowTemplateService;
import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
/** 原模板三入口；元数据无默认种子，复制只使用已受权当前Catalog固定版本。 */
@RestController @RequestMapping("/paiflow/legacy/workflow/bot")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyWorkflowTemplateController {
 private final WorkflowTemplateService templates;public LegacyWorkflowTemplateController(WorkflowTemplateService templates){this.templates=templates;}
 @GetMapping("/templateGroup") public LegacyResult<List<JSONObject>> groups(){return LegacyResult.success(templates.groups());}
 @PostMapping("/templateList") public LegacyResult<List<JSONObject>> list(@RequestBody JSONObject body){return LegacyResult.success(templates.list(body));}
 @PostMapping("/createFromTemplate") @Log(title="PaiFlow从模板创建",businessType=BusinessType.INSERT,isSaveRequestData=false,isSaveResponseData=false)
 public LegacyResult<JSONObject> create(@RequestBody JSONObject body,@RequestHeader(value="space-id",required=false)String space,HttpServletResponse response){return LegacyBotController.result(templates.create(space,body),response);}
}
