package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.paiflow.mapper.RpaMapper;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原助手维护与项目目录迁入中心；配置成功不冒称机器人实际执行成功。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class RpaResourceService {
    private org.springframework.beans.factory.ObjectProvider<RpaRuntimeCatalog> runtimes;
    @org.springframework.beans.factory.annotation.Autowired public void useRuntimeCatalog(org.springframework.beans.factory.ObjectProvider<RpaRuntimeCatalog> provider){runtimes=provider;}
    private final RpaMapper mapper;
    private final DefaultPersonalSpaceService defaults;
    private final ResourceAccessService access;
    private final RpaRuntimeProperties properties;
    private final ManagedRpaDirectory directory;
    public RpaResourceService(RpaMapper mapper,DefaultPersonalSpaceService defaults,ResourceAccessService access,RpaRuntimeProperties properties,ManagedRpaDirectory directory){
        this.mapper=mapper;this.defaults=defaults;this.access=access;this.properties=properties;this.directory=directory;
    }
    public List<JSONObject> sources(){
        long user=access.requirePermission("paiflow:rpa:query");
        return properties.getProfiles().stream().filter(p->p.isEnabled()&&p.getAllowedUserIds().contains(user))
            .map(p->JSONObject.of("id",p.getPlatformId(),"name",p.getName(),"category",p.getCategory(),
                "value",JSONArray.of(JSONObject.of("key","托管凭据引用","name","credentialRef","required",true,"desc","已登记的 RPA 托管凭据引用")).toJSONString(),
                "icon","","remarks","","isDeleted",0,"credentialMode","managed-reference")).distinct().toList();
    }
    public List<JSONObject> list(String header,String search){
        var selected=defaults.select(header,null,"paiflow:rpa:query");Long space=defaults.existing(selected,"paiflow:rpa:query");
        if(space==null)return List.of();
        var rows=mapper.list(space,text(search==null?"":search,128,false));if(rows.size()>1000)throw error("RPA 助手列表超出预算",413);
        return rows.stream().map(this::view).toList();
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject create(String header,JSONObject body){
        RunJsonBoundary.check(body,32768);long platform=positive(body.get("platformId"));
        var scope=defaults.select(header,body.get("spaceId"),"paiflow:rpa:add");
        String name=text(body.get("assistantName"),128,true);String ref=credential(body,null);
        // 不在允许用途明确前创建个人域/助手，不接收旧版任意 API key 明文。
        var candidates=properties.getProfiles().stream().filter(p->p.isEnabled()&&p.getPlatformId()==platform&&Objects.equals(p.getCredentialRef(),ref)&&p.getAllowedUserIds().contains(scope.ownerUserId())).toList();
        if(candidates.size()!=1)throw error("RPA 平台或托管凭据用途未配置",503);
        long space=defaults.materialize(scope,"paiflow:rpa:add");access.requireSpace(space,"paiflow:rpa:add",2,true);profile(platform,ref,space,scope.ownerUserId());
        var row=new LinkedHashMap<String,Object>();row.put("spaceId",space);row.put("ownerUserId",scope.ownerUserId());row.put("platformId",platform);row.put("assistantName",name);
        row.put("icon",text(body.getOrDefault("icon",""),2048,false));row.put("remarks",text(body.getOrDefault("remarks",""),2000,false));row.put("credentialRef",ref);
        try{if(mapper.insert(row)!=1)throw error("RPA 助手保存失败",500);}catch(DuplicateKeyException e){throw error("RPA 助手名称已存在",409);}
        var saved=mapper.find(number(row,"id"));if(saved==null)throw error("RPA 助手保存回读失败",500);return view(saved);
    }
    public JSONObject detail(String header,long id,String search){
        var row=require(header,id,"paiflow:rpa:query",false);if(number(row,"status")!=1)throw error("RPA 助手已停用",409);
        var p=profile(number(row,"platformId"),(String)row.get("credentialRef"),number(row,"spaceId"),access.requirePermission("paiflow:rpa:query"));
        String profileHash=profileHash(p);
        var robots=directory.list(p);String filter=text(search==null?"":search,128,false);var chosen=new JSONArray();
        for(Object value:robots){var robot=(JSONObject)value;if(filter.isEmpty()||robot.getString("name","").contains(filter)||robot.getString("english_name","").toLowerCase(Locale.ROOT).contains(filter.toLowerCase(Locale.ROOT)))chosen.add(robot);}
        // 网络请求后重新核对成员/权限及版本，撤权或修改不能返回旧目录。
        var current=require(header,id,"paiflow:rpa:query",false);if(number(current,"revision")!=number(row,"revision"))throw error("RPA 助手已变化，请重新读取",409);
        var latest=profile(number(current,"platformId"),(String)current.get("credentialRef"),number(current,"spaceId"),access.requirePermission("paiflow:rpa:query"));
        if(!latest.isDirectoryAllowed()||!Objects.equals(profileHash,profileHash(latest)))throw error("RPA 平台用途已变化，请重新读取",409);
        var runtime=runtimes==null?null:runtimes.getIfAvailable();if(runtime!=null)runtime.cacheDirectory(current,profileHash,robots);
        var result=view(current);result.put("robots",chosen);result.put("robotCount",robots.size());result.put("directoryState","confirmed");result.put("platform",p.getCategory());return result;
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject update(String header,long id,JSONObject body){
        RunJsonBoundary.check(body,32768);var row=require(header,id,"paiflow:rpa:edit",true);revision(body,row);
        if(body.containsKey("platformId")&&positive(body.get("platformId"))!=number(row,"platformId"))throw error("RPA 助手不能直接切换平台",409);
        if(body.containsKey("assistantName"))row.put("assistantName",text(body.get("assistantName"),128,true));
        for(String key:List.of("icon","remarks"))if(body.containsKey(key))row.put(key,text(body.get(key),"icon".equals(key)?2048:2000,false));
        String ref=credential(body,(String)row.get("credentialRef"));profile(number(row,"platformId"),ref,number(row,"spaceId"),access.requirePermission("paiflow:rpa:edit"));row.put("credentialRef",ref);
        if(body.containsKey("status")){int status=body.getIntValue("status",-1);if(status!=0&&status!=1)throw error("RPA 助手状态无效",400);row.put("status",status);}
        row.put("deleted",0);save(row);return view(mapper.find(id));
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void delete(String header,long id,Long revision){
        var row=require(header,id,"paiflow:rpa:remove",true);if(revision==null||revision!=number(row,"revision"))throw error("RPA 助手版本缺失或冲突",409);
        var canvases=mapper.canvases(number(row,"spaceId"));if(canvases.size()>1000)throw error("RPA 引用核对超出预算，不能删除",413);
        for(String canvas:canvases)if(referenced(canvas,id))throw error("RPA 助手被工作流或固定版本引用",409);
        row.put("deleted",1);save(row);
    }
    private Map<String,Object> require(String header,long id,String permission,boolean lock){
        if(id<1)throw error("RPA 助手标识无效",400);var selection=defaults.select(header,null,permission);Long space=defaults.existing(selection,permission);
        if(space==null)throw error("RPA 助手不存在或不可访问",404);access.requireSpace(space,permission,lock?2:3,lock);
        var row=lock?mapper.lock(id):mapper.find(id);if(row==null||number(row,"spaceId")!=space)throw error("RPA 助手不存在或不可访问",404);return row;
    }
    private RpaRuntimeProperties.Profile profile(long platform,String ref,long space,long user){
        var matches=properties.getProfiles().stream().filter(p->p.isEnabled()&&p.getPlatformId()==platform&&Objects.equals(p.getCredentialRef(),ref)&&p.getAllowedUserIds().contains(user)&&p.getAllowedSpaceIds().contains(space)).toList();
        if(matches.size()!=1)throw error("RPA 平台用途未配置或存在歧义",503);return matches.get(0);
    }
    private void save(Map<String,Object> row){try{if(mapper.update(row)!=1)throw error("RPA 助手版本冲突",409);}catch(DuplicateKeyException e){throw error("RPA 助手名称已存在",409);}}
    private JSONObject view(Map<String,Object> row){
        var result=new JSONObject(row);result.remove("credentialRef");result.remove("ownerUserId");
        result.put("userId",row.get("ownerUserId").toString());result.put("spaceId",DefaultPersonalSpaceService.legacySpaceId(access.requireSpace(number(row,"spaceId"),"paiflow:rpa:query",3,false)));
        result.put("fields",JSONObject.of("apiKey","","credentialRef",row.get("credentialRef")));result.put("credentialRef",row.get("credentialRef"));result.put("credentialMode","managed-reference");result.put("robots",new JSONArray());result.put("directoryState","unverified");return result;
    }
    static String credential(JSONObject body,String previous){
        var fields=body.getJSONObject("fields");Object nested=fields==null?null:fields.get("credentialRef");
        Object selected=body.containsKey("credentialRef")?body.get("credentialRef"):nested!=null?nested:previous;
        if(nested!=null&&!Objects.equals(nested,selected))throw error("RPA 托管凭据回显与请求不一致",422);
        if(fields!=null)for(var entry:fields.entrySet()){
            if("credentialRef".equals(entry.getKey()))continue;
            if(!"apiKey".equals(entry.getKey())||entry.getValue()!=null&&!"".equals(entry.getValue()))throw error("RPA 凭据须先托管，通过 credentialRef 引用",422);
        }
        if(Boolean.TRUE.equals(body.getBoolean("replaceFields"))&&!body.containsKey("credentialRef")&&nested==null)throw error("替换 RPA 凭据必须指定托管引用",422);
        return text(selected,256,true);
    }
    static boolean referenced(String canvas,long id){
        var graph=JSON.parseObject(canvas);if(graph==null)throw error("工作流画布无效，不能确认 RPA 引用",409);
        var pending=new ArrayDeque<Object>();pending.add(graph);
        while(!pending.isEmpty()){
            Object value=pending.removeLast();
            if(value instanceof JSONObject node){
                if(node.get("data") instanceof JSONObject data){
                    Object raw=data.get("nodeParam");JSONObject params=null;
                    if(raw instanceof JSONObject object)params=object;
                    else if(raw instanceof String encoded){try{params=JSON.parseObject(encoded);}catch(RuntimeException invalid){throw error("工作流节点参数无效，不能确认 RPA 引用",409);}if(params==null)throw error("工作流节点参数为空，不能确认 RPA 引用",409);pending.add(params);}
                    String nodeId=node.getString("id","");
                    if(params!=null&&(nodeId.toLowerCase(Locale.ROOT).startsWith("rpa::")||"rpa".equalsIgnoreCase(data.getString("nodeType"))))
                        for(String key:List.of("assistantId","rpaId"))if(params.get(key)!=null&&Long.toString(id).equals(params.get(key).toString()))return true;
                }
                for(Object child:node.values())if(child instanceof Map<?,?>||child instanceof Collection<?>)pending.add(child);
            }else if(value instanceof Collection<?> children)for(Object child:children)if(child instanceof Map<?,?>||child instanceof Collection<?>)pending.add(child);
        }return false;
    }
    static void revision(JSONObject body,Map<String,Object> row){Object value=body.get("revision");if(value==null||!value.toString().matches("0|[1-9][0-9]{0,18}")||body.getLongValue("revision")!=number(row,"revision"))throw error("RPA 助手版本缺失或冲突",409);}
    static long number(Map<String,Object> row,String key){return ((Number)row.get(key)).longValue();}
    private static String profileHash(RpaRuntimeProperties.Profile p){return RpaProfiles.hash(p);}
    static long positive(Object value){try{long id=Long.parseLong(String.valueOf(value));if(id>0)return id;}catch(RuntimeException ignored){}throw error("RPA 平台标识无效",400);}
    static String text(Object value,int max,boolean required){if(!(value instanceof String s)||s.length()>max||s.chars().anyMatch(c->c==0)||required&&s.isBlank())throw error("RPA 字段无效或超出长度",400);return s;}
}
