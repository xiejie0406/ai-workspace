package com.ruoyi.paiflow.service;
import org.springframework.stereotype.Component;
import org.springframework.boot.context.properties.ConfigurationProperties;
/** 旧来源及密钥只从中心显式配置取得，没有上游固定密钥默认值。 */
@Component @ConfigurationProperties(prefix="paiflow.legacy-invitation")
public class LegacyInvitationProperties {
 private boolean enabled;private String sourceInstance,secretAlias,secretProvider;
 public boolean isEnabled(){return enabled;}public void setEnabled(boolean value){enabled=value;}
 public String getSourceInstance(){return sourceInstance;}public void setSourceInstance(String value){sourceInstance=value;}
 public String getSecretAlias(){return secretAlias;}public void setSecretAlias(String value){secretAlias=value;}
 public String getSecretProvider(){return secretProvider;}public void setSecretProvider(String value){secretProvider=value;}
}
