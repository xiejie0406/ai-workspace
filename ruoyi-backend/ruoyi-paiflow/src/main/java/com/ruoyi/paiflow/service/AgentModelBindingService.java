package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.mapper.ModelMapper;
import java.util.Objects;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
/** 智能体绑定中心模型不可变版本；不导入浏览器提供的URL、密钥或外部App身份。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class AgentModelBindingService {
    private final ModelMapper models;private final ResourceAccessService access;
    public AgentModelBindingService(ModelMapper models,ResourceAccessService access){this.models=models;this.access=access;}
    public JSONObject resolve(long space,long id){
        access.requireSpace(space,"paiflow:model:query",3,false);var row=models.find(id);
        if(row==null || !Objects.equals(row.getSpaceId(),space))throw new ServiceException("绑定模型不存在或不属于当前空间",404);
        if(!"VALIDATED".equals(row.getState()) || !Integer.valueOf(1).equals(row.getEnabled()) || row.getLatestVersionId()==null)throw new ServiceException("绑定模型尚未校验、未启用或缺少固定版本",409);
        var fixed=models.version(row.getLatestVersionId());
        if(fixed==null || !Objects.equals(fixed.getModelId(),id) || !Objects.equals(fixed.getSpaceId(),space) || !Objects.equals(fixed.getRevision(),row.getRevision()) || !Objects.equals(fixed.getCandidateHash(),row.getCandidateHash()))throw new ServiceException("绑定模型固定版本不一致",409);
        access.requireSpace(space,"paiflow:model:query",3,false);
        return JSONObject.of("modelId",id,"modelVersionId",fixed.getId(),"modelRevision",fixed.getRevision(),"modelBindingStatus","bound");
    }
}
