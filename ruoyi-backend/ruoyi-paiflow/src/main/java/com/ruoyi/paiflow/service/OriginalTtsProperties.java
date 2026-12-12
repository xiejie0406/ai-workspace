package com.ruoyi.paiflow.service;
import java.util.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Component;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/** 正式固定工具语音用途；与浏览器握手签发分别批准，默认无可执行用途。 */
@Getter @Setter @Component @ConfigurationProperties(prefix="paiflow.original-tts")
@ConditionalOnProperty(prefix="paiflow",name={"enabled","tools.enabled"},havingValue="true")
public class OriginalTtsProperties {
 private List<Profile> profiles=new ArrayList<>();
 @Getter @Setter public static class Profile {
  private boolean enabled;
  private long toolId,versionId;
  private String configurationHash,operationId,source,appId,model,apiKeyAlias,apiSecretAlias;
  private int maximumTextBytes=8000,maximumAudioBytes=10*1024*1024,timeoutSeconds=30;
  private List<String> voices=new ArrayList<>(),audioDownloadHosts=new ArrayList<>();
  private List<Long> allowedUserIds=new ArrayList<>(),allowedSpaceIds=new ArrayList<>();
 }
}
