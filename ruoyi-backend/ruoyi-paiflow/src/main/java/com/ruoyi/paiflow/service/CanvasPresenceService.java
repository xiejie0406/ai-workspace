package com.ruoyi.paiflow.service;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;
/** 每次消息回读原若依登录会话及当前账号/菜单/空间权限；不接受请求UID。 */
@Service @ConditionalOnProperty(prefix="paiflow",name={"enabled","canvas-presence.enabled"},havingValue="true")
public class CanvasPresenceService {
 public record Binding(long owner,String platformSession,long space,String flow){@Override public String toString(){return "画布在线会话[私有]";}}
 private final IdentityMappingService identities;private final DefaultPersonalSpaceService defaults;private final WorkflowService workflows;private final PlatformExecutionIdentity execution;private final RedisCache cache;private final CanvasPresenceStore presence;
 public CanvasPresenceService(IdentityMappingService identities,DefaultPersonalSpaceService defaults,WorkflowService workflows,PlatformExecutionIdentity execution,RedisCache cache,CanvasPresenceStore presence){this.identities=identities;this.defaults=defaults;this.workflows=workflows;this.execution=execution;this.cache=cache;this.presence=presence;}
 public Binding bind(String header,String echo,String flow){if(flow==null||flow.isBlank()||flow.length()>128)throw error("画布工作流标识无效",400);var login=identities.current();if(login.getToken()==null||login.getToken().isBlank()||login.getExpireTime()==null||login.getExpireTime()<=System.currentTimeMillis())throw error("画布连接须使用当前若依登录会话",401);var selection=defaults.select(header,echo,"paiflow:workflow:query");Long space=defaults.existing(selection,"paiflow:workflow:query");if(space==null)throw error("画布空间不存在",404);workflows.requireFlow(flow,space,"paiflow:workflow:query",3,false);return new Binding(login.getUserId(),login.getToken(),space,flow);}
 private <T>T current(Binding binding,Supplier<T> action){LoginUser login=cache.getCacheObject(CacheConstants.LOGIN_TOKEN_KEY+binding.platformSession());if(login==null||!Objects.equals(login.getUserId(),binding.owner())||!Objects.equals(login.getToken(),binding.platformSession())||login.getExpireTime()==null||login.getExpireTime()<=System.currentTimeMillis())throw error("画布登录已过期或撤销",401);return execution.asUser(binding.owner(),()->{workflows.requireFlow(binding.flow(),binding.space(),"paiflow:workflow:query",3,false);return action.get();});}
 public long enter(Binding binding,String connection){return current(binding,()->presence.touch(binding.space(),binding.flow(),binding.owner(),connection));}
 public String message(Binding binding,String connection,String message){if(message==null||message.length()>128)throw error("画布心跳帧过长",413);return current(binding,()->{if("ping".equals(message)){presence.touch(binding.space(),binding.flow(),binding.owner(),connection);return "pong";}return Long.toString(presence.count(binding.space(),binding.flow()));});}
 public void leave(Binding binding,String connection){presence.remove(binding.space(),binding.flow(),binding.owner(),connection);}
}
