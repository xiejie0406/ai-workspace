package com.ruoyi.paiflow.service;
import com.ruoyi.paiflow.domain.RunRecord;
/** 可选子运行生命周期；只有043及对应开关启用才读取父子关系。 */
public interface RunChildControl {
 void lockAncestors(String runId);
 boolean parentsActive(RunRecord child);
 void stopDescendants(RunRecord parent);
 void requireStoppedChildren(RunRecord parent);
}
