package com.ruoyi.paiflow.service;
import java.util.*;import org.springframework.stereotype.Component;import org.springframework.boot.context.properties.ConfigurationProperties;import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
/** 仅批准原讯飞RTASR浏览器握手签名，不开启其他项目账号或任意WebSocket。 */
@Component @ConfigurationProperties(prefix="paiflow.voice-signing") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class VoiceSigningProperties {
 private List<Profile> profiles=new ArrayList<>();public List<Profile> getProfiles(){return profiles;}public void setProfiles(List<Profile> p){profiles=p==null?new ArrayList<>():p;}
 public static class Profile {private boolean enabled,signingAllowed;private String appId,secretAlias;private int maximumPerDay=100;private List<Long> allowedUserIds=new ArrayList<>(),allowedSpaceIds=new ArrayList<>();
 public boolean isEnabled(){return enabled;}public void setEnabled(boolean v){enabled=v;}public boolean isSigningAllowed(){return signingAllowed;}public void setSigningAllowed(boolean v){signingAllowed=v;}
 public String getAppId(){return appId;}public void setAppId(String v){appId=v;}public String getSecretAlias(){return secretAlias;}public void setSecretAlias(String v){secretAlias=v;}
 public int getMaximumPerDay(){return maximumPerDay;}public void setMaximumPerDay(int v){maximumPerDay=v;}
 public List<Long> getAllowedUserIds(){return allowedUserIds;}public void setAllowedUserIds(List<Long> v){allowedUserIds=v==null?new ArrayList<>():v;}
 public List<Long> getAllowedSpaceIds(){return allowedSpaceIds;}public void setAllowedSpaceIds(List<Long> v){allowedSpaceIds=v==null?new ArrayList<>():v;}
 }
}
