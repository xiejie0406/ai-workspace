package com.ruoyi.paiflow.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.system.secret.ManagedSecretService;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 固定Tool版本、当前Run主体与独立TTS用途的交集；材料只留中心私有栈。 */
@Service @ConditionalOnProperty(prefix="paiflow",name={"enabled","tools.enabled"},havingValue="true")
class OriginalTtsAuthority {
 record Grant(String source,String appId,String model,String keyAlias,String secretAlias,int maximumTextBytes,int maximumAudioBytes,int timeoutSeconds,List<String> voices,List<String> audioHosts,String profileHash){}
 record Material(String key,String secret,String keyVersion,String secretVersion){@Override public String toString(){return "TtsMaterial[redacted]";}}
 private final OriginalTtsProperties settings;private final ToolRuntimeCatalog tools;private final ManagedSecretService secrets;
 OriginalTtsAuthority(OriginalTtsProperties settings,ToolRuntimeCatalog tools,ManagedSecretService secrets){this.settings=settings;this.tools=tools;this.secrets=secrets;}
 Grant grant(ToolRuntimeCatalog.Fixed f,long actor){
  if(!ManagedOriginalTtsProducer.TTS_PLUGIN.equals(f.descriptor().get("pluginId")))throw error("不是固定原TTS工具",403);
  tools.resolvePinned(f.spaceId(),actor,f.resourceId(),f.descriptor());
  var matches=settings.getProfiles().stream().filter(p->p.isEnabled()&&p.getToolId()==f.toolId()&&p.getVersionId()==f.versionId()&&Objects.equals(p.getConfigurationHash(),f.configurationHash())&&Objects.equals(p.getOperationId(),f.descriptor().get("operationId"))).toList();
  if(matches.size()!=1)throw error("原TTS准确工具版本用途尚未批准",503);var p=matches.getFirst();
  if(!Set.of("spark","qwen").contains(p.getSource()==null?"":p.getSource())||!p.getAllowedUserIds().contains(actor)||!p.getAllowedSpaceIds().contains(f.spaceId())||p.getTimeoutSeconds()<1||p.getTimeoutSeconds()>120||p.getMaximumTextBytes()<1||p.getMaximumTextBytes()>20000||p.getMaximumAudioBytes()<1024||p.getMaximumAudioBytes()>20*1024*1024||p.getVoices().isEmpty()||p.getVoices().size()>256||p.getVoices().stream().anyMatch(v->v==null||!v.matches("[A-Za-z0-9_-]{1,128}"))||p.getApiKeyAlias()==null||p.getApiKeyAlias().isBlank())throw error("原TTS用途主体、声线或预算无效",403);
  if("spark".equals(p.getSource())&&(p.getAppId()==null||!p.getAppId().matches("[A-Za-z0-9_-]{1,64}")||p.getApiSecretAlias()==null||p.getApiSecretAlias().isBlank()||p.getApiKeyAlias().equals(p.getApiSecretAlias())))throw error("讯飞合成用途凭据配置无效",503);
  if("qwen".equals(p.getSource())&&(p.getModel()==null||!p.getModel().matches("[A-Za-z0-9_.-]{1,128}")||p.getAudioDownloadHosts().isEmpty()||p.getAudioDownloadHosts().size()>8||p.getAudioDownloadHosts().stream().anyMatch(h->h==null||!h.matches("[a-z0-9][a-z0-9.-]{0,252}")||h.contains("..")||h.matches("[0-9.]+"))))throw error("千问合成固定模型或音频出口未批准",503);
  var value=JSONObject.of("tool",f.resourceId(),"hash",f.configurationHash(),"source",p.getSource(),"app",p.getAppId(),"model",p.getModel(),"key",p.getApiKeyAlias(),"secret",p.getApiSecretAlias(),"text",p.getMaximumTextBytes(),"audio",p.getMaximumAudioBytes(),"timeout",p.getTimeoutSeconds(),"voices",p.getVoices().stream().distinct().sorted().toList(),"hosts",p.getAudioDownloadHosts().stream().distinct().sorted().toList(),"users",p.getAllowedUserIds().stream().sorted().toList(),"spaces",p.getAllowedSpaceIds().stream().sorted().toList());
  return new Grant(p.getSource(),p.getAppId(),p.getModel(),p.getApiKeyAlias(),p.getApiSecretAlias(),p.getMaximumTextBytes(),p.getMaximumAudioBytes(),p.getTimeoutSeconds(),List.copyOf(p.getVoices()),List.copyOf(p.getAudioDownloadHosts()),RunJsonBoundary.hashFull(value));
 }
 Material material(Grant grant){var key=secret(grant,grant.keyAlias(),"api-key");var sec="spark".equals(grant.source())?secret(grant,grant.secretAlias(),"api-secret"):null;return new Material(key.value(),sec==null?null:sec.value(),version(key.metadata()),sec==null?null:version(sec.metadata()));}
 void current(ToolRuntimeCatalog.Fixed f,long actor,Grant grant,Material material){if(!grant.profileHash().equals(grant(f,actor).profileHash())||!material.keyVersion().equals(version(secrets.metadata("AI",grant.keyAlias())))||material.secretVersion()!=null&&!material.secretVersion().equals(version(secrets.metadata("AI",grant.secretAlias()))))throw error("原TTS准入或托管版本已变化",409);}
 private ManagedSecretService.Resolved secret(Grant g,String alias,String mode){var r=secrets.resolve("AI",alias);var m=r.metadata();String provider="spark".equals(g.source())?"xfyun":"dashscope",capability="spark".equals(g.source())?"tts-hmac":"tts";if(!"AI".equals(m.kind())||!"paiflow".equals(m.projectCode())||!provider.equals(m.providerCode())||!capability.equals(m.capabilityCode())||!mode.equals(m.authMode())||r.value()==null||r.value().length()<8||r.value().length()>4096||r.value().chars().anyMatch(Character::isISOControl))throw error("原TTS托管材料用途无效",503);version(m);return r;}
 private static String version(ManagedSecretService.Metadata m){if(m==null||!"ACTIVE".equals(m.status())||m.activeVersion()==null)throw error("原TTS托管版本已失效",503);return m.alias()+":"+m.activeVersion()+":"+m.rowVersion();}
}
