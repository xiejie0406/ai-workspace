package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.*;
import com.ruoyi.common.exception.ServiceException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 固定DNS/禁代理跳转/不重发的物理容器协议；调用者必须先提交中心幂等账本。 */
@Service @ConditionalOnProperty(prefix="paiflow",name={"enabled","sandbox.enabled"},havingValue="true")
public class SandboxRunnerPort {
    static final String SCHEMA="paiflow.sandbox-job.v1";
    private final ModelPrivateTransport transport;private final SandboxRuntimeCatalog catalog;
    public SandboxRunnerPort(ModelPrivateTransport transport,SandboxRuntimeCatalog catalog){this.transport=transport;this.catalog=catalog;}
    public JSONObject submit(SandboxRuntimeCatalog.Profile profile,String id,String code,int seconds,String digest){return call(profile,id,digest,"",JSONObject.of("jobId",id,"language","python","code",code,"timeoutSeconds",seconds,"requestHash",digest));}
    public JSONObject status(SandboxRuntimeCatalog.Profile profile,String id,String digest){return call(profile,id,digest,"status",JSONObject.of("requestHash",digest));}
    public JSONObject cancel(SandboxRuntimeCatalog.Profile profile,String id,String digest){return call(profile,id,digest,"cancel",JSONObject.of("requestHash",digest));}
    public void release(SandboxRuntimeCatalog.Profile profile,String id,String digest){call(profile,id,digest,"release",JSONObject.of("requestHash",digest));}
    private JSONObject call(SandboxRuntimeCatalog.Profile profile,String id,String digest,String action,JSONObject body){
        if(id==null||!id.matches("sandbox-op:[a-f0-9-]{36}")||digest==null||!digest.matches("[a-f0-9]{64}"))throw error("容器操作标识或请求摘要无效",409);
        URI target=profile.gateway().resolve("/v1/jobs"+(action.isEmpty()?"":"/"+URLEncoder.encode(id,StandardCharsets.UTF_8)+"/"+action));String key=catalog.material(profile);var client=transport.client(target,5,profile.addresses());
        try(var response=transport.request(client,target,"POST",key,body.toJSONString(JSONWriter.Feature.WriteMapNullValue))){
            if(response.body()==null)throw error("沙箱响应正文缺失，实际结果未知",502);int maximum=Math.min(8*1024*1024,profile.maxOutputBytes()*6+32768);byte[] bytes=response.body().byteStream().readNBytes(maximum+1);if(bytes.length>maximum)throw error("沙箱响应超过固定预算，实际结果未知",502);String raw=StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString();
            if(raw.contains(key))throw error("沙箱响应包含私有认证材料，已拒绝",502);JSONObject proof;try{proof=JSON.parseObject(raw);}catch(RuntimeException invalid){throw error("沙箱响应不是有效JSON，实际结果未知",502);}if(proof==null||ManagedRpaDirectory.containsSecret(proof,key))throw error("沙箱响应未通过私有材料核对",502);
            if(response.code()!=200){String code=proof.getString("errorCode");Set<String> codes=switch(response.code()){case 400->Set.of("INVALID_JOB_FIELDS","INVALID_CODE_OR_TIMEOUT","INVALID_JSON","INVALID_ROUTE_OR_FIELDS","INVALID_JOB_ID");case 401->Set.of("UNAUTHORIZED");case 413->Set.of("BODY_LIMIT");case 429->Set.of("RUNNER_CAPACITY");default->Set.of();};if(action.isEmpty()&&proof.keySet().equals(Set.of("errorCode"))&&code!=null&&codes.contains(code))return JSONObject.of("schemaVersion",SCHEMA,"jobId",id,"requestHash",digest,"configHash",profile.configHash(),"state","failed","stopped",true,"output",null,"outputHash",null,"reasonCode","REJECTED_"+response.code()+"_"+code,"rejectionProof",true);throw error("沙箱未返回可确认的操作证明",502);}
            if("release".equals(action)){if(!proof.keySet().equals(Set.of("released","jobId"))||!Boolean.TRUE.equals(proof.get("released"))||!id.equals(proof.get("jobId")))throw error("沙箱释放回执不属于当前操作",502);return proof;}
            validate(proof,profile,id,digest);return proof;
        }catch(ServiceException denied){throw denied;}catch(Exception unavailable){throw error("沙箱受控连接失败，实际结果未知",502);}
    }
    static void validate(JSONObject proof,SandboxRuntimeCatalog.Profile profile,String id,String digest){
        var fields=Set.of("schemaVersion","jobId","requestHash","configHash","state","stopped","output","outputHash","reasonCode");if(!proof.keySet().equals(fields)||!SCHEMA.equals(proof.get("schemaVersion"))||!id.equals(proof.get("jobId"))||!digest.equals(proof.get("requestHash"))||!profile.configHash().equals(proof.get("configHash"))||!(proof.get("state") instanceof String state)||!Set.of("running","completed","failed","cancelled","unknown").contains(state)||!(proof.get("stopped") instanceof Boolean stopped)||proof.get("reasonCode")!=null&&(!(proof.get("reasonCode") instanceof String reason)||reason.length()>128))throw error("沙箱证明与固定Job/请求/镜像配置不一致",502);
        if("completed".equals(state)){if(!stopped||!(proof.get("output") instanceof String text)||!StandardCharsets.UTF_8.newEncoder().canEncode(text)||text.getBytes(StandardCharsets.UTF_8).length>profile.maxOutputBytes()||!Objects.equals(DataRuntimeCatalog.sha(text),proof.get("outputHash")))throw error("沙箱成功输出缺少真实停止/完整摘要证明",502);}else if(proof.get("output")!=null||proof.get("outputHash")!=null||Set.of("failed","cancelled").contains(state)&&!stopped||"running".equals(state)&&stopped)throw error("沙箱非成功状态不能携带成功输出或虚假停止",502);
    }
}
