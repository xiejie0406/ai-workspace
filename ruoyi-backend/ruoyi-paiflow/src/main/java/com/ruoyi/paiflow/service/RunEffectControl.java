package com.ruoyi.paiflow.service;
import com.ruoyi.paiflow.domain.RunRecord;
/** 持Run锁/事务时只标停止意向及核账本；真实外部取消由操作端口在事务外执行。 */
public interface RunEffectControl {
    void requestStopForRun(RunRecord run);
    void requireStoppedForRun(RunRecord run);
    default void reconcilePending() {}
}
