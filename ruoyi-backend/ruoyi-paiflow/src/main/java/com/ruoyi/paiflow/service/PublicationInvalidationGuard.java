package com.ruoyi.paiflow.service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.PublicationPreparationRecord;
import com.ruoyi.paiflow.mapper.WorkflowPublicationMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
/** 发布读取仍可看正式固定版；本guard只拦旧准备的再次激活。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class PublicationInvalidationGuard {
    private final WorkflowPublicationMapper mapper;
    private org.mybatis.spring.SqlSessionTemplate session;
    @org.springframework.beans.factory.annotation.Autowired public void useSession(org.mybatis.spring.SqlSessionTemplate session){this.session=session;}
    public PublicationInvalidationGuard(WorkflowPublicationMapper mapper){this.mapper=mapper;}
    public void requireCurrent(PublicationPreparationRecord prepared){if(session!=null)session.clearCache();if(mapper.invalidated(prepared.getOwnerUserId(),prepared.getId())>0)throw new ServiceException("草稿已变更，请完成新的调试和发布准备",409);}
}
