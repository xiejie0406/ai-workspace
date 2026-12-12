package com.ruoyi.paiflow.service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.paiflow.mapper.LegacyInvitationReferenceMapper;
import com.ruoyi.system.secret.ManagedSecretService;
import com.ruoyi.common.exception.ServiceException;
import javax.crypto.Cipher;
import javax.crypto.spec.*;
import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class LegacyInvitationLinkServiceTest {
 final MembershipService members=mock(MembershipService.class);final LegacyInvitationReferenceMapper mappings=mock(LegacyInvitationReferenceMapper.class);final ManagedSecretService secrets=mock(ManagedSecretService.class);final LegacyInvitationProperties settings=new LegacyInvitationProperties();
 LegacyInvitationLinkService service(){return new LegacyInvitationLinkService(members,settings,mappings,secrets);}
 @Test void newCenterLinkStillRequiresCurrentInvitedUserAuthorityAndNoLegacySecrets(){when(members.invitationLinkView(7,null)).thenReturn(JSONObject.of("id",7,"revision",2));assertEquals(7,service().read("ruoyi-invite:7").getIntValue("id"));verify(members).requireInvitationReader();verify(members).invitationLinkView(7,null);verifyNoInteractions(mappings,secrets);}
 @Test void disabledSourceAndMissingExactMappingCannotGuessCenterId()throws Exception{assertThrows(ServiceException.class,()->service().read("a".repeat(60)));verifyNoInteractions(secrets,mappings);configure();String packet=encrypt("39");assertThrows(ServiceException.class,()->service().read(packet));verify(mappings).find("old-a",39);verify(members,never()).invitationLinkView(anyLong(),any());}
 @Test void actualOriginalGcmCipherOnlyFindsExplicitSourceMappingAndKeepsMembershipChecks()throws Exception{configure();var row=Map.<String,Object>of("invitationId",91L,"ownerUserId",7L,"inviteeUserId",42L,"sourceHash","b".repeat(64));when(mappings.find("old-a",39)).thenReturn(row);when(members.invitationLinkView(91,row)).thenReturn(JSONObject.of("id",91));assertEquals(91,service().read(encrypt("39")).getIntValue("id"));verify(members).invitationLinkView(91,row);String corrupted=encrypt("39");corrupted=corrupted.substring(0,corrupted.length()-2)+(corrupted.endsWith("ff")?"00":"ff");String finalPacket=corrupted;assertThrows(ServiceException.class,()->service().read(finalPacket));}
 void configure(){settings.setEnabled(true);settings.setSourceInstance("old-a");settings.setSecretAlias("legacy-link-test");settings.setSecretProvider("legacy-instance");var metadata=new ManagedSecretService.Metadata("legacy-link-test","AI","paiflow","legacy-instance","invitation-link","aes-256-gcm","test","ACTIVE",1,1L,LocalDateTime.now());when(secrets.resolve("AI","legacy-link-test")).thenReturn(new ManagedSecretService.Resolved(metadata,"1".repeat(64)));}
 static String encrypt(String text)throws Exception{byte[] iv=new byte[12];Arrays.fill(iv,(byte)7);var cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(HexFormat.of().parseHex("1".repeat(64)),"AES"),new GCMParameterSpec(128,iv));byte[] encrypted=cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));var combined=new byte[iv.length+encrypted.length];System.arraycopy(iv,0,combined,0,iv.length);System.arraycopy(encrypted,0,combined,iv.length,encrypted.length);return HexFormat.of().formatHex(combined);}
}
