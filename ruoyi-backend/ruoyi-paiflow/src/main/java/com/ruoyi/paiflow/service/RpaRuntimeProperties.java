package com.ruoyi.paiflow.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 固定 RPA 平台及托管用途；浏览器不能提交任意出口或直接读取密钥。 */
@Component
@ConfigurationProperties(prefix="paiflow.rpa")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class RpaRuntimeProperties {
    private List<Profile> profiles = new ArrayList<>();
    public List<Profile> getProfiles(){return profiles;}
    public void setProfiles(List<Profile> value){profiles=value==null?new ArrayList<>():value;}
    public static class Profile {
        private long platformId;
        private boolean enabled,directoryAllowed,executionAllowed,debugAllowed;
        private String name,category,endpoint,credentialRef,secretAlias,secretProvider,executionEndpoint,stopEndpoint;
        private int timeoutSeconds=1800,maxCalls=1,debugDailyLimit=100;
        public boolean isDebugAllowed(){return debugAllowed;} public void setDebugAllowed(boolean v){debugAllowed=v;}
        public int getDebugDailyLimit(){return debugDailyLimit;} public void setDebugDailyLimit(int v){debugDailyLimit=v;}
        private List<String> allowedProjectIds=new ArrayList<>(),allowedExecPositions=new ArrayList<>(List.of("EXECUTOR"));
        public boolean isExecutionAllowed(){return executionAllowed;} public void setExecutionAllowed(boolean v){executionAllowed=v;}
        public String getExecutionEndpoint(){return executionEndpoint;} public void setExecutionEndpoint(String v){executionEndpoint=v;}
        public String getStopEndpoint(){return stopEndpoint;} public void setStopEndpoint(String v){stopEndpoint=v;}
        public int getTimeoutSeconds(){return timeoutSeconds;} public void setTimeoutSeconds(int v){timeoutSeconds=v;}
        public int getMaxCalls(){return maxCalls;} public void setMaxCalls(int v){maxCalls=v;}
        public List<String> getAllowedProjectIds(){return allowedProjectIds;} public void setAllowedProjectIds(List<String> v){allowedProjectIds=v==null?new ArrayList<>():v;}
        public List<String> getAllowedExecPositions(){return allowedExecPositions;} public void setAllowedExecPositions(List<String> v){allowedExecPositions=v==null?new ArrayList<>():v;}
        private List<Long> allowedUserIds=new ArrayList<>(),allowedSpaceIds=new ArrayList<>();
        private List<String> allowedAddresses=new ArrayList<>();
        public long getPlatformId(){return platformId;} public void setPlatformId(long v){platformId=v;}
        public boolean isEnabled(){return enabled;} public void setEnabled(boolean v){enabled=v;}
        public boolean isDirectoryAllowed(){return directoryAllowed;} public void setDirectoryAllowed(boolean v){directoryAllowed=v;}
        public String getName(){return name;} public void setName(String v){name=v;}
        public String getCategory(){return category;} public void setCategory(String v){category=v;}
        public String getEndpoint(){return endpoint;} public void setEndpoint(String v){endpoint=v;}
        public String getCredentialRef(){return credentialRef;} public void setCredentialRef(String v){credentialRef=v;}
        public String getSecretAlias(){return secretAlias;} public void setSecretAlias(String v){secretAlias=v;}
        public String getSecretProvider(){return secretProvider;} public void setSecretProvider(String v){secretProvider=v;}
        public List<Long> getAllowedUserIds(){return allowedUserIds;} public void setAllowedUserIds(List<Long> v){allowedUserIds=v==null?new ArrayList<>():v;}
        public List<Long> getAllowedSpaceIds(){return allowedSpaceIds;} public void setAllowedSpaceIds(List<Long> v){allowedSpaceIds=v==null?new ArrayList<>():v;}
        public List<String> getAllowedAddresses(){return allowedAddresses;} public void setAllowedAddresses(List<String> v){allowedAddresses=v==null?new ArrayList<>():v;}
    }
}
