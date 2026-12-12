package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;import com.ruoyi.paiflow.service.*;import org.springframework.web.bind.annotation.*;import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;import static com.ruoyi.paiflow.service.ModelOperationJson.error;
/** 来源仅有CustomV2VCNDTO/CustomVCNMapper的只读声线引用；上游没有updateCustomVCN实现。
 * 不接收浏览器uid或地址建立正式声线，不编造声线创建、安装或更新成功。
 */
@RestController @RequestMapping("/paiflow/legacy/customVCN") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyExternalVoiceReferenceController {
 private final DefaultPersonalSpaceService defaults;private final ResourceAccessService access;public LegacyExternalVoiceReferenceController(DefaultPersonalSpaceService defaults,ResourceAccessService access){this.defaults=defaults;this.access=access;}
 @PostMapping("/updateCustomVCN")public LegacyResult<JSONObject> update(@RequestHeader(value="space-id",required=false)String header,@RequestBody JSONObject body){RunJsonBoundary.check(body,16384);var selected=defaults.select(header,null,"paiflow:agent:edit");Long space=defaults.existing(selected,"paiflow:agent:edit");if(space==null)throw error("声线引用空间不存在",404);access.requireSpace(space,"paiflow:agent:edit",2,false);throw error("原参考源码仅提供CustomVCNMapper只读引用，未提供声线更新Provider契约；受控声线更新端口尚未配置",503);}
}
