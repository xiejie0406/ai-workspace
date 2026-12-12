package com.ruoyi.paiflow.service;
import java.util.*;
import org.springframework.stereotype.Component;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
/** 运维显式批准的辅助用途→固定应用；不复制原私有模型地址或授予费用许可。 */
@Component
@ConfigurationProperties(prefix="paiflow.prompt-assist")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class PromptAssistProperties {
 private List<Profile> profiles=new ArrayList<>();
 public List<Profile> getProfiles(){return profiles;}public void setProfiles(List<Profile> v){profiles=v==null?new ArrayList<>():v;}
 public static class Profile {
  private String purpose,applicationId,imageProtocol,imageAppId;private long applicationRevision,workflowVersionId;private boolean enabled;
  private List<Long> allowedUserIds=new ArrayList<>(),allowedSpaceIds=new ArrayList<>();
  public String getImageProtocol(){return imageProtocol;}public void setImageProtocol(String v){imageProtocol=v;}
  public String getImageAppId(){return imageAppId;}public void setImageAppId(String v){imageAppId=v;}
  public String getPurpose(){return purpose;}public void setPurpose(String v){purpose=v;}
  public String getApplicationId(){return applicationId;}public void setApplicationId(String v){applicationId=v;}
  public long getApplicationRevision(){return applicationRevision;}public void setApplicationRevision(long v){applicationRevision=v;}
  public long getWorkflowVersionId(){return workflowVersionId;}public void setWorkflowVersionId(long v){workflowVersionId=v;}
  public boolean isEnabled(){return enabled;}public void setEnabled(boolean v){enabled=v;}
  public List<Long> getAllowedUserIds(){return allowedUserIds;}public void setAllowedUserIds(List<Long> v){allowedUserIds=v==null?new ArrayList<>():v;}
  public List<Long> getAllowedSpaceIds(){return allowedSpaceIds;}public void setAllowedSpaceIds(List<Long> v){allowedSpaceIds=v==null?new ArrayList<>():v;}
 }
}
