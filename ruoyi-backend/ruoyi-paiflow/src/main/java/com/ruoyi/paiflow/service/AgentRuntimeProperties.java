package com.ruoyi.paiflow.service;
import java.util.*;
import org.springframework.stereotype.Component;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
/** 原Agent compute-only执行用途；固定模型和每项依赖版本须由中心批准，默认不执行。 */
@Component @ConfigurationProperties(prefix="paiflow.agent-runtime") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class AgentRuntimeProperties {
 private List<Profile> profiles=new ArrayList<>();public List<Profile> getProfiles(){return profiles;}public void setProfiles(List<Profile> value){profiles=value==null?new ArrayList<>():value;}
 public static class Profile {
  private String executionMode="remote-original";public String getExecutionMode(){return executionMode;}public void setExecutionMode(String value){executionMode=value;}
  private int maxSteps=128,maxModelCalls=32;public int getMaxSteps(){return maxSteps;}public void setMaxSteps(int value){maxSteps=value;}public int getMaxModelCalls(){return maxModelCalls;}public void setMaxModelCalls(int value){maxModelCalls=value;}
  private com.alibaba.fastjson2.JSONObject agentModelOptions;public com.alibaba.fastjson2.JSONObject getAgentModelOptions(){return agentModelOptions;}public void setAgentModelOptions(com.alibaba.fastjson2.JSONObject value){agentModelOptions=value;}
  private String consumerAppId;public String getConsumerAppId(){return consumerAppId;}public void setConsumerAppId(String value){consumerAppId=value;}
  private String id;
  public String getId(){return id;}public void setId(String value){id=value;}
  private String endpoint;
  public String getEndpoint(){return endpoint;}public void setEndpoint(String value){endpoint=value;}
  private String stopEndpoint;
  public String getStopEndpoint(){return stopEndpoint;}public void setStopEndpoint(String value){stopEndpoint=value;}
  private String secretAlias;
  public String getSecretAlias(){return secretAlias;}public void setSecretAlias(String value){secretAlias=value;}
  private String secretProvider;
  public String getSecretProvider(){return secretProvider;}public void setSecretProvider(String value){secretProvider=value;}
  private String modelSourceFingerprint;
  public String getModelSourceFingerprint(){return modelSourceFingerprint;}public void setModelSourceFingerprint(String value){modelSourceFingerprint=value;}
  private long modelId=0;
  public long getModelId(){return modelId;}public void setModelId(long value){modelId=value;}
  private boolean enabled=false;
  public boolean isEnabled(){return enabled;}public void setEnabled(boolean value){enabled=value;}
  private boolean executionAllowed=false;
  public boolean isExecutionAllowed(){return executionAllowed;}public void setExecutionAllowed(boolean value){executionAllowed=value;}
  private boolean debugAllowed=false;
  public boolean isDebugAllowed(){return debugAllowed;}public void setDebugAllowed(boolean value){debugAllowed=value;}
  private int timeoutSeconds=300;
  public int getTimeoutSeconds(){return timeoutSeconds;}public void setTimeoutSeconds(int value){timeoutSeconds=value;}
  private int maxCalls=1;
  public int getMaxCalls(){return maxCalls;}public void setMaxCalls(int value){maxCalls=value;}
  private int maxLoopCount=30;
  public int getMaxLoopCount(){return maxLoopCount;}public void setMaxLoopCount(int value){maxLoopCount=value;}
  private List<Long> allowedUserIds=new ArrayList<>();
  public List<Long> getAllowedUserIds(){return allowedUserIds;}public void setAllowedUserIds(List<Long> value){allowedUserIds=value;}
  private List<Long> allowedSpaceIds=new ArrayList<>();
  public List<Long> getAllowedSpaceIds(){return allowedSpaceIds;}public void setAllowedSpaceIds(List<Long> value){allowedSpaceIds=value;}
  private List<String> allowedAddresses=new ArrayList<>();
  public List<String> getAllowedAddresses(){return allowedAddresses;}public void setAllowedAddresses(List<String> value){allowedAddresses=value;}
  private Map<String,String> delegatedResourceVersions=new LinkedHashMap<>();
  public Map<String,String> getDelegatedResourceVersions(){return delegatedResourceVersions;}public void setDelegatedResourceVersions(Map<String,String> value){delegatedResourceVersions=value;}
 }
}
