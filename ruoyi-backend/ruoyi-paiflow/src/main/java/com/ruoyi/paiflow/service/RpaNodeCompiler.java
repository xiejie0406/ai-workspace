package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import java.util.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;
final class RpaNodeCompiler {
 interface Resolver{RpaRuntimeCatalog.Fixed bind(JSONObject params);}
 static Set<String> transform(JSONObject graph,JSONObject resources,Resolver resolver,JSONObject stored,boolean javaEngine){var used=new HashSet<String>();for(Object raw:graph.getJSONArray("nodes")){var node=(JSONObject)raw;if(!"rpa".equals(ModelNodeSemantics.type(node)))continue;if(javaEngine)throw error("原Java执行器没有RPA节点",503);var p=node.getJSONObject("data").getJSONObject("nodeParam");if(p==null)throw error("RPA节点配置缺失",422);long assistant=RpaRuntimeCatalog.id(p);String project=RpaRuntimeCatalog.text(p.get("projectId"),128),position=RpaRuntimeCatalog.position(p);String resource=null;JSONObject descriptor=null;
  if(stored==null){if(resolver==null)throw error("RPA固定资源目录尚未装配",503);var fixed=resolver.bind(p);resource=fixed.resourceId();descriptor=fixed.descriptor();}else for(var entry:stored.entrySet())if(entry.getValue() instanceof JSONObject d&&"rpa".equals(d.get("kind"))&&Long.toString(assistant).equals(d.get("assistantId"))&&project.equals(d.get("projectId"))&&position.equals(d.get("execPosition"))&&ToolSchema.same(p.get("version"),d.get("projectVersion"))){if(resource!=null)throw error("RPA固定项目绑定不唯一",409);resource=entry.getKey();descriptor=d;}
  if(resource==null||descriptor==null||!"rpa".equals(descriptor.get("kind"))||!"original-rpa".equals(descriptor.get("provider"))||!Boolean.TRUE.equals(descriptor.get("enabled"))||!Boolean.TRUE.equals(descriptor.get("stopSupported")))throw error("RPA固定项目绑定缺失或无停止端口",409);if(p.get("rpaResourceId")!=null&&!resource.equals(p.get("rpaResourceId")))throw error("客户端不能更改RPA固定资源引用",409);RpaRuntimeCatalog.validateFields(node,descriptor);p.put("header",new JSONObject());p.put("rpaResourceId",resource);resources.put(resource,JSON.parseObject(descriptor.toJSONString(JSONWriter.Feature.WriteMapNullValue)));used.add(resource);
 }return used;}
}
