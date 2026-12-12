package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;import java.util.*;import org.springframework.beans.factory.ObjectProvider;import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;
/** 原市场下线和原Repo状态TODO的准确适配，不能扩大为API下线或把启停当渠道发布。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyResourceStatusService {
 private final PublicationManagementService publications;private final AgentService agents;private final CatalogService catalog;private final ObjectProvider<KnowledgeResourceService> knowledge;
 public LegacyResourceStatusService(PublicationManagementService publications,AgentService agents,CatalogService catalog,ObjectProvider<KnowledgeResourceService> knowledge){this.publications=publications;this.agents=agents;this.catalog=catalog;this.knowledge=knowledge;}
 @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
 public boolean takeOff(String header,JSONObject request){if(request==null)throw error("下线请求不能为空",400);long bot=AgentKnowledgeBindingService.id(request.get("botId"));Object reason=request.get("reason");if(reason!=null&&(!(reason instanceof String text)||text.length()>100))throw error("下线理由最多100字",400);agents.legacyDetail(bot,header);var agent=agents.detail(bot,null);var listed=catalog.publicationsForAgent(bot,agent.getLongValue("spaceId"));publications.execute(bot,header,JSONObject.of("publishType","MARKET","action","OFFLINE","publishData",new JSONObject()));for(var item:listed)catalog.favorite(item.getId(),false);return true;}
 public void repoStatus(String header,JSONObject request){if(request==null)throw error("知识库状态请求不能为空",400);long id=AgentKnowledgeBindingService.id(request.get("id"));Object raw=request.get("operType");if(!(raw instanceof Integer type)||!Set.of(2,3,4).contains(type))throw error("原知识库状态操作仅支持2/3/4",400);var service=knowledge.getIfAvailable();if(service==null)throw error("正式知识库管理服务未装配",503);var selected=service.selection(header,null,true);service.repo(selected,id,true);throw error("原Repo发布/下线/删除状态接口在参考源码中尚未实现；不能把中心启停或提交当作原渠道成功",503);}
}
