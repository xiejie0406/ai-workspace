package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.*;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

/** 两种原知识资源的正式关系；个人文档ID与Repo ID永不互相代用。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class AgentKnowledgeBindingService {
 private PlatformExecutionIdentity platform;
 @org.springframework.beans.factory.annotation.Autowired public void useExecutionIdentity(PlatformExecutionIdentity value){platform=value;}
 public static final String DATASET="DATASET_INFO",REPO="REPO";
 private final DatasetInfoMapper mapper;private final AgentMapper agents;private final KnowledgeMapper repositories;private final ResourceAccessService access;private final IdentityMappingService identities;private final ObjectProvider<KnowledgeResourceService> knowledge;
 public AgentKnowledgeBindingService(DatasetInfoMapper mapper,AgentMapper agents,KnowledgeMapper repositories,ResourceAccessService access,IdentityMappingService identities,ObjectProvider<KnowledgeResourceService> knowledge){this.mapper=mapper;this.agents=agents;this.repositories=repositories;this.access=access;this.identities=identities;this.knowledge=knowledge;}
 /** 调用者已按Space→Agent锁定；同一事务内重建关系，不把浏览器数组作为运行时真相。 */
 @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
 public void replace(AgentRecord agent,JSONObject body,String permission){
  if(!body.containsKey("datasetList")&&!body.containsKey("maasDatasetList"))return;
  var prior=mapper.bindings(agent.getId());var replacement=new ArrayList<Map<String,Object>>();
  for(String kind:List.of(DATASET,REPO)){
   String field=DATASET.equals(kind)?"datasetList":"maasDatasetList";
   if(!body.containsKey(field)){for(var binding:prior)if(kind.equals(binding.get("sourceKind"))){resolve(agent,kind,id(binding.get("resourceId")),idZero(binding.get("resourceRevision")),true);replacement.add(new LinkedHashMap<>(binding));}continue;}
   Object supplied=body.get(field);if(supplied!=null&&!(supplied instanceof List<?>))throw fail(field+"必须为数组",400);
   List<?> requested=supplied==null?List.of():(List<?>)supplied;if(requested.size()>100)throw fail("每类知识最多绑定100项",413);Set<Long> seen=new HashSet<>();
   for(Object item:requested){Long revision=null;long resource;if(item instanceof Map<?,?> value){resource=id(value.get("id"));if(value.get("revision")!=null)revision=idZero(value.get("revision"));}else resource=id(item);if(!seen.add(resource))throw fail("知识绑定不能重复",400);replacement.add(resolve(agent,kind,resource,revision,true));}
  }
  mapper.clearBindings(agent.getId());int order=0;for(var binding:replacement){binding.put("agentId",agent.getId());binding.put("bindingOrder",order++);if(mapper.bind(binding)!=1)throw fail("智能体知识绑定保存失败",500);}
  access.requireSpace(agent.getSpaceId(),permission,3,false);
 }
 @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
 public void copy(AgentRecord source,AgentRecord target){var body=new JSONObject();for(String kind:List.of(DATASET,REPO)){var items=new JSONArray();for(var binding:mapper.bindings(source.getId()))if(kind.equals(binding.get("sourceKind")))items.add(JSONObject.of("id",binding.get("resourceId"),"revision",binding.get("resourceRevision")));body.put(DATASET.equals(kind)?"datasetList":"maasDatasetList",items);}replace(target,body,"paiflow:agent:create");}
 public JSONObject view(AgentRecord agent){
  var datasets=new JSONArray();var repos=new JSONArray();boolean available=true;
  for(var binding:mapper.bindings(agent.getId())){
   String kind=(String)binding.get("sourceKind");long revision=idZero(binding.get("resourceRevision"));var item=JSONObject.of("id",binding.get("resourceId"),"type",DATASET.equals(kind)?0:1,"revision",revision,"sourceKind",kind);
   try{var resource=resolve(agent,kind,id(binding.get("resourceId")),null,false);boolean current=Objects.equals(resource.get("resourceRevision"),revision);item.put("name",resource.get("name"));item.put("currentRevision",resource.get("resourceRevision"));item.put("bindingStatus",current?"bound":"stale");if(!current)available=false;if(DATASET.equals(kind)){item.put("status",2);item.put("fileNum",resource.get("fileNum"));item.put("description",resource.get("description"));item.put("uid",IdentityMappingService.legacyUid((Long)resource.get("ownerUserId")));item.put("createTime",resource.get("createTime"));item.put("updateTime",resource.get("updateTime"));}}
   catch(ServiceException unavailable){if(unavailable.getCode()==null||!Set.of(403,404,409,503).contains(unavailable.getCode()))throw unavailable;item.put("bindingStatus","unavailable");available=false;}
   if(DATASET.equals(kind))datasets.add(item);else if(REPO.equals(kind))repos.add(item);else throw fail("知识来源类型无效",409);
  }
  return JSONObject.of("datasetList",datasets,"maasDatasetList",repos,"supportDocument",datasets.isEmpty()&&repos.isEmpty()?0:1,"resourceBindingStatus",datasets.isEmpty()&&repos.isEmpty()?"unconfigured":available?"bound":"unavailable");
 }
 /** 给后续Agent编译器冻结用：只返回当前鉴权且仍符合已绑定revision的准确资源，不触发检索。 */
 public JSONObject fixedResources(long agentId,long space){access.requireSpace(space,"paiflow:agent:query",3,false);var agent=agents.find(agentId);if(agent==null||agent.getDeleted()!=0||!Objects.equals(agent.getSpaceId(),space))throw fail("智能体不存在或不可访问",404);var resources=new JSONArray();for(var binding:mapper.bindings(agentId))resources.add(resolve(agent,(String)binding.get("sourceKind"),id(binding.get("resourceId")),idZero(binding.get("resourceRevision")),false));access.requireSpace(space,"paiflow:agent:query",3,false);return JSONObject.of("agentId",agentId,"agentRevision",agent.getRevision(),"resources",resources);}
 private Map<String,Object> resolve(AgentRecord agent,String kind,long id,Long expected,boolean lock){
  var result=new LinkedHashMap<String,Object>();result.put("sourceKind",kind);result.put("resourceId",id);result.put("spaceId",agent.getSpaceId());
  if(DATASET.equals(kind)){
   var space=access.requireSpace(agent.getSpaceId(),KnowledgeResourceService.QUERY,3,lock);long actor=identities.current().getUserId();if(!space.isDefaultPersonal()||!Objects.equals(space.getOwnerUserId(),actor)||!Objects.equals(agent.getOwnerUserId(),actor))throw fail("个人文档仅可绑定当前用户默认个人空间智能体",403);
   var dataset=lock?mapper.lock(id):mapper.find(id);if(dataset==null||!Objects.equals(dataset.getOwnerUserId(),actor)||!Objects.equals(dataset.getSpaceId(),agent.getSpaceId())||!Objects.equals(dataset.getStatus(),2))throw fail("个人文档不存在、未处理完成或不属于当前用户",404);
   if(expected!=null&&!expected.equals(dataset.getRevision()))throw fail("个人文档版本已变化，请重新选择",409);result.put("resourceRevision",dataset.getRevision());result.put("ownerUserId",dataset.getOwnerUserId());result.put("datasetIndexSnapshot",dataset.getLegacyIndex());result.put("name",dataset.getName());result.put("fileNum",dataset.getFileNum());result.put("description",dataset.getDescription());result.put("createTime",dataset.getCreateTime());result.put("updateTime",dataset.getUpdateTime());result.put("legacyIndex",dataset.getLegacyIndex());result.put("sourceInstance",dataset.getSourceInstance());result.put("legacyId",dataset.getLegacyId());result.put("executionPort","original-personal-dataset");
  }else if(REPO.equals(kind)){
   var service=knowledge.getIfAvailable();if(service==null)throw fail("正式Repo知识服务未装配",503);var selection=service.selection(Long.toString(agent.getSpaceId()),null,false);var repo=service.repo(selection,id,false);if(lock&&Objects.equals(repo.getSpaceId(),agent.getSpaceId())){var locked=repositories.lockRepo(id);if(locked==null||!Objects.equals(locked.getSpaceId(),repo.getSpaceId())||locked.getDeleted()!=0)throw fail("知识库归属已变化",409);repo=locked;service.repo(selection,id,false);}if(!Objects.equals(agent.getOwnerUserId(),identities.current().getUserId())){if(platform==null)throw fail("Agent实际owner资源授权端口未装配",503);platform.asUser(agent.getOwnerUserId(),()->{var ownSelection=service.selection(Long.toString(agent.getSpaceId()),null,false);service.repo(ownSelection,id,false);return null;});}var authority=service.readAuthority(selection,id);if(authority!=null){result.put("sourceSpaceId",repo.getSpaceId());result.put("resourceAuthority",authority);}if(!Objects.equals(repo.getEnabled(),1))throw fail("知识库已停用",409);if(expected!=null&&!expected.equals(repo.getRevision()))throw fail("知识库版本已变化，请重新选择",409);result.put("resourceRevision",repo.getRevision());result.put("ownerUserId",repo.getOwnerUserId());result.put("datasetIndexSnapshot","");result.put("name",repo.getName());result.put("executionPort","managed-knowledge-repo");
  }else throw fail("知识来源类型无效",409);
  return result;
 }
 static long id(Object value){long n=idZero(value);if(n==0)throw fail("知识ID须为正整数",400);return n;}
 static long idZero(Object value){if(value==null||!value.toString().matches("[0-9]{1,19}"))throw fail("知识ID或版本无效",400);try{return Long.parseLong(value.toString());}catch(NumberFormatException e){throw fail("知识ID或版本无效",400);}}
 static ServiceException fail(String message,int code){return new ServiceException(message,code);}
}
