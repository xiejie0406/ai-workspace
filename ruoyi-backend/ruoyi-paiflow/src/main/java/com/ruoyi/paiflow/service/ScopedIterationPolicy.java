package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import java.util.Set;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** V4嵌套图结构检查。每个实际batch大小和展开总数由租约内的真实进入事件另行核对。 */
public final class ScopedIterationPolicy {
 private ScopedIterationPolicy() {}
 public static boolean contains(JSONObject graph) {
  return graph!=null&&graph.getJSONArray("nodes")!=null&&graph.getJSONArray("nodes").stream().anyMatch(raw->raw instanceof JSONObject node&&"iteration".equals(ModelNodeSemantics.type(node)));
 }
 public static void validate(JSONObject graph) {IterationExecutionScopes.inspect(graph);}
 public static void requireRuntime(JSONObject graph) {
  validate(graph);
  Set<String> active=Set.of("node-start","node-end","iteration","iteration-node-start","iteration-node-end","if-else","text-joiner","message","spark-llm","extractor-parameter","decision-making","rpa","agent","knowledge-pro-base","plugin");
  for(Object raw:graph.getJSONArray("nodes"))if(!active.contains(ModelNodeSemantics.type((JSONObject)raw)))throw error("此迭代节点的逐实例执行账本尚未接通",503);
 }
 public static void requireEventShape(JSONObject graph,String nodeId,String iterationId) {IterationExecutionScopes.inspect(graph).instances(nodeId,iterationId);}
}
