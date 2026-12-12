package com.ruoyi.paiflow.service;
import java.util.*;import org.springframework.stereotype.Component;import org.springframework.boot.context.properties.ConfigurationProperties;
/** 精确已保存工具版本→受控本地挑战构造端口；默认没有批准项或Provider实现。 */
@Component @ConfigurationProperties(prefix="paiflow.plugin-authorization")
public class PluginAuthorizationProperties {
 private List<Profile> profiles=new ArrayList<>();public List<Profile> getProfiles(){return profiles;}public void setProfiles(List<Profile> v){profiles=v==null?new ArrayList<>():v;}
 public static class Profile {private boolean enabled;private long toolId,revision;private String version,configurationHash,portId,authorizationEndpoint,secretAlias,providerCode;private List<Long> allowedUserIds=new ArrayList<>(),allowedSpaceIds=new ArrayList<>();
 public boolean isEnabled(){return enabled;}public void setEnabled(boolean v){enabled=v;}public long getToolId(){return toolId;}public void setToolId(long v){toolId=v;}public long getRevision(){return revision;}public void setRevision(long v){revision=v;}
 public String getVersion(){return version;}public void setVersion(String v){version=v;}public String getConfigurationHash(){return configurationHash;}public void setConfigurationHash(String v){configurationHash=v;}public String getPortId(){return portId;}public void setPortId(String v){portId=v;}
 public String getAuthorizationEndpoint(){return authorizationEndpoint;}public void setAuthorizationEndpoint(String v){authorizationEndpoint=v;}public String getSecretAlias(){return secretAlias;}public void setSecretAlias(String v){secretAlias=v;}public String getProviderCode(){return providerCode;}public void setProviderCode(String v){providerCode=v;}
 public List<Long> getAllowedUserIds(){return allowedUserIds;}public void setAllowedUserIds(List<Long> v){allowedUserIds=v==null?new ArrayList<>():v;}public List<Long> getAllowedSpaceIds(){return allowedSpaceIds;}public void setAllowedSpaceIds(List<Long> v){allowedSpaceIds=v==null?new ArrayList<>():v;}
 }
}
