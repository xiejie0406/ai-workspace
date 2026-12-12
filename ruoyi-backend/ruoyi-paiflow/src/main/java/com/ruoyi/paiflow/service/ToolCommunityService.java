package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.framework.web.service.PermissionService;
import com.ruoyi.paiflow.mapper.ToolCommunityMapper;
import com.ruoyi.paiflow.mapper.ToolMapper;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原工具广场、收藏、访问和反馈。公开的是固定版本，运行仍核当前受控用途。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name={"enabled","tools.enabled"},havingValue="true")
public class ToolCommunityService {
    private final ToolCommunityMapper mapper;private final ToolMapper tools;
    private final ToolService toolService;private final ResourceAccessService access;
    private final ConfigInfoService config;private final McpResourceService mcp;private final PermissionService permissions;
    public ToolCommunityService(ToolCommunityMapper mapper,ToolMapper tools,ToolService toolService,ResourceAccessService access,ConfigInfoService config,McpResourceService mcp,PermissionService permissions){this.mapper=mapper;this.tools=tools;this.toolService=toolService;this.access=access;this.config=config;this.mcp=mcp;this.permissions=permissions;}
    public JSONObject defaultIcon(){access.requirePermission("paiflow:tool:query");var values=config.list("TOOL_ICON");if(values.isEmpty())return null;var icon=values.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(values.size()));return JSONObject.of("address",icon.name(),"value",icon.value());}
    public JSONObject page(String header,JSONObject body){
        if(body==null)throw error("工具广场请求不能为空",400);RunJsonBoundary.check(body,16384);long actor=access.requirePermission("paiflow:tool:query");
        int page=body.getIntValue("page",1),size=body.getIntValue("pageSize",10),order=body.getIntValue("orderFlag",0);
        if(page<1||size<1||size>100||(long)(page-1)*size>Integer.MAX_VALUE||order<0||order>2)throw error("工具广场分页或排序参数无效",400);
        String search=text(body.getOrDefault("content",body.getOrDefault("search","")),255,false);
        int favoriteFlag=body.getIntValue("favoriteFlag",0);if(favoriteFlag!=0&&favoriteFlag!=1)throw error("工具收藏筛选无效",400);
        var favorites=favorites(actor);var usage=mapper.usage();if(usage.size()>1000)throw error("工具用量目录超过预算",413);
        Map<String,Long> heat=new HashMap<>();for(var u:usage)heat.put((String)u.get("resource"),heat(number(u,"uses"),0,number(u,"activeFavorites"),number(u,"favoriteEvents")));
        var counts=mapper.favoriteCounts();if(counts.size()>10000)throw error("工具收藏统计超出预算",413);Map<String,Long> favoriteCounts=new HashMap<>();for(var count:counts)favoriteCounts.put(count.get("kind")+":"+count.get("resource"),number(count,"count"));
        var categories=config.tags("tool_v2");var httpCategories=categories.stream().filter(t->"tool".equalsIgnoreCase(t.value())).toList();var mcpCategories=categories.stream().filter(t->"mcp".equalsIgnoreCase(t.value())||String.valueOf(t.name()).toLowerCase(Locale.ROOT).contains("mcp")).toList();
        var rows=published();var values=new ArrayList<JSONObject>();
        Map<String,Long> byName=new HashMap<>();
        for(var row:rows){var view=view(row,false);String id=view.getString("toolId");view.put("isFavorite",favorites.contains("HTTP:"+id));view.put("heatValue",heat.getOrDefault(id,0L));view.put("tags",httpCategories.stream().map(ConfigInfoService.View::name).toList());view.put("categoryIds",httpCategories.stream().map(t->String.valueOf(t.id())).toList());byName.put(normalized(view.getString("name")),view.getLongValue("heatValue"));if(matches(view,search,body)&&(!(favoriteFlag==1)||favorites.contains("HTTP:"+id)))values.add(view);}
        String requestedTag=body.get("tags")==null?"":String.valueOf(body.get("tags"));
        boolean includeMcp=body.getIntValue("tagFlag",0)==0||mcpCategories.stream().anyMatch(t->requestedTag.equals(String.valueOf(t.id())));
        if(includeMcp&&permissions.hasPermi("paiflow:mcp:query")){
            var servers=mcp.list(header,null,1,1000,null);if(servers.size()==1000&&!mcp.list(header,null,1001,1,null).isEmpty())throw error("MCP公开目录超出预算",413);
            for(var server:servers){var view=mcpView(server);String key="MCP:"+view.getString("mcpTooId");view.put("isFavorite",favorites.contains(key));view.put("favoriteCount",favoriteCounts.getOrDefault(key,0L));view.put("heatValue",byName.getOrDefault(normalized(view.getString("name")),0L));view.put("heatSource","original-normalized-http-name");view.put("categoryIds",mcpCategories.stream().map(t->String.valueOf(t.id())).toList());if(matches(view,search,body)&&(!(favoriteFlag==1)||favorites.contains(key)))values.add(view);}
        }
        if(order==0)values.sort(Comparator.<JSONObject>comparingLong(v->v.getLongValue("heatValue")).reversed());
        else if(order==1){var recent=mapper.recent(actor);if(recent.size()>10000)throw error("工具访问历史超出预算",413);Map<String,Integer> positions=new HashMap<>();for(var row:recent)positions.putIfAbsent(row.get("kind")+":"+row.get("resource"),positions.size());values.sort(Comparator.comparingInt(v->positions.getOrDefault(key(v),Integer.MAX_VALUE)));}
        long start=(long)(page-1)*size;var part=start>=values.size()?List.of():values.subList((int)start,(int)Math.min(start+size,values.size()));
        if(access.requirePermission("paiflow:tool:query")!=actor)throw error("工具广场当前主体已变化",403);
        return JSONObject.of("pageData",part,"records",part,"page",page,"pageSize",size,"totalCount",values.size(),"total",values.size(),"totalPages",(values.size()+size-1)/size);
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public int favorite(String header,String id,int flag,boolean isMcp){
        if(flag!=0&&flag!=1)throw error("收藏操作须为0收藏或1取消",400);long actor=access.requirePermission("paiflow:tool:favorite");visible(header,id,isMcp);
        if(access.requirePermission("paiflow:tool:favorite")!=actor)throw error("工具收藏主体已变化",403);
        if(flag==0)mapper.favorite(actor,isMcp?"MCP":"HTTP",id);else mapper.unfavorite(actor,isMcp?"MCP":"HTTP",id);return 0;
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void feedback(String header,JSONObject body){
        if(body==null)throw error("工具反馈不能为空",400);RunJsonBoundary.check(body,16384);long actor=access.requirePermission("paiflow:tool:feedback");String id=body.getString("toolId");if(id!=null&&!id.isBlank())visible(header,id,Boolean.TRUE.equals(body.getBoolean("isMcp")));
        String name=text(body.getOrDefault("name",""),255,false),remark=text(body.get("remark"),2000,true);
        if(access.requirePermission("paiflow:tool:feedback")!=actor)throw error("工具反馈主体已变化",403);
        if(mapper.feedback(actor,id,name,remark)!=1)throw error("工具反馈保存失败",500);
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void visit(String header,String id,boolean isMcp){long actor=access.requirePermission("paiflow:tool:query");visible(header,id,isMcp);if(mapper.visit(actor,isMcp?"MCP":"HTTP",id)!=1)throw error("工具访问记录保存失败",500);}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject publish(String header,long id,long expected){
        long actor=access.requirePermission("paiflow:tool:publish");Long space=toolService.scope(header,null,"paiflow:tool:publish",false);if(space==null)throw error("工具不存在或不可访问",404);
        access.requireSpace(space,"paiflow:tool:publish",2,true);var row=tools.lock(id);
        if(row==null||number(row,"spaceId")!=space||number(row,"ownerUserId")!=actor)throw error("工具不存在或不可发布",404);
        if(number(row,"revision")!=expected||number(row,"enabled")!=1||number(row,"temporary")!=0)throw error("工具版本已变化、未启用或尚未完成创建",409);
        var versions=tools.versions(id);if(versions.isEmpty())throw error("工具没有可发布的固定版本",409);long version=number(versions.get(0),"id");
        var fixed=tools.fixed(version);if(fixed==null||number(fixed,"toolId")!=id||number(fixed,"spaceId")!=space||number(fixed,"ownerUserId")!=actor)throw error("工具固定版本归属不一致",409);
        var configuration=JSON.parseObject((String)fixed.get("configurationJson"));ToolSchema.guardApi(ToolOpenApi.publicApi(configuration.getJSONObject("openApiSchema")));
        var old=mapper.lockPublication(id);if(old==null){if(mapper.publish(id,version,actor,space,(String)row.get("name"))!=1)throw error("工具公开登记失败",500);}
        else if(mapper.updatePublication(id,version,actor,number(old,"revision"),"ACTIVE",(String)row.get("name"))!=1)throw error("工具公开登记版本冲突",409);
        if(access.requirePermission("paiflow:tool:publish")!=actor)throw error("工具发布主体已变化",403);access.requireSpace(space,"paiflow:tool:publish",2,false);
        return JSONObject.of("id",id,"versionId",version,"state","ACTIVE","publicationKind","fixed-tool-catalog","runtimeAuthorization","checked-per-run");
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void withdraw(String header,long id,long expected){
        long actor=access.requirePermission("paiflow:tool:publish");Long space=toolService.scope(header,null,"paiflow:tool:publish",false);if(space==null)throw error("工具不存在或不可访问",404);access.requireSpace(space,"paiflow:tool:publish",2,true);
        var row=mapper.lockPublication(id);if(row==null||number(row,"spaceId")!=space||number(row,"ownerUserId")!=actor)throw error("工具公开登记不存在或不可访问",404);
        if(number(row,"revision")!=expected)throw error("工具公开登记版本冲突",409);
        if(mapper.updatePublication(id,number(row,"versionId"),actor,expected,"WITHDRAWN",(String)row.get("name"))!=1)throw error("工具下架失败",409);
    }
    public JSONObject publicDetail(long id){access.requirePermission("paiflow:tool:query");for(var row:published())if(number(row,"id")==id)return view(row,true);throw error("公开工具不存在或已下架",404);}
    private List<Map<String,Object>> published(){var rows=mapper.published();if(rows.size()>1000)throw error("公开工具目录超过预算",413);return rows;}
    private Set<String> favorites(long actor){var rows=mapper.favorites(actor);if(rows.size()>10000)throw error("工具收藏目录超过预算",413);var result=new HashSet<String>();for(var row:rows)result.add(row.get("kind")+":"+row.get("resource"));return result;}
    private void visible(String header,String id,boolean isMcp){
        text(id,255,true);if(isMcp){mcp.detail(header,id);return;}
        for(var row:published())if(id.equals(row.get("pluginId")))return;
        var row=tools.byPlugin(id);if(row==null)throw error("工具不存在或不可访问",404);
        toolService.detail(number(row,"id"),toolService.scope(header,null,"paiflow:tool:query",false),false);
    }
    static JSONObject view(Map<String,Object> row,boolean detail){
        var c=JSON.parseObject((String)row.get("configurationJson"));var result=JSONObject.of("id",row.get("id"),"toolId",row.get("pluginId"),"pluginId",row.get("pluginId"),"name",row.get("name"),"description",c.get("description"),"icon",c.get("icon"),"avatar",c.get("icon"),"avatarIcon",c.get("icon"),"avatarColor",c.get("color"),"address","","version",row.get("version"),"versionId",row.get("versionId"),"schema","","webSchema",c.get("webSchema"),"authInfo","","authType",0,"isMcp",false,"favoriteCount",row.get("favoriteCount"),"tags",List.of(),"createTime",row.get("createTime"),"updateTime",row.get("updateTime"),"createdAt",row.get("createTime"),"updatedAt",row.get("updateTime"),"isPublic",true,"status",1);
        if(detail){var api=ToolOpenApi.publicApi(c.getJSONObject("openApiSchema"));result.put("schema",api.toJSONString());result.put("openApiSchema",api);}
        return result;
    }
    private static JSONObject mcpView(JSONObject source){var view=new JSONObject(source);view.put("isMcp",true);view.put("mcpTooId",source.get("id"));view.put("mcpToolId",source.get("id"));view.put("description",source.get("brief"));view.put("avatar",source.get("logoUrl"));view.put("icon",source.get("logoUrl"));view.put("address","");view.put("favoriteCount",0);view.put("heatValue",0);view.put("heatSource","no-formal-mcp-usage-record");return view;}
    private static boolean matches(JSONObject view,String search,JSONObject body){
        if(!search.isEmpty()&&!view.getString("name","").contains(search)&&!view.getString("description","").contains(search))return false;
        if(body.get("tags")!=null&&!String.valueOf(body.get("tags")).isBlank()&&body.getIntValue("tagFlag",0)!=0){String selected=String.valueOf(body.get("tags"));var tags=view.getJSONArray("tags");var ids=view.getJSONArray("categoryIds");return tags!=null&&tags.stream().anyMatch(t->selected.equals(t.toString()))||ids!=null&&ids.stream().anyMatch(t->selected.equals(t.toString()));}return true;
    }
    private static String key(JSONObject value){return Boolean.TRUE.equals(value.getBoolean("isMcp"))?"MCP:"+value.getString("mcpTooId"):"HTTP:"+value.getString("toolId");}
    static long heat(long workflowUses,long botUses,long activeFavorites,long favoriteEvents){return Math.max(0,(workflowUses+botUses-1)*3+(activeFavorites-1)*10+favoriteEvents*10+workflowUses+botUses);}
    private static String normalized(String name){return name==null?"":name.replaceAll("(?i)-mcp","").toLowerCase(Locale.ROOT);}
    private static long number(Map<String,Object> row,String key){Object value=row.get(key);return value instanceof Number number?number.longValue():0;}
    private static String text(Object value,int limit,boolean required){if(!(value instanceof String s)||s.length()>limit||required&&s.isBlank())throw error("工具社区字段为空或超出预算",400);return s;}
}
