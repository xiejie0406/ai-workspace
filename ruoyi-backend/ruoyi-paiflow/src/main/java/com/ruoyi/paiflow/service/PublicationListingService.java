package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.mapper.*;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
/** 发布管理页的分页过滤来自当前有效渠道；不把草稿/准备计为上线。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class PublicationListingService {
    private final AgentMapper agents;private final AgentPublicationMapper publications;private final DefaultPersonalSpaceService personal;private final ResourceAccessService access;private final AgentService agentViews;
    public PublicationListingService(AgentMapper agents,AgentPublicationMapper publications,DefaultPersonalSpaceService personal,ResourceAccessService access,AgentService agentViews){this.agents=agents;this.publications=publications;this.personal=personal;this.access=access;this.agentViews=agentViews;}
    public JSONObject list(String header,int page,int size,String keyword,String publishStatus,Integer version,String sort,String direction) {
        if(page<1 || size<1 || size>200 || (long)(page-1)*size>Integer.MAX_VALUE || keyword!=null && keyword.length()>100 || version!=null && version!=1 && version!=3)throw new ServiceException("发布列表分页或查询条件无效",400);
        if(!Set.of("createTime","updateTime").contains(sort==null?"":sort) || !Set.of("ASC","DESC").contains(direction==null?"":direction.toUpperCase(Locale.ROOT)))throw new ServiceException("发布列表排序字段或方向无效",400);
        var wanted=new HashSet<Integer>();if(publishStatus!=null && !publishStatus.isBlank())for(String item:publishStatus.split(",",-1)){if(!Set.of("0","1").contains(item.trim()))throw new ServiceException("发布状态须为0或1",400);wanted.add(Integer.parseInt(item.trim()));}
        access.requirePermission("paiflow:publication:query");var selection=personal.select(header,null,"paiflow:agent:query");Long space=personal.existing(selection,"paiflow:agent:query");if(space==null)return page(page,size,0,List.of());
        access.requireSpace(space,"paiflow:publication:query",3,false);var states=publications.states(space,null);if(states.size()>10000)throw new ServiceException("发布目录超过读取预算",413);var byId=new HashMap<Long,Map<String,Object>>();for(var state:states)byId.put(number(state,"agentId"),state);
        boolean exclude=true;List<Long> ids=List.of();if(wanted.size()==1){boolean online=wanted.contains(1);exclude=!online;ids=states.stream().filter(PublicationListingService::online).map(state->number(state,"agentId")).toList();}
        String search=keyword==null?null:keyword.trim();long total=agents.countWithIds(space,search,version,ids,exclude);var rows=agents.publicationList(space,search,version,sort,direction.toUpperCase(Locale.ROOT),(long)(page-1)*size,size,ids,exclude);var values=new ArrayList<JSONObject>();
        for(var row:rows){var state=byId.getOrDefault(row.getId(),Map.of());var channels=new ArrayList<String>();if(flag(state,"marketActive"))channels.add("MARKET");if(flag(state,"apiActive"))channels.add("API");values.add(JSONObject.of("botId",row.getId(),"botName",row.getName(),"botDesc",row.getDescription(),"avatar",row.getAvatar(),"botType",row.getBotType(),"version",row.getVersion(),"publishStatus",channels.isEmpty()?0:1,"publishChannels",channels,"uid",IdentityMappingService.legacyUid(row.getOwnerUserId()),"spaceId",DefaultPersonalSpaceService.legacySpaceId(access.requireSpace(space,"paiflow:publication:query",3,false)),"createTime",row.getCreateTime(),"updateTime",row.getUpdateTime(),"revision",row.getRevision()));}
        access.requireSpace(space,"paiflow:publication:query",3,false);return page(page,size,total,values);
    }
    public void requireTrace(long bot,String header){agentViews.legacyDetail(bot,header);var row=agentViews.detail(bot,null);access.requireSpace(row.getLongValue("spaceId"),"paiflow:publication:query",3,false);throw new ServiceException("原发布Trace检索依赖ES且源码尚未实现；请使用当前中心运行记录的节点事件接口",503);}
    private static JSONObject page(int page,int size,long total,List<JSONObject> values){long pages=(total+size-1)/size;return JSONObject.of("page",page,"size",size,"total",total,"totalPages",pages,"hasNext",page<pages,"hasPrevious",page>1,"records",values);}
    private static boolean online(Map<String,Object> value){return flag(value,"marketActive") || flag(value,"apiActive");}
    private static boolean flag(Map<String,Object> value,String key){Object v=value.get(key);return Boolean.TRUE.equals(v) || v instanceof Number n && n.intValue()!=0;}
    private static long number(Map<String,Object> value,String key){return ((Number)value.get(key)).longValue();}
}
