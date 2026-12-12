package com.ruoyi.paiflow.service;
import java.util.*;import org.springframework.boot.context.properties.ConfigurationProperties;import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;import org.springframework.stereotype.Component;
/** 原环境发布端口显式批准的配置；没有默认出口/无限许可证或浏览器密钥。 */
@Component @ConfigurationProperties(prefix="paiflow.mcp-environment") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class McpEnvironmentProperties {
 private List<Profile> profiles=new ArrayList<>();public List<Profile> getProfiles(){return profiles;}public void setProfiles(List<Profile> value){profiles=value==null?new ArrayList<>():value;}
 public static class Reference {private String alias,provider;public String getAlias(){return alias;}public void setAlias(String v){alias=v;}public String getProvider(){return provider;}public void setProvider(String v){provider=v;}}
 public static class Profile {
  private boolean enabled,publishAllowed;private String serverId,shortenEndpoint,registerEndpoint,authorizeEndpoint,consumerAppId,recordId,name,description;private int licenseCount,licenseSeconds;private List<String> allowedAddresses=new ArrayList<>();private Map<String,Reference> parameters=new LinkedHashMap<>();private Reference gateway=new Reference();
  public boolean isEnabled(){return enabled;}public void setEnabled(boolean v){enabled=v;}public boolean isPublishAllowed(){return publishAllowed;}public void setPublishAllowed(boolean v){publishAllowed=v;}
  public String getServerId(){return serverId;}public void setServerId(String v){serverId=v;}public String getShortenEndpoint(){return shortenEndpoint;}public void setShortenEndpoint(String v){shortenEndpoint=v;}public String getRegisterEndpoint(){return registerEndpoint;}public void setRegisterEndpoint(String v){registerEndpoint=v;}public String getAuthorizeEndpoint(){return authorizeEndpoint;}public void setAuthorizeEndpoint(String v){authorizeEndpoint=v;}
  public String getConsumerAppId(){return consumerAppId;}public void setConsumerAppId(String v){consumerAppId=v;}public String getRecordId(){return recordId;}public void setRecordId(String v){recordId=v;}public String getName(){return name;}public void setName(String v){name=v;}public String getDescription(){return description;}public void setDescription(String v){description=v;}
  public int getLicenseCount(){return licenseCount;}public void setLicenseCount(int v){licenseCount=v;}public int getLicenseSeconds(){return licenseSeconds;}public void setLicenseSeconds(int v){licenseSeconds=v;}
  public List<String> getAllowedAddresses(){return allowedAddresses;}public void setAllowedAddresses(List<String> v){allowedAddresses=v==null?new ArrayList<>():v;}public Map<String,Reference> getParameters(){return parameters;}public void setParameters(Map<String,Reference> v){parameters=v==null?new LinkedHashMap<>():v;}public Reference getGateway(){return gateway;}public void setGateway(Reference v){gateway=v;}
 }
}
