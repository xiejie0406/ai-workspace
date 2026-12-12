package com.ruoyi.quartz.task;

import com.ruoyi.paiflow.service.RunLeaseService;
import com.ruoyi.paiflow.service.CheckpointService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** 沿用若依Quartz任务扩展包与白名单；不新增定时器、不自动创建或启用sys_job。 */
@Component("paiflowRunTask")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class PaiflowRunTask {
    private org.springframework.beans.factory.ObjectProvider<com.ruoyi.paiflow.service.RunEffectControl> effects;
    @org.springframework.beans.factory.annotation.Autowired public void useEffects(org.springframework.beans.factory.ObjectProvider<com.ruoyi.paiflow.service.RunEffectControl> value){effects=value;}
    private final RunLeaseService runs;private final CheckpointService checkpoints;
    public PaiflowRunTask(RunLeaseService runs,CheckpointService checkpoints) { this.runs=runs;this.checkpoints=checkpoints; }
    public void reconcile() { runs.reconcileExpiredRuns();checkpoints.reconcileEnded();if(effects!=null){var failures=new java.util.ArrayList<String>();effects.orderedStream().forEach(effect->{try{effect.reconcilePending();}catch(RuntimeException retained){failures.add(effect.getClass().getSimpleName());}});if(!failures.isEmpty())throw new IllegalStateException("PaiFlow执行维护未完成："+String.join(",",failures));} }
}
