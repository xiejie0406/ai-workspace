package com.ruoyi.paiflow.service;

import java.util.HashMap;
import java.util.List;
import java.util.Set;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 只接受中心操作账本投影；调用方须先验证真实Run、lease、节点、轮次及绑定。 */
public final class NodeAttemptLedger {
    private NodeAttemptLedger() {}
    public record Fact(int ordinal,String operationId,String state,boolean stopped,String proofId,boolean firstToken,String failureKind) {
        public Fact(int ordinal,String operationId,String state,boolean stopped,String proofId,boolean firstToken){this(ordinal,operationId,state,stopped,proofId,firstToken,null);}
    }
    public static boolean controlFailure(String kind){return kind!=null&&!Set.of("provider","transport","deadline","child_run").contains(kind);}
    public static void requireNext(NodeRetryPolicy.Config config,int ordinal,List<Fact> facts) {
        if(ordinal<0||ordinal>config.maxRetries()||(ordinal>0&&!config.enabled()))throw error("固定节点未授权此重试次数",403);
        var indexed=new HashMap<Integer,Fact>();
        for(var fact:facts){
            if(fact.ordinal()<0||fact.operationId()==null||fact.operationId().isBlank()||indexed.putIfAbsent(fact.ordinal(),fact)!=null)throw error("节点尝试账本不唯一",409);
            if(fact.ordinal()>ordinal)throw error("节点尝试账本已进入后续次数",409);
        }
        for(int prior=0;prior<ordinal;prior++){
            var fact=indexed.get(prior);
            if(fact==null||controlFailure(fact.failureKind())||!Set.of("FAILED","CANCELLED").contains(fact.state())||!fact.stopped()||fact.proofId()==null||fact.proofId().isBlank())throw error("前次节点执行尚无准确失败和停止证据",409);
            if(config.streaming()&&fact.firstToken())throw error("流式节点已输出首帧，原执行器不允许重试或失败替代",409);
        }
    }
    public static Fact finalFailure(NodeRetryPolicy.Config config,List<Fact> facts) {
        if(!config.enabled()||facts.isEmpty())throw error("固定节点未授权失败替代",403);
        int last=facts.stream().mapToInt(Fact::ordinal).max().orElseThrow();requireNext(config,last,facts);
        var finalFact=facts.stream().filter(f->f.ordinal()==last).findFirst().orElseThrow();
        if(last!=config.maxRetries()||controlFailure(finalFact.failureKind())||!Set.of("FAILED","CANCELLED").contains(finalFact.state())||!finalFact.stopped()||finalFact.proofId()==null||finalFact.proofId().isBlank()||(config.streaming()&&finalFact.firstToken()))throw error("节点未达到可替代的最终已停止失败",409);
        if(config.errorStrategy()!=1&&config.errorStrategy()!=2)throw error("固定节点失败策略要求中断",409);
        return finalFact;
    }
}
