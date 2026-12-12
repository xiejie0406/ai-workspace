package com.ruoyi.paiflow.service;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
/** 微信第三方平台使用已托管用途；默认无配置且不允许预授权外呼。 */
@Component
@ConfigurationProperties(prefix="paiflow.wechat")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class WechatRuntimeProperties {
    private List<Profile> profiles=new ArrayList<>();
    public List<Profile> getProfiles(){return profiles;}public void setProfiles(List<Profile> value){profiles=value==null?new ArrayList<>():value;}
    public static class Profile {
        private boolean enabled,authorizationAllowed,callbackAllowed;
        public boolean isCallbackAllowed(){return callbackAllowed;}public void setCallbackAllowed(boolean v){callbackAllowed=v;}
        private String componentAppId,secretAlias,secretProvider,redirectUrl;
        private List<Long> allowedUserIds=new ArrayList<>(),allowedSpaceIds=new ArrayList<>();
        private List<String> allowedAuthorizerAppIds=new ArrayList<>(),allowedAddresses=new ArrayList<>();
        public boolean isEnabled(){return enabled;}public void setEnabled(boolean v){enabled=v;}
        public boolean isAuthorizationAllowed(){return authorizationAllowed;}public void setAuthorizationAllowed(boolean v){authorizationAllowed=v;}
        public String getComponentAppId(){return componentAppId;}public void setComponentAppId(String v){componentAppId=v;}
        public String getSecretAlias(){return secretAlias;}public void setSecretAlias(String v){secretAlias=v;}
        public String getSecretProvider(){return secretProvider;}public void setSecretProvider(String v){secretProvider=v;}
        public String getRedirectUrl(){return redirectUrl;}public void setRedirectUrl(String v){redirectUrl=v;}
        public List<Long> getAllowedUserIds(){return allowedUserIds;}public void setAllowedUserIds(List<Long> v){allowedUserIds=v==null?new ArrayList<>():v;}
        public List<Long> getAllowedSpaceIds(){return allowedSpaceIds;}public void setAllowedSpaceIds(List<Long> v){allowedSpaceIds=v==null?new ArrayList<>():v;}
        public List<String> getAllowedAuthorizerAppIds(){return allowedAuthorizerAppIds;}public void setAllowedAuthorizerAppIds(List<String> v){allowedAuthorizerAppIds=v==null?new ArrayList<>():v;}
        public List<String> getAllowedAddresses(){return allowedAddresses;}public void setAllowedAddresses(List<String> v){allowedAddresses=v==null?new ArrayList<>():v;}
    }
}
