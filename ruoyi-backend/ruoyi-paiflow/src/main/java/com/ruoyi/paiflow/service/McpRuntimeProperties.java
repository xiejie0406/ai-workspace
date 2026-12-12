package com.ruoyi.paiflow.service;

import java.util.*;
import org.springframework.stereotype.Component;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/** 运维批准的MCP目录与Link网关，浏览器只能引用，不提供出口或凭据。 */
@Component
@ConfigurationProperties(prefix="paiflow.mcp")
@ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class McpRuntimeProperties {
    private List<Profile> profiles=new ArrayList<>();
    public List<Profile> getProfiles(){return profiles;}
    public void setProfiles(List<Profile> value){profiles=value==null?new ArrayList<>():value;}
    public static class Profile {
        private String serverId,categoryId,serverUrl,gatewayUrl,catalogJson,catalogResource,secretAlias,secretProvider;
        private boolean enabled,invocationAllowed;
        private List<Long> allowedUserIds=new ArrayList<>(),allowedSpaceIds=new ArrayList<>();
        private List<String> allowedAddresses=new ArrayList<>(),readOnlyTools=new ArrayList<>();
        public String getServerId(){return serverId;} public void setServerId(String v){serverId=v;}
        public String getCategoryId(){return categoryId;} public void setCategoryId(String v){categoryId=v;}
        public String getServerUrl(){return serverUrl;} public void setServerUrl(String v){serverUrl=v;}
        public String getGatewayUrl(){return gatewayUrl;} public void setGatewayUrl(String v){gatewayUrl=v;}
        public String getCatalogJson(){return catalogJson;} public void setCatalogJson(String v){catalogJson=v;}
        public String getCatalogResource(){return catalogResource;} public void setCatalogResource(String v){catalogResource=v;}
        public String getSecretAlias(){return secretAlias;} public void setSecretAlias(String v){secretAlias=v;}
        public String getSecretProvider(){return secretProvider;} public void setSecretProvider(String v){secretProvider=v;}
        public boolean isEnabled(){return enabled;} public void setEnabled(boolean v){enabled=v;}
        public boolean isInvocationAllowed(){return invocationAllowed;} public void setInvocationAllowed(boolean v){invocationAllowed=v;}
        public List<Long> getAllowedUserIds(){return allowedUserIds;} public void setAllowedUserIds(List<Long> v){allowedUserIds=v==null?new ArrayList<>():v;}
        public List<Long> getAllowedSpaceIds(){return allowedSpaceIds;} public void setAllowedSpaceIds(List<Long> v){allowedSpaceIds=v==null?new ArrayList<>():v;}
        public List<String> getAllowedAddresses(){return allowedAddresses;} public void setAllowedAddresses(List<String> v){allowedAddresses=v==null?new ArrayList<>():v;}
        public List<String> getReadOnlyTools(){return readOnlyTools;} public void setReadOnlyTools(List<String> v){readOnlyTools=v==null?new ArrayList<>():v;}
    }
}
