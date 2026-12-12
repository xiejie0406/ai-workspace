package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 图片专用固定Tool应用准入，复用同一网络出口/托管密钥/调用账本，不授予浏览器目标。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ImageGenerationPolicy {
 private final ObjectProvider<ToolRuntimeCatalog> catalogs;
 public ImageGenerationPolicy(ObjectProvider<ToolRuntimeCatalog> catalogs){this.catalogs=catalogs;}
 JSONObject validate(WorkflowService.RuntimeSnapshot snapshot,long space,long owner,JSONObject input,String protocol,String app){
  var graph=snapshot.execution();var node=toolNode(graph);String resource=node.getJSONObject("data").getJSONObject("nodeParam").getString("toolResourceId");
  var descriptor=snapshot.resourceSnapshots().getJSONObject(resource);var catalog=catalogs.getIfAvailable();if(catalog==null)throw error("图片生成工具执行端口未配置",503);
  var fixed=catalog.resolvePinned(space,owner,resource,descriptor);var p=catalog.profile(fixed,owner);var config=fixed.configuration();
  Set<String> endpoints="console-tti".equals(protocol)?Set.of("https://spark-api.cn-huabei-1.xf-yun.com/v2.1/tti","https://spark-openapi.cn-huabei-1.xf-yun.com/v2.1/tti"):"aitools-kolors".equals(protocol)?Set.of("https://xingchen-api.cn-huabei-1.xf-yun.com/v2.1/tti"):Set.of();
  var hmac=config.getJSONObject("hmacConfiguration");var operation=ToolSchema.operations(config.getJSONObject("openApiSchema")).get(p.getOperationId());
  if(!endpoints.contains(p.getEndpoint())||!"POST".equals(operation.method())||!"read".equals(p.getEffectClass())||!"xfyun".equals(p.getSecretProvider())||!"image-generation".equals(p.getSecretCapability())||!"hmac".equals(p.getSecretAuthMode())||!"hmac".equals(ToolHttpAuthentication.mode(config))||hmac==null||hmac.getBooleanValue("is_digest")||!hmac.getBooleanValue("is_url_join")||!"api_key".equals(hmac.getString("authorization_input_part")))throw error("图片工具协议、固定出口或托管用途未匹配",403);
  String credentialVersion=catalog.credentialVersion(fixed,p);var material=ModelMessageSources.sourceObject(catalog.material(fixed,p,credentialVersion));if(!Objects.equals(app,material.get("appId")))throw error("图片请求App与托管签名用途不一致",409);
  var values=WorkflowInputSources.values(graph,node,input,new JSONArray());var expected="java".equals(snapshot.engineProfile())?JavaToolSemantics.expected(node,values,descriptor):ToolSchema.expected(node,values,descriptor);
  checkBody(expected,input.getJSONObject("imageRequest"));return node;
 }
 static JSONObject toolNode(JSONObject graph){
  var nodes=graph==null?null:graph.getJSONArray("nodes");if(nodes==null||nodes.size()!=3)throw error("图片辅助应用须仅含开始/工具/结束三个节点",422);JSONObject tool=null;var kinds=new HashSet<String>();
  for(Object raw:nodes){if(!(raw instanceof JSONObject node)||!(node.get("id") instanceof String id))throw error("图片应用固定节点无效",422);String kind=id.split("::",2)[0];if(!Set.of("node-start","plugin","node-end").contains(kind)||!kinds.add(kind))throw error("图片应用存在其他处理或副作用节点",403);if("plugin".equals(kind))tool=node;}
  if(tool==null)throw error("图片应用缺少唯一工具",422);return tool;
 }
 static void checkBody(JSONObject legacy,JSONObject body){
  if(body==null||legacy==null||legacy.getJSONObject("payload")==null)throw error("图片工具缺少固定正文",409);var message=legacy.getJSONObject("payload").getJSONObject("message");
  if(message==null||!message.containsKey("body"))throw error("图片工具未传递原图片正文",409);
  for(String part:List.of("query","path"))if(message.containsKey(part)&&!ToolSchema.decode(message.get(part)).isEmpty())throw error("图片工具不得改写固定请求路径或查询参数",403);
  if(!ToolSchema.same(ToolSchema.decode(message.get("body")),body))throw error("图片工具正文偏离本次中心生成的原协议请求",409);
 }
}
