package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.McpMapper;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 保留原本地MCP目录/详情及Link工具协议；中心权限与调试记录为唯一事实源。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class McpResourceService {
    private static final String QUERY="paiflow:mcp:query",DEBUG="paiflow:mcp:debug";
    private final McpRuntimeProperties properties;
    private final DefaultPersonalSpaceService defaults;
    private final ResourceAccessService access;
    private final ManagedMcpClient client;
    private final McpMapper mapper;
    private final TransactionTemplate transactions;
    public McpResourceService(McpRuntimeProperties properties,DefaultPersonalSpaceService defaults,ResourceAccessService access,ManagedMcpClient client,McpMapper mapper,PlatformTransactionManager manager){
        this.properties=properties;this.defaults=defaults;this.access=access;this.client=client;this.mapper=mapper;this.transactions=new TransactionTemplate(manager);
    }
    public List<JSONObject> list(String header,String category,int page,int size,Boolean authorized){
        if(page<1||page>100000||size<1||size>1000)throw error("MCP分页参数无效",400);
        var selected=defaults.select(header,null,QUERY);Long space=defaults.existing(selected,QUERY);if(space==null)return List.of();
        var list=new ArrayList<JSONObject>();var ids=new HashSet<String>();
        for(var profile:properties.getProfiles()){
            if(!allowed(profile,space,selected.ownerUserId()))continue;
            if(!ids.add(profile.getServerId()))throw error("MCP目录标识配置重复",503);
            if(category!=null&&!category.isBlank()&&!category.equals(profile.getCategoryId()))continue;
            if(authorized!=null&&authorized!=profile.isInvocationAllowed())continue;
            list.add(view(profile));
        }
        list.sort(Comparator.comparing(v->v.getString("id")));
        long start=(long)(page-1)*size;if(start>=list.size())return List.of();
        return list.subList((int)start,(int)Math.min(start+size,list.size()));
    }
    public JSONObject detail(String header,String server){
        var scope=scope(header,QUERY);return view(profile(server,scope[0],scope[1]));
    }
    public JSONObject debug(String header,String key,JSONObject body){
        if(TransactionSynchronizationManager.isActualTransactionActive())throw error("MCP外部调用不能持有中心事务",500);
        RunJsonBoundary.check(body,256*1024);
        if(key==null||!key.matches("[A-Za-z0-9_-]{8,64}"))throw error("MCP调试须携带有效幂等请求编号",400);
        RunJsonBoundary.fields(body,Set.of("mcpServerId","toolName","toolArgs"),Set.of("mcpServerUrl","toolId"));
        var scope=scope(header,DEBUG);var profile=profile(text(body.get("mcpServerId"),128),scope[0],scope[1]);
        if(!profile.isInvocationAllowed())throw error("MCP调用用途未配置",503);
        String tool=text(body.get("toolName"),255);
        if(!profile.getReadOnlyTools().contains(tool))throw error("此工具未获只读调试许可，写工具须经正式运行授权",403);
        if(body.get("mcpServerUrl")!=null&&!"".equals(body.get("mcpServerUrl"))&&!Objects.equals(profile.getServerUrl(),body.get("mcpServerUrl")))throw error("MCP服务器地址与固定配置不一致",409);
        var schema=tool(profile,tool);var args=body.getJSONObject("toolArgs");if(args==null)throw error("MCP工具参数须为对象",400);
        ToolJsonSchema.validate(args,schema.getJSONObject("inputSchema"),null,"MCP工具输入");
        String requestHash=RunJsonBoundary.hashFull(body),profileHash=hash(profile);
        var row=transactions.execute(status->{
            access.requireSpace(scope[0],DEBUG,3,true);profile(profile.getServerId(),scope[0],scope[1]);
            var existing=mapper.find(scope[0],scope[1],key);if(existing!=null)return existing;
            var created=new LinkedHashMap<String,Object>();created.put("id","mcp-debug:"+UUID.randomUUID());created.put("spaceId",scope[0]);created.put("ownerUserId",scope[1]);
            created.put("requestKey",key);created.put("requestHash",requestHash);created.put("profileHash",profileHash);created.put("serverId",profile.getServerId());created.put("toolName",tool);created.put("state","RUNNING");
            if(mapper.insert(created)!=1)throw error("MCP调试记录保存失败",500);created.put("dispatch",true);return created;
        });
        if(row==null||!requestHash.equals(row.get("requestHash"))||!profileHash.equals(row.get("profileHash")))throw error("MCP幂等请求或固定目录已变化",409);
        if(!Boolean.TRUE.equals(row.remove("dispatch")))return result(row);
        ManagedMcpClient.Outcome outcome;
        try{
            access.requireSpace(scope[0],DEBUG,3,false);
            var current=profile(profile.getServerId(),scope[0],scope[1]);if(!profileHash.equals(hash(current)))throw error("MCP目录在派发前变化",409);
            // 原Link网关字段保持不变；server_url来自中心，不来自浏览器。
            outcome=client.invoke(current,JSONObject.of("mcp_server_id",current.getServerId(),"mcp_server_url",current.getServerUrl(),"tool_name",tool,"tool_args",args));
        }catch(RuntimeException ex){outcome=new ManagedMcpClient.Outcome(null,"FAILED");}
        row.put("state",outcome.state());row.put("resultJson",outcome.result()==null?null:outcome.result().toJSONString(JSONWriter.Feature.WriteMapNullValue));
        transactions.executeWithoutResult(status->{if(mapper.finish(row)!=1)throw error("MCP调试结果保存冲突",409);});
        access.requireSpace(scope[0],DEBUG,3,false);profile(profile.getServerId(),scope[0],scope[1]);
        return result(row);
    }
    private JSONObject result(Map<String,Object> row){
        if(!"COMPLETED".equals(row.get("state")))throw error("RUNNING".equals(row.get("state"))?"MCP调试尚未完成，请保留原请求编号":"EFFECT_UNKNOWN".equals(row.get("state"))?"MCP响应未知，不自动重发":"MCP调试未成功",409);
        return JSON.parseObject((String)row.get("resultJson"));
    }
    private long[] scope(String header,String permission){var selected=defaults.select(header,null,permission);Long space=defaults.existing(selected,permission);if(space==null)throw error("MCP资源空间不存在",404);return new long[]{space,selected.ownerUserId()};}
    private boolean allowed(McpRuntimeProperties.Profile profile,long space,long actor){return profile.isEnabled()&&profile.getAllowedSpaceIds().contains(space)&&profile.getAllowedUserIds().contains(actor);}
    private McpRuntimeProperties.Profile profile(String id,long space,long actor){
        var matches=properties.getProfiles().stream().filter(p->Objects.equals(id,p.getServerId())&&allowed(p,space,actor)).toList();
        if(matches.size()!=1)throw error("MCP服务器不存在、未授权或配置歧义",404);view(matches.get(0));return matches.get(0);
    }
    static JSONObject catalog(McpRuntimeProperties.Profile profile){
        if(profile.getServerId()==null||!profile.getServerId().matches("[A-Za-z0-9_-]{1,128}"))throw error("MCP目录配置无效",503);
        String source=profile.getCatalogJson();
        if(profile.getCatalogResource()!=null){
            if(source!=null||!Set.of("iat.json","ost.json","translate.json").contains(profile.getCatalogResource()))throw error("MCP目录资源配置无效或存在歧义",503);
            try(var input=McpResourceService.class.getResourceAsStream("/paiflow/mcp-catalog/"+profile.getCatalogResource())){
                if(input==null)throw error("MCP原目录资源不存在",503);var bytes=input.readNBytes(1024*1024+1);if(bytes.length>1024*1024)throw error("MCP目录资源超出预算",503);source=new String(bytes,java.nio.charset.StandardCharsets.UTF_8);
            }catch(java.io.IOException ex){throw error("MCP原目录资源无法读取",503);}
        }
        if(source==null||source.length()>1024*1024)throw error("MCP目录配置无效",503);
        ManagedMcpClient.endpoint(profile.getServerUrl());
        JSONObject root;try{root=JSON.parseObject(source);}catch(RuntimeException ex){throw error("MCP目录JSON无效",503);}
        if(root==null||!Objects.equals(profile.getServerId(),root.get("id"))||!(root.get("mcp") instanceof JSONObject mcp)||!(mcp.get("tools") instanceof JSONArray tools)||tools.size()>1000)throw error("MCP原目录形状或标识无效",503);
        var names=new HashSet<String>();for(Object raw:tools){if(!(raw instanceof JSONObject item)||!names.add(text(item.get("name"),255)))throw error("MCP工具重复或格式无效",503);ToolJsonSchema.check(item.getJSONObject("inputSchema"),null);}
        return mcp;
    }
    static JSONObject view(McpRuntimeProperties.Profile profile){
        var original=catalog(profile);var result=new JSONObject();result.put("id",profile.getServerId());
        for(String key:List.of("name","brief","overview","creator","content","tags","tools"))if(original.containsKey(key))result.put(key,original.get(key));
        if(original.get("content") instanceof String content)result.put("content",content.replace("\\n","\n").replace("\\r","\r").replace("\\t","\t").replace("\\\"","\"").replace("\\'","'").replace("\\\\","\\"));
        result.put("create_time",original.get("createTime"));result.put("logo_url",original.get("logo"));result.put("mcp_type",original.get("mcpType"));result.put("record_id",original.get("recordId"));
        result.put("createTime",original.get("createTime"));result.put("logoUrl",original.get("logo"));result.put("mcpType",original.get("mcpType"));result.put("recordId",original.get("recordId"));result.put("serverUrl",profile.getServerUrl());
        result.put("server_url",profile.getServerUrl());result.put("authorized",profile.isInvocationAllowed());result.put("hasConfig",profile.getGatewayUrl()!=null&&!profile.getGatewayUrl().isBlank());result.put("param",false);result.put("invocationAllowed",profile.isInvocationAllowed());result.put("authorizationSource","centre-policy");result.put("connectionStatus","unverified");return result;
    }
    private static JSONObject tool(McpRuntimeProperties.Profile profile,String name){for(Object raw:catalog(profile).getJSONArray("tools")){var tool=(JSONObject)raw;if(name.equals(tool.get("name")))return tool;}throw error("MCP工具不属于固定目录",404);}
    private static String hash(McpRuntimeProperties.Profile profile){return RunJsonBoundary.hashFull((JSONObject)JSON.toJSON(profile));}
    private static String text(Object value,int limit){if(!(value instanceof String s)||s.isBlank()||s.length()>limit||s.chars().anyMatch(Character::isISOControl))throw error("MCP字段无效",400);return s;}
}
