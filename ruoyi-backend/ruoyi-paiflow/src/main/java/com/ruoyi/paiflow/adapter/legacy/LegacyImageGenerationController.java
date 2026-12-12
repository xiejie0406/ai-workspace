package com.ruoyi.paiflow.adapter.legacy;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.service.ManagedImageGenerationService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
/** 保留原GET入口；调用编号绑定正式Run，GET重试不重复生成。 */
@RestController @RequestMapping("/paiflow/legacy") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyImageGenerationController {
 private com.ruoyi.paiflow.service.BotAssistTemplates templates;
 @org.springframework.beans.factory.annotation.Autowired public void useTemplates(com.ruoyi.paiflow.service.BotAssistTemplates templates){this.templates=templates;}
 private final ManagedImageGenerationService service;
 public LegacyImageGenerationController(ManagedImageGenerationService service){this.service=service;}
 @GetMapping("/image/gen")public LegacyResult<JSONObject> generate(@RequestHeader(value="space-id",required=false)String space,@RequestHeader("X-PaiFlow-Request-Key")String key,@RequestParam String content,HttpServletResponse response){response.setHeader("Cache-Control","no-store");return LegacyResult.success(service.generate(space,key,content));}
 @PostMapping("/bot/ai-avatar-gen")public LegacyResult<Object> avatar(@RequestHeader(value="space-id",required=false)String space,@RequestHeader("X-PaiFlow-Request-Key")String key,@RequestHeader(value="Accept-Language",defaultValue="en")String language,@RequestBody JSONObject body,HttpServletResponse response){response.setHeader("Cache-Control","no-store");if(templates==null)throw new com.ruoyi.common.exception.ServiceException("原头像模板端口未装配",503);var frozen=templates.freezeAvatar(JSONObject.of("name",body.get("name"),"botDesc",body.get("botDesc"),"language",language.toLowerCase(java.util.Locale.ROOT).startsWith("zh")?"zh":"en"));var result=service.generateAvatar(space,key,frozen,false);return LegacyResult.success("completed".equals(result.getString("phase"))?result.get("fileRef"):result);}

}
