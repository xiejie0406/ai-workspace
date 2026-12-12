package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.mapper.LegacyInvitationReferenceMapper;
import com.ruoyi.system.secret.ManagedSecretService;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.crypto.Cipher;
import javax.crypto.spec.*;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import static com.ruoyi.paiflow.service.ModelOperationJson.error;

/** 保留原AES-256-GCM十六进制协议；解密只定位旧记录，不授予加入或跨用户读取权限。 */
@Service @ConditionalOnProperty(prefix="paiflow",name="enabled",havingValue="true")
public class LegacyInvitationLinkService {
 private final MembershipService members;private final LegacyInvitationProperties properties;private final LegacyInvitationReferenceMapper references;private final ManagedSecretService secrets;
 public LegacyInvitationLinkService(MembershipService members,LegacyInvitationProperties properties,LegacyInvitationReferenceMapper references,ManagedSecretService secrets){this.members=members;this.properties=properties;this.references=references;this.secrets=secrets;}
 public JSONObject read(String parameter){
  members.requireInvitationReader();
  if(parameter!=null&&parameter.startsWith("ruoyi-invite:")){long id=DataResourceService.id(parameter.substring("ruoyi-invite:".length()));return members.invitationLinkView(id,null);}
  if(!properties.isEnabled()||properties.getSecretAlias()==null||properties.getSecretAlias().isBlank()||properties.getSecretProvider()==null||properties.getSecretProvider().isBlank()||properties.getSourceInstance()==null||!properties.getSourceInstance().matches("[A-Za-z0-9._:-]{1,128}"))throw error("旧邀请来源尚未配置或迁入",503);
  if(parameter==null||!parameter.matches("[0-9a-fA-F]{58,1024}")||parameter.length()%2!=0)throw error("邀请链接参数无效",400);
  var material=secrets.resolve("AI",properties.getSecretAlias());var metadata=material.metadata();
  if(!"ACTIVE".equals(metadata.status())||!"paiflow".equals(metadata.projectCode())||!Objects.equals(properties.getSecretProvider(),metadata.providerCode())||!"invitation-link".equals(metadata.capabilityCode())||!"aes-256-gcm".equals(metadata.authMode()))throw error("旧邀请托管密钥用途不匹配",503);
  long legacy=decode(parameter,material.value());var row=references.find(properties.getSourceInstance(),legacy);
  if(row==null||!(row.get("sourceHash") instanceof String hash)||!hash.matches("[a-f0-9]{64}"))throw error("旧邀请没有完整中心迁移对应",404);
  return members.invitationLinkView(ConversationService.number(row,"invitationId"),row);
 }
 static long decode(String encoded,String key){try{if(key==null||!key.matches("[0-9a-fA-F]{64}"))throw error("旧邀请托管密钥格式无效",503);byte[] bytes=HexFormat.of().parseHex(encoded);if(bytes.length<29||bytes.length>512)throw new IllegalArgumentException();var cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,new SecretKeySpec(HexFormat.of().parseHex(key),"AES"),new GCMParameterSpec(128,Arrays.copyOfRange(bytes,0,12)));String plain=StandardCharsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT).decode(java.nio.ByteBuffer.wrap(cipher.doFinal(Arrays.copyOfRange(bytes,12,bytes.length)))).toString();return DataResourceService.id(plain);}catch(com.ruoyi.common.exception.ServiceException known){throw known;}catch(Exception invalid){throw error("邀请链接解密或记录标识无效",400);}}
}
