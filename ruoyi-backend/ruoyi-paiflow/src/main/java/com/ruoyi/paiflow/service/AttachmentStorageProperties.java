package com.ruoyi.paiflow.service;
import org.springframework.stereotype.Component;import org.springframework.boot.context.properties.ConfigurationProperties;import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
/** 无默认存储目录；不得借用共享公共/profile文件树。 */
@Component @ConfigurationProperties(prefix="paiflow.attachments") @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class AttachmentStorageProperties {private boolean enabled;private String privateRoot;public boolean isEnabled(){return enabled;}public void setEnabled(boolean v){enabled=v;}public String getPrivateRoot(){return privateRoot;}public void setPrivateRoot(String v){privateRoot=v;}}
