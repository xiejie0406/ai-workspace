package com.ruoyi.paiflow.controller;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.paiflow.service.KnowledgeResourceService;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
/** 标准若依知识资源入口，原React入口使用同一Service。 */
@RestController @RequestMapping("/paiflow/knowledge")
@ConditionalOnProperty(prefix="paiflow",name={"enabled","knowledge.enabled"},havingValue="true")
public class KnowledgeController {
 private final KnowledgeResourceService k;public KnowledgeController(KnowledgeResourceService k){this.k=k;}
 @GetMapping("/repositories") public AjaxResult list(@RequestHeader(value="space-id",required=false)String s,@RequestParam Map<String,String> q){var b=new JSONObject(q);return AjaxResult.success(k.repos(k.selection(s,b.get("spaceId"),false),b));}
 @PostMapping("/repositories") public AjaxResult create(@RequestHeader(value="space-id",required=false)String s,@RequestBody JSONObject b){return AjaxResult.success(k.createRepo(k.selection(s,b.get("spaceId"),true),b));}
 @GetMapping("/repositories/{id}") public AjaxResult detail(@RequestHeader(value="space-id",required=false)String s,@PathVariable long id){return AjaxResult.success(k.detail(k.selection(s,null,false),id));}
 @PutMapping("/repositories/{id}") public AjaxResult update(@RequestHeader(value="space-id",required=false)String s,@PathVariable long id,@RequestBody JSONObject b){b.put("id",id);return AjaxResult.success(k.updateRepo(k.selection(s,b.get("spaceId"),true),b));}
 @DeleteMapping("/repositories/{id}") public AjaxResult delete(@RequestHeader(value="space-id",required=false)String s,@PathVariable long id){k.deleteRepo(k.selection(s,null,true),id);return AjaxResult.success();}
}
