package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.paiflow.domain.ApiKeyRecord;
import com.ruoyi.paiflow.mapper.ApiKeyMapper;
import com.ruoyi.paiflow.mapper.ApplicationMapper;
import com.ruoyi.paiflow.mapper.PublicationPreparationMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** 受限应用调用凭据，不是通用平台Bearer；正式Run仍复用平台主体/权限和中心执行准入。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class ApiKeyService {
    private static final SecureRandom RANDOM=new SecureRandom();
    private final ApiKeyMapper mapper;private final ApplicationMapper applications;
    private final ApplicationService apps;private final PublicationPreparationService preparationService;
    private final PublicationPreparationMapper preparations;private final ResourceAccessService access;
    private final DefaultPersonalSpaceService spaces;
    private PublicationReadinessService readiness;
    @org.springframework.beans.factory.annotation.Autowired
    public void useReadiness(PublicationReadinessService readiness){this.readiness=readiness;}
    public ApiKeyService(ApiKeyMapper mapper,ApplicationMapper applications,ApplicationService apps,PublicationPreparationService preparationService,
            PublicationPreparationMapper preparations,ResourceAccessService access,DefaultPersonalSpaceService spaces){
        this.mapper=mapper;this.applications=applications;this.apps=apps;this.preparationService=preparationService;this.preparations=preparations;this.access=access;this.spaces=spaces;
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject create(String header,String name,String description){
        String token=token();var selected=spaces.select(header,null,permission("create"));long space=spaces.materialize(selected,permission("create"));
        var row=new ApiKeyRecord();row.setId(UUID.randomUUID().toString());row.setSpaceId(space);row.setOwnerUserId(selected.ownerUserId());row.setName(text(name,64,true));row.setDescription(text(description,500,false));
        row.setTokenHash(hash(token));row.setTokenPrefix(token.substring(0,12));row.setRequestLimit(0L);row.setWindowSeconds(86400L);row.setWindowStartedAt(new Date());
        if(mapper.insert(row)!=1)throw new ServiceException("调用密钥创建失败",500);var result=view(mapper.find(row.getId()));result.put("token",token);result.put("credentialDisclosure","once");return result;
    }
    public JSONObject page(String header,int page,int size){
        if(page<1 || size<1 || size>100 || (long)(page-1)*size>Integer.MAX_VALUE)throw new ServiceException("密钥分页参数无效",400);
        var selected=spaces.select(header,null,permission("query"));Long space=spaces.existing(selected,permission("query"));
        if(space==null)return JSONObject.of("records",List.of(),"total",0,"page",page,"pageSize",size);
        return JSONObject.of("records",mapper.list(space,selected.ownerUserId(),(long)(page-1)*size,size).stream().map(ApiKeyService::view).toList(),"total",mapper.count(space,selected.ownerUserId()),"page",page,"pageSize",size);
    }
    public JSONObject detail(String id){return view(require(id,"query",false));}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject update(String id,long revision,JSONObject body){
        var row=require(id,"edit",true);revision(row,revision);if(body==null || !java.util.Set.of("keyId","id","revision","name","desc","description","requestLimit","windowSeconds","expiresAt").containsAll(body.keySet()))throw new ServiceException("密钥修改字段无效",400);
        if(body.get("id")!=null && !id.equals(body.getString("id")) || body.get("keyId")!=null && !id.equals(body.getString("keyId")))throw new ServiceException("密钥请求ID不一致",400);
        if(body.containsKey("name"))row.setName(text(body.getString("name"),64,true));if(body.containsKey("desc") || body.containsKey("description"))row.setDescription(text(body.getString(body.containsKey("desc")?"desc":"description"),500,false));
        if(body.containsKey("requestLimit"))row.setRequestLimit(nonnegative(body.get("requestLimit"),"requestLimit"));
        if(body.containsKey("windowSeconds")){long window=nonnegative(body.get("windowSeconds"),"windowSeconds");if(window<1 || window>31536000)throw new ServiceException("配额窗口须为1至31536000秒",400);row.setWindowSeconds(window);}
        if(body.containsKey("expiresAt")){Object raw=body.get("expiresAt");if(raw==null)row.setExpiresAt(null);else try{var expiration=Instant.parse(raw.toString());if(!expiration.isAfter(Instant.now()))throw new IllegalArgumentException();row.setExpiresAt(Date.from(expiration));}catch(RuntimeException invalid){throw new ServiceException("密钥到期时间须为未来UTC时间",400);}}
        if(mapper.update(row)!=1)throw new ServiceException("密钥版本已变化",409);return view(mapper.find(id));
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject rotate(String id,long revision){var row=require(id,"edit",true);revision(row,revision);String token=token();row.setTokenHash(hash(token));row.setTokenPrefix(token.substring(0,12));if(mapper.update(row)!=1)throw new ServiceException("密钥版本已变化",409);var result=view(mapper.find(id));result.put("token",token);result.put("credentialDisclosure","once");return result;}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void revoke(String id,Long expected){var row=require(id,"edit",true);if(expected!=null)revision(row,expected);if("REVOKED".equals(row.getState()))return;if(mapper.revoke(id,row.getRevision())!=1)throw new ServiceException("密钥状态已变化",409);}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void bind(String id,String application,long expected){
        var before=require(id,"edit",false);var app=apps.detail(application);
        if(!Objects.equals(app.getLong("spaceId"),before.getSpaceId()) || !Objects.equals(app.getLong("ownerUserId"),before.getOwnerUserId()))throw new ServiceException("密钥只能绑定同拥有者、同空间的应用",403);
        if(!"READY".equals(app.getString("state")) || app.getLong("workflowVersionId")==null)throw new ServiceException("密钥只能绑定已选择固定版本的应用",409);
        access.requireSpace(before.getSpaceId(),permission("edit"),3,true);var lockedApp=applications.lock(application);
        if(lockedApp==null || lockedApp.getDeleted()!=0 || !"READY".equals(lockedApp.getState()) || !Objects.equals(lockedApp.getOwnerUserId(),before.getOwnerUserId()) || !Objects.equals(lockedApp.getSpaceId(),before.getSpaceId()) || !Objects.equals(lockedApp.getRevision(),app.getLong("revision")) || !Objects.equals(lockedApp.getWorkflowVersionId(),app.getLong("workflowVersionId")))throw new ServiceException("密钥绑定期间应用状态或固定版本已变化",409);
        var row=mapper.lock(id);own(row,"edit");revision(row,expected);active(row);
        var bound=mapper.applications(id);if(!bound.isEmpty() && (!bound.equals(List.of(application)) || !mapper.bound(id,application,app.getLongValue("workflowVersionId"))))throw new ServiceException("密钥应用及版本绑定不可变；请撤销后新建密钥",409);
        mapper.bind(id,application,app.getLongValue("workflowVersionId"));
    }
    public List<JSONObject> boundApplications(String id){require(id,"query",false);return mapper.applications(id).stream().map(apps::detail).toList();}
    /** 正式本机API渠道登记；不是准备状态或READY状态的别名。 */
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject publish(String preparationId){return publish(preparationId,100);}
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public JSONObject publish(String preparationId,int rateLimitPerMinute){
        if(rateLimitPerMinute<1 || rateLimitPerMinute>1000000)throw new ServiceException("API每分钟限额须为1至1000000",400);
        var preview=preparationService.detail(preparationId);long actor=access.requirePermission("paiflow:publication:create");long space=preview.getLongValue("spaceId");access.requireSpace(space,"paiflow:publication:create",3,true);
        var app=applications.lock(preview.getString("applicationId"));var prepared=preparations.lock(preparationId);
        if(prepared==null || !"API".equals(prepared.getChannel()) || !"PENDING".equals(prepared.getState()) || !Objects.equals(prepared.getOwnerUserId(),actor) || app==null || app.getDeleted()!=0 || !"READY".equals(app.getState()) || !Objects.equals(app.getRevision(),prepared.getApplicationRevision()) || !Objects.equals(app.getWorkflowVersionId(),prepared.getWorkflowVersionId()))throw new ServiceException("API发布准备或应用固定版本已经失效",409);
        if(readiness==null)throw new ServiceException("API发布的当前资源预检尚未装配",503);readiness.verify(prepared,app);
        access.requireSpace(space,"paiflow:publication:create",3,false);mapper.publish(app.getId(),preparationId,app.getWorkflowVersionId(),app.getRevision(),actor,rateLimitPerMinute,new Date());
        var saved=mapper.publication(app.getId());if(saved==null)throw new ServiceException("API渠道登记回读失败",500);
        return JSONObject.of("applicationId",app.getId(),"workflowVersionId",app.getWorkflowVersionId(),"state","ACTIVE","channel","API","rateLimitPerMinute",rateLimitPerMinute,"endpoint","/paiflow/public/applications/"+app.getId()+"/invoke");
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public void unpublish(String application){var app=apps.detail(application);access.requireSpace(app.getLongValue("spaceId"),"paiflow:publication:edit",3,true);mapper.unpublish(application,access.requirePermission("paiflow:publication:edit"));}
    /** 仅为受限公开invoke路由提供认证候选；最终事务再次核散列、绑定、发布、现行权限和额度。 */
    public ApiKeyRecord authenticate(String token){if(token==null || !token.matches("pf_[A-Za-z0-9_-]{43}"))throw new ServiceException("调用密钥无效",401);var row=mapper.byHash(hash(token));active(row);return row;}
    /** invoke所需的固定输入输出发现；只读、不消耗运行额度，不返回账户/密钥或其他应用。 */
    @Transactional(readOnly=true,isolation=Isolation.READ_COMMITTED)
    public com.ruoyi.paiflow.domain.ApplicationRecord authorizedDescription(String token) {
        var key=authenticate(token);long owner=access.requirePermission(permission("run"));if(!Objects.equals(key.getOwnerUserId(),owner))throw new ServiceException("调用凭据与当前主体不符",403);
        access.requireSpace(key.getSpaceId(),permission("run"),3,false);var bound=mapper.applications(key.getId());if(bound.size()!=1)throw new ServiceException("调用密钥必须固定绑定一个应用",403);
        var app=applications.find(bound.get(0));
        if(app==null || app.getDeleted()!=0 || !"READY".equals(app.getState()) || !Objects.equals(app.getOwnerUserId(),owner) || !Objects.equals(app.getSpaceId(),key.getSpaceId()) || app.getWorkflowVersionId()==null || !mapper.bound(key.getId(),app.getId(),app.getWorkflowVersionId()))throw new ServiceException("固定应用不可调用",409);
        var publication=mapper.publication(app.getId());if(publication==null || !numberEquals(publication.get("workflowVersionId"),app.getWorkflowVersionId()) || !numberEquals(publication.get("applicationRevision"),app.getRevision()))throw new ServiceException("固定应用尚未正式发布到API",409);
        long now=System.currentTimeMillis();boolean reset=key.getWindowStartedAt()!=null && now-key.getWindowStartedAt().getTime()>=Math.multiplyExact(key.getWindowSeconds(),1000L);
        if(key.getRequestLimit()<1 || !reset && key.getUsedRequests()>=key.getRequestLimit())throw new ServiceException("调用请求额度已用尽",429);
        access.requireSpace(key.getSpaceId(),permission("run"),3,false);return app;
    }
    @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
    public RunService.View invoke(String token,String application,String requestKey,JSONObject input,int timeout){
        var before=authenticate(token);long owner=access.requirePermission(permission("run"));if(!Objects.equals(before.getOwnerUserId(),owner))throw new ServiceException("调用凭据与当前主体不符",403);
        access.requireSpace(before.getSpaceId(),permission("run"),3,true);var app=applications.lock(application);var key=mapper.lock(before.getId());active(key);
        if(!MessageDigest.isEqual(key.getTokenHash().getBytes(StandardCharsets.US_ASCII),hash(token).getBytes(StandardCharsets.US_ASCII)) || !Objects.equals(key.getOwnerUserId(),owner))throw new ServiceException("调用凭据已变化",403);
        if(app==null || app.getDeleted()!=0 || !Objects.equals(app.getOwnerUserId(),owner) || !Objects.equals(app.getSpaceId(),key.getSpaceId()) || !"READY".equals(app.getState()))throw new ServiceException("应用不可调用",409);
        if(app.getWorkflowVersionId()==null || !mapper.bound(key.getId(),application,app.getWorkflowVersionId()))throw new ServiceException("调用凭据不允许该应用固定版本",403);
        var publication=mapper.publication(application);
        if(publication==null || !numberEquals(publication.get("workflowVersionId"),app.getWorkflowVersionId()) || !numberEquals(publication.get("applicationRevision"),app.getRevision()))throw new ServiceException("该固定版本未正式发布到API渠道",409);
        if(requestKey==null || !requestKey.matches("[A-Za-z0-9_-]{8,128}"))throw new ServiceException("调用需要8至128位幂等标识",400);
        String requestHash=RunJsonBoundary.hashFull(JSONObject.of("applicationId",application,"input",input,"timeout",timeout,"workflowVersionId",app.getWorkflowVersionId()));var old=mapper.request(key.getId(),requestKey);
        if(old!=null && !Objects.equals(old.get("requestHash"),requestHash))throw new ServiceException("调用幂等标识已用于不同请求",409);
        if(old==null){var now=new Date();if(key.getWindowStartedAt()==null || now.getTime()-key.getWindowStartedAt().getTime()>=Math.multiplyExact(key.getWindowSeconds(),1000L))mapper.resetWindow(key.getId(),now);if(mapper.consume(key.getId(),now)!=1)throw new ServiceException("调用请求额度已用尽",429);if(mapper.consumePublication(application,now,new Date(now.getTime()-60000))!=1)throw new ServiceException("应用API每分钟限额已用尽",429);}
        String internal="api_"+hash(key.getId()+":"+requestKey);var run=apps.invoke(application,app.getRevision(),input,internal,timeout);
        if(old==null){if(mapper.link(key.getId(),application,requestKey,requestHash,run.runId())!=1)throw new ServiceException("调用与额度关联保存失败",500);}
        else if(!Objects.equals(old.get("runId"),run.runId()))throw new ServiceException("调用运行关联不一致",409);
        access.requireSpace(key.getSpaceId(),permission("run"),3,false);return run;
    }
    private ApiKeyRecord require(String id,String operation,boolean lock){var row=mapper.find(id);own(row,operation);access.requireSpace(row.getSpaceId(),permission(operation),3,lock);if(lock){row=mapper.lock(id);own(row,operation);}return row;}
    private void own(ApiKeyRecord row,String operation){long owner=access.requirePermission(permission(operation));if(row==null || !Objects.equals(row.getOwnerUserId(),owner))throw new ServiceException("调用密钥不存在或不可访问",404);}
    private static void active(ApiKeyRecord row){if(row==null || !"ACTIVE".equals(row.getState()) || row.getExpiresAt()!=null && !row.getExpiresAt().after(new Date()))throw new ServiceException("调用密钥无效、已撤销或已到期",401);}
    private static String permission(String operation){return "paiflow:application:"+operation;}
    private static void revision(ApiKeyRecord row,long expected){if(row.getRevision()==null || row.getRevision()!=expected)throw new ServiceException("调用密钥版本已变化",409);}
    static String token(){byte[] random=new byte[32];RANDOM.nextBytes(random);return "pf_"+Base64.getUrlEncoder().withoutPadding().encodeToString(random);}
    static String hash(String value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}}
    private static long nonnegative(Object value,String field){long result=AgentService.number(value,field,false);if(result<0)throw new ServiceException(field+"不能为负数",400);return result;}
    private static String text(String value,int max,boolean required){if(required && (value==null || value.isBlank()) || value!=null && value.length()>max)throw new ServiceException("密钥名称或说明长度无效",400);return value;}
    private static boolean numberEquals(Object left,Long right){return left instanceof Number number && right!=null && number.longValue()==right;}
    static JSONObject view(ApiKeyRecord row){if(row==null)throw new ServiceException("密钥读取失败",500);return JSONObject.of("id",row.getId(),"keyId",row.getId(),"name",row.getName(),"desc",row.getDescription(),"key",row.getTokenPrefix()+"…","state",row.getState(),"revision",row.getRevision(),"requestLimit",row.getRequestLimit(),"usedRequests",row.getUsedRequests(),"windowSeconds",row.getWindowSeconds(),"windowStartedAt",row.getWindowStartedAt(),"expiresAt",row.getExpiresAt(),"createTime",row.getCreateTime(),"credentialDisclosure","masked","scope","application.invoke");}
}
