package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSON;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.ApplicationRecord;
import com.ruoyi.paiflow.domain.PublicationPreparationRecord;
import com.ruoyi.paiflow.mapper.RunMapper;
import java.util.Objects;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
/** API和广场共用当前资源预检，不把历史调试通过当成当前资源仍可用。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class PublicationReadinessService {
    private final RunService runs;private final RunMapper records;
    private PublicationInvalidationGuard invalidations;
    @org.springframework.beans.factory.annotation.Autowired public void useInvalidations(PublicationInvalidationGuard invalidations){this.invalidations=invalidations;}
    public PublicationReadinessService(RunService runs,RunMapper records){this.runs=runs;this.records=records;}
    public void verify(PublicationPreparationRecord prepared,ApplicationRecord app){
        if(invalidations!=null)invalidations.requireCurrent(prepared);
        var debug=records.find(prepared.getDebugRunId());
        if(debug==null || !"COMPLETED".equals(debug.getState()) || !Objects.equals(debug.getOwnerUserId(),prepared.getOwnerUserId()) || !Objects.equals(debug.getSpaceId(),app.getSpaceId()))throw new ServiceException("发布调试来源已失效",409);
        var assignment=JSON.parseObject(debug.getAssignmentJson());var input=assignment==null?null:assignment.getJSONObject("input");
        if(input==null)throw new ServiceException("发布缺少已证明的调试输入",409);
        runs.preflightPublication(app.getWorkflowVersionId(),app.getEngineProfile(),input);
        if(invalidations!=null)invalidations.requireCurrent(prepared);
    }
}
