package com.ruoyi.paiflow.service;
import java.util.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
/** 专业RAG原服务的固定部署用途；不从画布或Worker接收URL/凭据。 */
@Component @ConfigurationProperties(prefix="paiflow.knowledge-pro")
public class KnowledgeProRuntimeProperties {
 private boolean enabled,debugAllowed;private String endpoint,stopEndpoint,secretAlias,secretProvider="knowledge-pro";
 private List<String> allowedAddresses=new ArrayList<>(),allowedProviders=new ArrayList<>(List.of("AIUI-RAG2","CBG-RAG"));
 private List<Long> allowedUserIds=new ArrayList<>(),allowedSpaceIds=new ArrayList<>(),allowedModelIds=new ArrayList<>();
 private int timeoutSeconds=300,maxTokens=8192,maxCalls=8;
 public boolean isDebugAllowed(){return debugAllowed;}public void setDebugAllowed(boolean value){debugAllowed=value;}
 public boolean isEnabled(){return enabled;}public void setEnabled(boolean v){enabled=v;}
 public String getEndpoint(){return endpoint;}public void setEndpoint(String v){endpoint=v;}public String getStopEndpoint(){return stopEndpoint;}public void setStopEndpoint(String v){stopEndpoint=v;}
 public String getSecretAlias(){return secretAlias;}public void setSecretAlias(String v){secretAlias=v;}public String getSecretProvider(){return secretProvider;}public void setSecretProvider(String v){secretProvider=v;}
 public List<String> getAllowedAddresses(){return allowedAddresses;}public void setAllowedAddresses(List<String> v){allowedAddresses=v;}public List<String> getAllowedProviders(){return allowedProviders;}public void setAllowedProviders(List<String> v){allowedProviders=v;}
 public List<Long> getAllowedUserIds(){return allowedUserIds;}public void setAllowedUserIds(List<Long> v){allowedUserIds=v;}public List<Long> getAllowedSpaceIds(){return allowedSpaceIds;}public void setAllowedSpaceIds(List<Long> v){allowedSpaceIds=v;}public List<Long> getAllowedModelIds(){return allowedModelIds;}public void setAllowedModelIds(List<Long> v){allowedModelIds=v;}
 public int getTimeoutSeconds(){return timeoutSeconds;}public void setTimeoutSeconds(int v){timeoutSeconds=v;}public int getMaxTokens(){return maxTokens;}public void setMaxTokens(int v){maxTokens=v;}public int getMaxCalls(){return maxCalls;}public void setMaxCalls(int v){maxCalls=v;}
}
