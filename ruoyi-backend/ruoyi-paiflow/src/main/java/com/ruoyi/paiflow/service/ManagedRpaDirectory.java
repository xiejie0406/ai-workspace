package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.system.secret.ManagedSecretService;
import java.net.URI;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 移植原 RpaHandler 的分页目录与参数投影；复用中心固定出口和托管凭据。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ManagedRpaDirectory {
    private final ModelPrivateTransport transport;
    private final ManagedSecretService secrets;
    public ManagedRpaDirectory(ModelPrivateTransport transport,ManagedSecretService secrets){this.transport=transport;this.secrets=secrets;}
    public JSONArray list(RpaRuntimeProperties.Profile p){
        return list(p,()->true);
    }
    public JSONArray list(RpaRuntimeProperties.Profile p,java.util.function.BooleanSupplier active){
        if(org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive())throw error("RPA目录外呼不能持有业务事务",500);
        if(!active.getAsBoolean())throw error("RPA目录用途已停止",403);
        if(!p.isDirectoryAllowed())throw error("RPA 目录调用尚未授权",503);
        var target=target(p.getEndpoint(),1);
        var resolved=secrets.resolve("AI",p.getSecretAlias());var m=resolved.metadata();
        if(!"ACTIVE".equals(m.status())||!"paiflow".equals(m.projectCode())||!Objects.equals(p.getSecretProvider(),m.providerCode())||!"rpa".equals(m.capabilityCode())||!"bearer".equals(m.authMode()))throw error("RPA 托管密钥用途不匹配",503);
        String key=resolved.value();if(key==null||key.isBlank()||key.chars().anyMatch(Character::isISOControl))throw error("RPA 凭据无效",503);
        var client=transport.client(target,30,p.getAllowedAddresses());var all=new JSONArray();
        try{
            for(int page=1;page<=100;page++){
                if(!active.getAsBoolean())throw error("RPA目录用途已停止",403);
                try(var response=transport.request(client,target(p.getEndpoint(),page),"GET",key,null)){
                    if(response.code()!=200)throw error("RPA 目录服务请求失败",502);
                    String body=transport.bounded(response,2*1024*1024);
                    if(body.contains(key))throw error("RPA 响应包含私有材料",502);
                    var packet=JSON.parseObject(body);if(packet==null||containsSecret(packet,key))throw error("RPA 目录响应无效或包含私有材料",502);
                    if(!"0000".equals(packet.getString("code")))throw error("RPA 目录服务未确认成功",502);
                    var data=packet.getJSONObject("data");if(data==null)throw error("RPA 目录服务缺少 data",502);
                    var rows=data.getJSONArray("records");if(rows==null)throw error("RPA 目录服务缺少 records",502);
                    for(Object row:rows){if(!(row instanceof JSONObject r))throw error("RPA 项目格式无效",502);project(r);all.add(r);}
                    if(all.size()>10000)throw error("RPA 项目目录超出预算",413);
                    if(!active.getAsBoolean())throw error("RPA目录等待期间运行已停止",403);
                    Long total=data.getLong("total");if(total!=null&&total<0)throw error("RPA 项目总数无效",502);
                    if(total!=null?all.size()>=total:rows.size()<100)return all;
                    if(rows.isEmpty())throw error("RPA 分页结果与总数不一致",502);
                }
            }
            throw error("RPA 目录分页超出预算",413);
        }catch(java.io.IOException|com.alibaba.fastjson2.JSONException ex){throw error("RPA 目录服务响应无效",502);}
        finally{ModelPrivateTransport.close(client);}
    }
    static URI target(String endpoint,int page){
        URI base;try{base=URI.create(endpoint);}catch(RuntimeException e){throw error("RPA 平台出口未配置",503);}
        if(!Set.of("https","http").contains(base.getScheme())||base.getHost()==null||base.getUserInfo()!=null||base.getRawQuery()!=null||base.getFragment()!=null)throw error("RPA 平台出口无效",503);
        return URI.create(endpoint.replaceAll("/+$","")+"/api/rpa-openapi/workflows/get?pageNo="+page+"&pageSize=100");
    }
    static void project(JSONObject row){
        var parameters=row.getJSONArray("parameters");if(parameters==null)return;
        for(Object value:parameters){if(!(value instanceof JSONObject param))continue;
            String type=param.getString("varType");param.put("type",RpaParameterTypes.jsonType(type));
        }
    }
    static boolean containsSecret(Object value,String key){
        var pending=new ArrayDeque<Object>();pending.add(value);
        while(!pending.isEmpty()){
            Object item=pending.removeLast();
            if(item instanceof Map<?,?> map){for(var entry:map.entrySet()){if(String.valueOf(entry.getKey()).contains(key))return true;if(entry.getValue()!=null)pending.add(entry.getValue());}}
            else if(item instanceof Collection<?> values){for(Object next:values)if(next!=null)pending.add(next);}
            else if(item.toString().contains(key))return true;
        }return false;
    }
}
