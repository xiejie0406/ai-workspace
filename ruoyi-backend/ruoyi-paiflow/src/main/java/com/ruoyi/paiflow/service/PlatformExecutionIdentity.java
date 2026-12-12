package com.ruoyi.paiflow.service;

import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.framework.web.service.UserDetailsServiceImpl;
import com.ruoyi.system.service.ISysUserService;
import java.util.Objects;
import java.util.function.Supplier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/** 只供已核验凭据/锁定父Run/已验签回调的中心入口使用；不提供HTTP身份切换或全局Bearer。 */
@Service
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class PlatformExecutionIdentity {
    private final ISysUserService users;private final UserDetailsServiceImpl details;
    public PlatformExecutionIdentity(ISysUserService users,UserDetailsServiceImpl details){this.users=users;this.details=details;}
    public <T> T asUser(long owner,Supplier<T> action){
        if(owner<1)throw new ServiceException("中心执行主体无效",401);
        var user=users.selectUserById(owner);
        if(user==null || !Objects.equals(user.getUserId(),owner) || !"0".equals(user.getDelFlag()) || !"0".equals(user.getStatus()))throw new ServiceException("执行主体所属平台账号不可用",401);
        // 密钥/受控任务已单独鉴权，不能误入需要密码的loadUserByUsername入口。
        var loaded=details.createLoginUser(user);
        if(!(loaded instanceof LoginUser login) || !Objects.equals(login.getUserId(),owner) || login.getUser()==null || !Objects.equals(login.getUser().getUserId(),owner) || !"0".equals(login.getUser().getDelFlag()) || !"0".equals(login.getUser().getStatus()))throw new ServiceException("中心执行的平台主体已变化",401);
        var previous=SecurityContextHolder.getContext();var local=SecurityContextHolder.createEmptyContext();
        local.setAuthentication(new UsernamePasswordAuthenticationToken(login,null,login.getAuthorities()));
        var previousAttributes=RequestContextHolder.getRequestAttributes();
        var attributes=previousAttributes==null?new InternalPermissionAttributes():previousAttributes;
        var previousPermission=previousAttributes==null?null:previousAttributes.getAttribute(InternalPermissionAttributes.NAME,RequestAttributes.SCOPE_REQUEST);
        try{SecurityContextHolder.setContext(local);if(previousAttributes==null)RequestContextHolder.setRequestAttributes(attributes);return action.get();}
        finally{SecurityContextHolder.setContext(previous);if(previousAttributes==null){RequestContextHolder.resetRequestAttributes();((InternalPermissionAttributes)attributes).clear();}else{if(previousPermission==null)previousAttributes.removeAttribute(InternalPermissionAttributes.NAME,RequestAttributes.SCOPE_REQUEST);else previousAttributes.setAttribute(InternalPermissionAttributes.NAME,previousPermission,RequestAttributes.SCOPE_REQUEST);RequestContextHolder.setRequestAttributes(previousAttributes);}}
    }
    /** 原PermissionContextHolder只使用请求范围的PERMISSION_CONTEXT；这里不伪造HTTP、会话或Bearer。 */
    private static final class InternalPermissionAttributes implements RequestAttributes {
        private static final String NAME="PERMISSION_CONTEXT";private Object permission;
        private static void requestScope(int scope){if(scope!=SCOPE_REQUEST)throw new IllegalStateException("中心后台权限作用域不提供会话");}
        public Object getAttribute(String name,int scope){requestScope(scope);return NAME.equals(name)?permission:null;}
        public void setAttribute(String name,Object value,int scope){requestScope(scope);if(!NAME.equals(name)||!(value instanceof String))throw new IllegalStateException("中心后台仅承载原平台权限上下文");permission=value;}
        public void removeAttribute(String name,int scope){requestScope(scope);if(NAME.equals(name))permission=null;}
        public String[] getAttributeNames(int scope){requestScope(scope);return permission==null?new String[0]:new String[]{NAME};}
        public void registerDestructionCallback(String name,Runnable callback,int scope){throw new IllegalStateException("中心后台权限作用域不提供请求生命周期");}
        public Object resolveReference(String key){return null;}
        public String getSessionId(){throw new IllegalStateException("中心后台权限作用域不提供会话");}
        public Object getSessionMutex(){throw new IllegalStateException("中心后台权限作用域不提供会话");}
        void clear(){permission=null;}

    }
}
