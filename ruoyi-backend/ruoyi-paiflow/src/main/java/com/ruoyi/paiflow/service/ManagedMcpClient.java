package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.*;
import com.ruoyi.system.secret.ManagedSecretService;
import java.net.URI;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 原McpServerHandler调用协议，复用批准网关、固定DNS与中心托管密钥。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ManagedMcpClient {
    public record Outcome(JSONObject result,String state,JSONObject originalPacket,boolean knownClosed,boolean sendAttempted){public Outcome(JSONObject result,String state){this(result,state,null,result!=null,true);}}
    private final ModelPrivateTransport transport;
    private final ManagedSecretService secrets;
    public ManagedMcpClient(ModelPrivateTransport transport,ManagedSecretService secrets){this.transport=transport;this.secrets=secrets;}

    public Outcome invoke(McpRuntimeProperties.Profile profile,JSONObject payload){
        return invokeApproved(profile,payload,60,()->true);
    }
    /** Agent准确固定步骤调用：保留原非零packet，只有真实HTTP协议回执才确认closed。 */
    public Outcome invokeAgent(McpRuntimeProperties.Profile profile,JSONObject payload,int seconds,java.util.function.BooleanSupplier active){
        try{return invokeApproved(profile,payload,seconds,active);}catch(RuntimeException preflight){return new Outcome(null,"FAILED",null,false,false);}
    }
    private Outcome invokeApproved(McpRuntimeProperties.Profile profile,JSONObject payload,int seconds,java.util.function.BooleanSupplier active){
        if(!profile.isInvocationAllowed())throw error("MCP工具调试尚未授权",503);
        URI target=target(profile.getGatewayUrl());
        String key=null;
        if(profile.getSecretAlias()!=null&&!profile.getSecretAlias().isBlank()){
            var resolved=secrets.resolve("AI",profile.getSecretAlias());var metadata=resolved.metadata();
            if(!"ACTIVE".equals(metadata.status())||!"paiflow".equals(metadata.projectCode())||!Objects.equals(profile.getSecretProvider(),metadata.providerCode())||!"mcp".equals(metadata.capabilityCode())||!"bearer".equals(metadata.authMode()))throw error("MCP托管凭据用途不匹配",503);
            key=resolved.value();if(key==null||key.isBlank()||key.chars().anyMatch(Character::isISOControl))throw error("MCP托管凭据无效",503);
        }
        if(seconds<1||seconds>60||!active.getAsBoolean())return new Outcome(null,"FAILED",null,false,false);
        var client=transport.client(target,seconds,profile.getAllowedAddresses());
        try(var response=transport.request(client,target,"POST",key,payload.toJSONString(JSONWriter.Feature.WriteMapNullValue))){
            if(response.code()!=200)return new Outcome(null,"FAILED");
            String raw=transport.bounded(response,2*1024*1024);
            if(key!=null&&raw.contains(key))return new Outcome(null,"FAILED");
            var packet=JSON.parseObject(raw);
            if(packet==null||!packet.containsKey("code"))return new Outcome(null,"FAILED");
            int code;try{code=ModelNodeOptions.integer(packet.get("code"),"MCP code").intValueExact();}catch(RuntimeException invalid){return new Outcome(null,"FAILED");}
            if(key!=null&&ManagedRpaDirectory.containsSecret(packet,key))return new Outcome(null,"FAILED");
            RunJsonBoundary.check(packet,2*1024*1024);
            if(code!=0)return new Outcome(null,"FAILED",packet,true,true);
            var result=packet.getJSONObject("data");
            if(result==null||!(result.get("content") instanceof JSONArray content))return new Outcome(null,"FAILED");
            if(key!=null&&ManagedRpaDirectory.containsSecret(result,key))return new Outcome(null,"FAILED");
            for(Object item:content)if(!(item instanceof JSONObject block)||!(block.get("type") instanceof String))return new Outcome(null,"FAILED");
            return new Outcome(result,Boolean.TRUE.equals(result.get("isError"))?"FAILED":"COMPLETED",packet,true,true);
        }catch(java.io.IOException ex){return new Outcome(null,"EFFECT_UNKNOWN");}
        catch(com.alibaba.fastjson2.JSONException ex){return new Outcome(null,"FAILED");}
        catch(RuntimeException invalid){return new Outcome(null,"EFFECT_UNKNOWN",null,false,true);}
        finally{ModelPrivateTransport.close(client);}
    }
    static URI target(String endpoint){
        URI base=endpoint(endpoint);
        return URI.create(base.toString().replaceAll("/+$","")+"/api/v1/mcp/call_tool");
    }
    static URI endpoint(String endpoint){
        URI uri;try{uri=URI.create(endpoint);}catch(RuntimeException ex){throw error("MCP固定出口未配置",503);}
        if(!Set.of("https","http").contains(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null||uri.getRawQuery()!=null||uri.getFragment()!=null)throw error("MCP固定出口无效",503);
        return uri;
    }
}
