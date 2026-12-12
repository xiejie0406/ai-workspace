package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原工作流广场复用已公开固定版本目录；旧admin uid不作为公开权限。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class WorkflowSquareService {
 private final CatalogMapper mapper;private final CatalogService catalog;private final WorkflowMapper versions;private final WorkflowService workflows;private final ConfigInfoService config;private final ResourceAccessService access;
 public WorkflowSquareService(CatalogMapper mapper,CatalogService catalog,WorkflowMapper versions,WorkflowService workflows,ConfigInfoService config,ResourceAccessService access){this.mapper=mapper;this.catalog=catalog;this.versions=versions;this.workflows=workflows;this.config=config;this.access=access;}
 public JSONObject page(int page,int size,String search,Integer flag,Long tag){
  long actor=access.requirePermission("paiflow:workflow:query");access.requirePermission("paiflow:agent:query");if(page<1||size<1||size>200||(long)(page-1)*size>Integer.MAX_VALUE||search!=null&&search.length()>200||flag!=null&&(flag<0||flag>2))throw error("工作流广场分页或筛选无效",400);
  String label=null;if(tag!=null){if(tag<1)throw error("工作流标签无效",400);for(var value:config.list("TAG","FLOW_TAGS"))if(tag.equals(value.id()))label=value.name();if(label==null)throw error("工作流标签不存在",400);}
  var source=mapper.list(actor,List.of(),search,false,0,1001);if(source.size()>1000)throw error("工作流公开目录超过读取预算",413);var all=new ArrayList<JSONObject>();
  for(var row:source){if(!"PUBLIC".equals(row.getVisibility())||!Integer.valueOf(3).equals(row.getVersion())||Integer.valueOf(2).equals(flag)&&!Objects.equals(row.getOwnerUserId(),actor))continue;var tags=JSON.parseArray(row.getTagsJson());if(label!=null&&!tags.contains(label))continue;
   var fixed=versions.version(row.getWorkflowVersionId());if(fixed==null||fixed.getDebugMode()!=null||!Objects.equals(fixed.getSpaceId(),row.getSpaceId())||!Objects.equals(fixed.getOwnerUserId(),row.getOwnerUserId()))throw error("公开工作流固定版本归属不一致",409);
   all.add(JSONObject.of("id",row.getId(),"catalogId",row.getId(),"name",row.getName(),"description",row.getDescription(),"avatarIcon",row.getAvatar(),"avatar",row.getAvatar(),"address","","flowId",fixed.getFlowId(),"version",fixed.getVersionNum(),"isPublic",true,"status",1,"tags",tags,"allowCopy",Boolean.TRUE.equals(row.getAllowCopy()),"resourceAuthorizationStatus","requires_target_resource_binding"));
  }
  long start=(long)(page-1)*size;var selected=start>=all.size()?List.of():all.subList((int)start,(int)Math.min(start+size,all.size()));if(access.requirePermission("paiflow:workflow:query")!=actor)throw error("工作流广场主体已变化",403);
  return JSONObject.of("pageData",selected,"totalCount",all.size(),"page",page,"pageSize",size,"totalPages",(all.size()+size-1)/size);
 }
 @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
 public JSONObject copy(String header,JSONObject body){if(body==null)throw error("公开工作流复制请求不能为空",400);RunJsonBoundary.check(body,16384);long id=RpaResourceService.positive(body.get("id"));String name=body.getString("name");if(body.get("spaceId")!=null){Long explicit=DefaultPersonalSpaceService.parse(String.valueOf(body.get("spaceId"))),selected=DefaultPersonalSpaceService.parse(header);if(!Objects.equals(explicit,selected))throw error("目标空间标识不一致",400);}
  var copied=catalog.copy(id,header,name);Long workflow=copied.getLong("workflowId");if(workflow==null)workflow=copied.getLong("maasId");if(workflow==null)throw error("公开复制没有创建实际工作流",500);var result=workflows.detail(workflow,null);result.put("sourceCatalogId",id);result.put("agentId",copied.get("botId"));result.put("resourceAuthorizationStatus","requires_target_resource_binding");return result;
 }
}
