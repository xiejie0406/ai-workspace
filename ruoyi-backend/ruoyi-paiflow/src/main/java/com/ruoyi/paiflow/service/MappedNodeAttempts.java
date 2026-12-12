package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import java.util.*;
import java.util.function.Predicate;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 已核归属的Map操作行共用尝试投影；真实节点和容器轮次一直保留在绑定中。 */
public final class MappedNodeAttempts {
    private MappedNodeAttempts() {}
    public static JSONObject binding(Map<String,Object> row){var binding=JSON.parseObject((String)row.get("bindingJson"));IterationOperationScope.requireLedger(row,binding);return binding;}
    public static boolean matches(Map<String,Object> row,String node,String iteration){var b=binding(row);return Objects.equals(node,b.get("nodeId"))&&Objects.equals(iteration,b.get("iterationId"));}
    public static int ordinal(Map<String,Object> row){return NodeRetryPolicy.ordinal(binding(row).get("nodeAttempt"));}
    public static List<NodeAttemptLedger.Fact> facts(List<Map<String,Object>> rows,Predicate<Map<String,Object>> firstToken){
        var result=new ArrayList<NodeAttemptLedger.Fact>();for(var row:rows){Object stopped=row.get("stopConfirmed");result.add(new NodeAttemptLedger.Fact(ordinal(row),(String)row.get("id"),(String)row.get("state"),stopped instanceof Number n&&n.intValue()==1,(String)row.get("stopProofId"),firstToken.test(row),(String)row.get("failureKind")));}return result;
    }
    public static Map<String,Object> latest(NodeRetryPolicy.Config config,List<Map<String,Object>> rows,Predicate<Map<String,Object>> firstToken){
        if(rows.isEmpty())throw error("固定节点没有真实执行账本",403);
        int last=rows.stream().mapToInt(MappedNodeAttempts::ordinal).max().orElseThrow();NodeAttemptLedger.requireNext(config,last,facts(rows,firstToken));
        return rows.stream().filter(row->ordinal(row)==last).findFirst().orElseThrow();
    }
}
