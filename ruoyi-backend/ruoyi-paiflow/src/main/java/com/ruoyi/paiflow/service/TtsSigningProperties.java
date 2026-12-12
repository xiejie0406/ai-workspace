package com.ruoyi.paiflow.service;
import java.util.*;import org.springframework.stereotype.Component;import org.springframework.boot.context.properties.ConfigurationProperties;import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
/** 原TTS握手签发批准项；默认关闭。批准的是应用握手能力，不是可校验的文本/声线副作用额度。 */
@Component @ConfigurationProperties(prefix="paiflow.tts-signing") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class TtsSigningProperties {
 private List<Profile> profiles=new ArrayList<>(); public List<Profile> getProfiles(){return profiles;}public void setProfiles(List<Profile> value){profiles=value==null?new ArrayList<>():value;}
 public static class Profile {
  private boolean enabled,signingAllowed;private String appId,apiKeyAlias,apiSecretAlias;private int maximumPerDay=100,maximumTextBytes=8000;private List<String> voices=new ArrayList<>();private List<Long> allowedUserIds=new ArrayList<>(),allowedSpaceIds=new ArrayList<>();
  public boolean isEnabled(){return enabled;}public void setEnabled(boolean v){enabled=v;}public boolean isSigningAllowed(){return signingAllowed;}public void setSigningAllowed(boolean v){signingAllowed=v;}
  public String getAppId(){return appId;}public void setAppId(String v){appId=v;}public String getApiKeyAlias(){return apiKeyAlias;}public void setApiKeyAlias(String v){apiKeyAlias=v;}public String getApiSecretAlias(){return apiSecretAlias;}public void setApiSecretAlias(String v){apiSecretAlias=v;}
  public int getMaximumPerDay(){return maximumPerDay;}public void setMaximumPerDay(int v){maximumPerDay=v;}public int getMaximumTextBytes(){return maximumTextBytes;}public void setMaximumTextBytes(int v){maximumTextBytes=v;}
  public List<String> getVoices(){return voices;}public void setVoices(List<String> v){voices=v==null?new ArrayList<>():v;}
  public List<Long> getAllowedUserIds(){return allowedUserIds;}public void setAllowedUserIds(List<Long> v){allowedUserIds=v==null?new ArrayList<>():v;}public List<Long> getAllowedSpaceIds(){return allowedSpaceIds;}public void setAllowedSpaceIds(List<Long> v){allowedSpaceIds=v==null?new ArrayList<>():v;}
 }
}
