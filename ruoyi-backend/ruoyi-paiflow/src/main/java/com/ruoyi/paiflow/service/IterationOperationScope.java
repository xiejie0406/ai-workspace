package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSONObject;
import java.util.Objects;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 唯一账本复用的内部节点地址；授权仍须校核固定图、实际输入与已接受的进入事件。 */
public final class IterationOperationScope {
 private IterationOperationScope() {}
 public static String read(Object value) {
  if(value==null)return null;
  if(!(value instanceof String iteration)||iteration.isBlank()||iteration.length()>2048)throw error("执行实例轮次无效",403);
  return iteration;
 }
 public static String ledgerNodeId(String nodeId,String iterationId) {
  if(nodeId==null||nodeId.isBlank()||nodeId.length()>255)throw error("执行实例缺少真实节点",403);
  if(iterationId==null)return nodeId;
  if(iterationId.isBlank()||iterationId.length()>2048)throw error("执行实例轮次无效",403);
  return "iteration-instance:"+RunJsonBoundary.hashFull(JSONObject.of("nodeId",nodeId,"iterationId",iterationId));
 }
 public static String ledgerNodeId(String nodeId,String iterationId,int nodeAttempt) {
  String first=ledgerNodeId(nodeId,iterationId);
  if(nodeAttempt<0)throw error("执行实例尝试序号无效",403);
  return nodeAttempt==0?first:"node-attempt:"+RunJsonBoundary.hashFull(JSONObject.of("nodeId",nodeId,"iterationId",iterationId,"nodeAttempt",nodeAttempt));
 }
 public static void requireBinding(String storedNodeId,JSONObject binding,String nodeId,String iterationId) {
  if(binding==null||!Objects.equals(nodeId,binding.get("nodeId"))||!Objects.equals(iterationId,binding.get("iterationId"))
    ||!Objects.equals(storedNodeId,ledgerNodeId(nodeId,iterationId,NodeRetryPolicy.ordinal(binding.get("nodeAttempt")))))throw error("执行账本不属于同一固定节点轮次",403);
 }
 public static void requireLedger(java.util.Map<String,Object> row,JSONObject binding) {
  if(row==null)throw error("执行实例账本不存在",403);
  if(row.get("runId")==null)return;
  if(binding==null||!(binding.get("nodeId") instanceof String node))throw error("执行实例账本缺少真实节点",403);
  requireBinding((String)row.get("nodeId"),binding,node,read(binding.get("iterationId")));
 }
}
